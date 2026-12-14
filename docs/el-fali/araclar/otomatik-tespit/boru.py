"""Uçtan uca otomatik çizgi tespiti:
fotoğraf → MediaPipe iskeleti → kanonik avuç kesiti → U-Net (çizgi olasılığı + çizgi adı)
→ her ana çizgi için uç noktaları seç → yüksek çözünürlükte kırışık sırtı üzerinde en ucuz yol.
Çıktı koordinatları fotoğraf pikseli; uzunluklar mm."""
import os, sys
import numpy as np, cv2, torch
from skimage.graph import route_through_array
from skimage.filters import sato
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ag import UNet, girdi_hazirla
from kanonik import cerceve, uygula, noktalar, ters, KENAR_L
from bolge import avuc_maskesi, ten_maskesi
from iskelet_graf import parcalar

ADLAR = {1: 'kalp', 2: 'akil', 3: 'hayat', 4: 'kader'}


def olcek_px_mm(img_pts, world_pts):
    pairs = [(0, 9), (5, 17), (0, 5), (0, 17)]
    r = []
    for a, b in pairs:
        dp = np.linalg.norm(img_pts[a, :2] - img_pts[b, :2])
        dw = np.linalg.norm(world_pts[a] - world_pts[b]) * 1000.0
        if dw > 1e-3:
            r.append(dp / dw)
    return float(np.median(r))


class ElBulucu:
    def __init__(self, task):
        import mediapipe as mp
        from mediapipe.tasks import python as mpt
        from mediapipe.tasks.python import vision
        self.mp = mp
        opts = vision.HandLandmarkerOptions(base_options=mpt.BaseOptions(model_asset_path=task), num_hands=1,
                                            min_hand_detection_confidence=0.2, min_hand_presence_confidence=0.2)
        self.det = vision.HandLandmarker.create_from_options(opts)

    def __call__(self, bgr):
        h, w = bgr.shape[:2]
        k = min(1.0, 1280 / max(h, w))
        sm = cv2.resize(bgr, (round(w * k), round(h * k)), interpolation=cv2.INTER_AREA)
        r = self.det.detect(self.mp.Image(image_format=self.mp.ImageFormat.SRGB, data=cv2.cvtColor(sm, cv2.COLOR_BGR2RGB)))
        if not r.hand_landmarks:
            return None
        ip = np.array([[l.x * w, l.y * h] for l in r.hand_landmarks[0]])
        wp = np.array([[l.x, l.y, l.z] for l in r.hand_world_landmarks[0]])
        return ip, wp


def ag_yukle(yol):
    ck = torch.load(yol, map_location='cpu', weights_only=False)
    net = UNet(k=tuple(ck.get('k', (16, 32, 64, 128, 192))), cikis=ck.get('cikis', 1))
    net.load_state_dict(ck['durum']); net.eval()
    return net, float(ck.get('esik', 0.5))


def ag_calistir(net, img_k, roi, aci=(-8, 0, 8)):
    """Döndürme ortalamalı (TTA) olasılık: P (K,K) çizgi, Q (4,K,K) çizgi adı."""
    K = img_k.shape[0]
    Ps, Qs = [], []
    with torch.no_grad():
        for a in aci:
            M = cv2.getRotationMatrix2D((K / 2, K / 2), a, 1.0)
            Mi = cv2.invertAffineTransform(M)
            im2 = cv2.warpAffine(img_k, M, (K, K), borderMode=cv2.BORDER_REFLECT)
            r2 = cv2.warpAffine(roi.astype(np.uint8), M, (K, K), flags=cv2.INTER_NEAREST) > 0
            o = net(torch.from_numpy(girdi_hazirla(im2, r2))[None])[0]
            p = torch.sigmoid(o[0]).numpy()
            Ps.append(cv2.warpAffine(p, Mi, (K, K)))
            if o.shape[0] > 1:
                q = torch.softmax(o[1:], 0).numpy()
                Qs.append(np.stack([cv2.warpAffine(qq, Mi, (K, K)) for qq in q]))
    P = np.mean(Ps, 0)
    Q = np.mean(Qs, 0) if Qs else None
    return P, Q


def _uclar(pix):
    """Bir piksel kümesinin en uzak iki noktası (satır,sütun)."""
    s = pix[:: max(1, len(pix) // 300)]
    D = ((s[:, None].astype(float) - s[None]) ** 2).sum(-1)
    a, b = np.unravel_index(D.argmax(), D.shape)
    return s[a], s[b]


def _uc_yonu(pix, uc, px_mm, r_mm=4.0):
    """Parçanın bir ucundaki dışa doğru birim teğet: ucun r_mm yakınındaki piksellerin ağırlık merkezinden uca."""
    d = np.hypot(*(pix - uc).T)
    yak = pix[d < r_mm * px_mm]
    v = uc.astype(float) - (yak.mean(0) if len(yak) > 1 else pix.mean(0))
    n = np.linalg.norm(v)
    return v / n if n > 0 else np.zeros(2)


def _zincirle(ana, digerleri, px_mm, en_bosluk_mm=18.0, aci_max=40.0):
    """Ana parçanın iki ucundan, doğrultuyu sürdüren parçaları açgözlü biçimde ekler (kıvrık çizgide de
    çalışır; ör. hayat çizgisinin alt kesik parçaları). Dönüş: eklenen parçalar listesi (ana dahil)."""
    zincir = [ana]
    a, b = _uclar(ana)
    uclar = [(a, _uc_yonu(ana, a, px_mm)), (b, _uc_yonu(ana, b, px_mm))]
    kalan = list(digerleri)
    cos_max = np.cos(np.radians(aci_max))
    while kalan:
        en_iyi = None
        for ui, (u, t) in enumerate(uclar):
            for pi, p in enumerate(kalan):
                pa, pb = _uclar(p)
                for e, f in ((pa, pb), (pb, pa)):
                    g = e.astype(float) - u
                    dist = np.linalg.norm(g)
                    if dist > en_bosluk_mm * px_mm:
                        continue
                    ic = -_uc_yonu(p, e, px_mm)            # parçanın içine doğru yön
                    hiza = float(np.dot(ic, t))
                    if hiza < cos_max:                      # parça aynı yönde sürmeli
                        continue
                    boy = float(np.dot(g, t)); yan = abs(float(g[0] * t[1] - g[1] * t[0]))
                    # kademeli (örtüşen) kopuk: parça çok iyi hizalı, yana en çok 4.5 mm kaymış
                    kademeli = hiza > 0.9 and yan <= 4.5 * px_mm and boy >= -6 * px_mm
                    if not kademeli and dist > 2 * px_mm and float(np.dot(g / dist, t)) < cos_max:
                        continue                            # boşluk da doğrultuda olmalı
                    skor = dist / px_mm + 10 * (1 - hiza)
                    if en_iyi is None or skor < en_iyi[0]:
                        en_iyi = (skor, ui, pi, f)
        if en_iyi is None:
            break
        _, ui, pi, f = en_iyi
        p = kalan.pop(pi)
        zincir.append(p)
        uclar[ui] = (f, _uc_yonu(p, f, px_mm))
    return zincir, (uclar[0][0], uclar[1][0])


def cizgi_uclari(P, Q, esik, px_mm, min_mm=6.0):
    """Her ad için: o ada ait en uzun iskelet parçası ve onun doğrultusunu sürdüren (kesik) parçalar;
    zincirin iki ucu yol aramasının uç noktalarıdır."""
    sonuc = {}
    lab = Q.argmax(0) + 1
    for c, ad in ADLAR.items():
        m = (P > esik) & (lab == c)
        tum = parcalar(m, min_px=4)
        ps = [p for p in tum if len(p) >= min_mm * px_mm]
        if not ps:
            continue
        ps.sort(key=len, reverse=True)
        kucuk = [p for p in tum if 2.5 * px_mm <= len(p) < min_mm * px_mm]
        topl, (a, b) = _zincirle(ps[0], ps[1:] + kucuk, px_mm)
        pix = np.vstack(topl)
        sonuc[ad] = dict(uclar=(a, b), pix=pix, n_parca=len(topl))
    return sonuc


def yol_bul(maliyet, a, b):
    p, _ = route_through_array(maliyet, tuple(int(v) for v in a), tuple(int(v) for v in b),
                               fully_connected=True, geometric=True)
    return np.array(p)


def sirt_haritasi(gray, px_mm):
    L = gray.astype(np.float32)
    bg = cv2.GaussianBlur(L, (0, 0), 6 * px_mm)
    r = sato(L - bg, sigmas=[s * px_mm for s in (0.35, 0.55, 0.8)], black_ridges=True)
    q = np.percentile(r, 99.5) + 1e-6
    return np.clip(r / q, 0, 1)


def uzat(yol, rid, bolge, px_mm, esik_oran=0.5, aci_max=28, en_cok_mm=45, geri_mm=3.0, yasak=None, bosluk_mm=4.0,
         dur_mm=None, toplam_aci=40.0):
    """Çizginin iki ucunu, yüksek çözünürlüklü kırışık haritasında (rid) kırışık sürdükçe uzatır (probe.py'nin
    otomatik hali). Eşik: çizginin kendi medyan kırışık gücünün esik_oran katı. yasak: başka çizgilerin
    piksellerinden uzaklık haritası (mm); 1 mm'den yakına girilmez. dur_mm: başka çizgiye bu kadar
    yaklaşınca dokunmuş sayılıp durulur (hayat/kader akıl çizgisine varınca onun yanından dolanmaz).
    toplam_aci: uzama doğrultusu uçtaki ilk teğetten bundan fazla sapamaz (kenar kırışığına dönmesin).
    Dönüş: (yeni_yol, bas_uzama, son_uzama) px."""
    H, W = rid.shape
    rs = cv2.GaussianBlur(rid, (0, 0), 0.4 * px_mm)
    vals = rs[yol[:, 0], yol[:, 1]]
    esik = esik_oran * float(np.median(vals))
    adim = max(1.0, 0.8 * px_mm)
    def bir_uc(p):
        n = len(p)
        g = int(min(n - 1, max(3, geri_mm * px_mm)))
        if n < 4:
            return []
        q = p[-1].astype(float); d = q - p[-1 - g].astype(float)
        d /= np.linalg.norm(d) + 1e-9
        d0 = d.copy(); cos_top = np.cos(np.radians(toplam_aci))
        ek = []; zayif = 0
        for _ in range(int(en_cok_mm * px_mm / adim)):
            best = None
            for a in np.radians(np.linspace(-aci_max, aci_max, 15)):
                c, s_ = np.cos(a), np.sin(a)
                dd = np.array([d[0] * c - d[1] * s_, d[0] * s_ + d[1] * c])
                n_ = q + dd * adim
                y, x = int(round(n_[0])), int(round(n_[1]))
                if not (0 <= y < H and 0 <= x < W) or not bolge[y, x]:
                    continue
                if yasak is not None and yasak[y, x] < 1.0:
                    continue
                if float(np.dot(dd, d0)) < cos_top:
                    continue
                v = rs[y, x] * (1 - 0.25 * abs(a) / np.radians(aci_max))
                if best is None or v > best[0]:
                    best = (v, n_, dd, rs[y, x])
            if best is None:
                break
            if best[3] < esik:
                zayif += 1
                if zayif * adim > bosluk_mm * px_mm:     # uzun zayıf boşlukta dur
                    break
                q = q + d * adim                           # boşlukta doğrultuyu koruyarak düz git
            else:
                zayif = 0
                q = best[1]; d = 0.75 * d + 0.25 * best[2]; d /= np.linalg.norm(d)
            ek.append(np.round(q).astype(int))
            if dur_mm is not None and yasak is not None and zayif == 0:
                y, x = ek[-1]
                if yasak[min(H - 1, max(0, y)), min(W - 1, max(0, x))] < dur_mm:
                    break
        # sondaki zayıf adımları at
        while ek and rs[min(H - 1, max(0, ek[-1][0])), min(W - 1, max(0, ek[-1][1]))] < esik:
            ek.pop()
        return ek
    son = bir_uc(yol)
    bas = bir_uc(yol[::-1])
    yeni = np.vstack(([np.array(bas[::-1])] if bas else []) + [yol] + ([np.array(son)] if son else []))
    return yeni, len(bas) * adim, len(son) * adim


def ortak_baslangic(yollar, px_mm, yakin_mm=1.5):
    """Akıl ve hayat çizgisi başparmak–işaret arasında ortak başlıyorsa ağ ortak parçayı tek bir ada verir.
    Akıl çizgisinin başparmak tarafı ucu hayat çizgisinin üstüne düşüyorsa, hayatın o noktadan yukarı
    ucuna kadarki parçası akıla da eklenir (ve tersi). Kanonik çerçevede başparmak sağda (büyük sütun)."""
    from scipy.spatial import cKDTree
    if 'akil' not in yollar or 'hayat' not in yollar:
        return yollar
    ak, ga = yollar['akil']; hy, gh = yollar['hayat']
    if ak[0, 1] > ak[-1, 1]:
        ak = ak[::-1]                       # akıl: serçe tarafından başparmak tarafına
    if hy[0, 0] > hy[-1, 0]:
        hy = hy[::-1]                       # hayat: üstten (parmaklar) aşağıya
    t = cKDTree(hy)
    d, k = t.query(ak[-1])
    if d / px_mm <= yakin_mm and k > 3:
        # hayatın üst kısmı (0..k) akılın devamı: ters çevirip akıla ekle
        ek = hy[:k][::-1]
        yollar['akil'] = (np.vstack([ak, ek]), ga)
        return yollar
    t2 = cKDTree(ak)
    d2, k2 = t2.query(hy[0])
    if d2 / px_mm <= yakin_mm and k2 < len(ak) - 3:
        # hayatın üst ucu akılın ortasına düşüyor: akılın başparmak tarafı ucunu hayata da ekle
        yollar['hayat'] = (np.vstack([ak[k2:][::-1], hy]), gh)
    return yollar


def radyal_kenar_disi(lm, K, px_mm, pay_mm=6.0):
    """Başparmak–işaret parmağı arasındaki avuç kenarının (2 ve 5 numaralı eklemleri birleştiren doğru)
    pay_mm'den daha dışında kalan pikseller (başparmak perdesi ve başparmak). lm: (21,2) x,y."""
    t, dis = radyal_mesafe(lm, K)
    return (t > -0.15) & (t < 1.15) & (dis > pay_mm * px_mm)


def bilek_alti(lm, K, px_mm, pay_mm=4.0):
    """Bilek noktasının (0) avuç ekseni boyunca pay_mm'den daha aşağısı. PLSU'da hayat/kader çizgisinin
    alt ucu %95 bilek noktasının üstünde biter; uzatma bilek kırışığını geçip koluna inmesin."""
    u = lm[9].astype(float) - lm[0]; u /= np.linalg.norm(u)
    yy, xx = np.mgrid[0:K, 0:K]
    proj = (xx - lm[0][0]) * u[0] + (yy - lm[0][1]) * u[1]
    return proj < -pay_mm * px_mm


def _sanal_devam(yol, px_mm, bolge, uc_tarafi, uzun_mm=25.0, geri_mm=6.0):
    """Yolun bir ucundan teğet doğrultusunda düz devam (satır,sütun piksel listesi), bölge dışında biter.
    Akıl çizgisi kısa kaldığında hayat çizgisinin onun ucundan dolanıp üstüne çıkmasını engeller."""
    p = yol if uc_tarafi == 'son' else yol[::-1]
    g = int(min(len(p) - 1, max(3, geri_mm * px_mm)))
    q = p[-1].astype(float); d = q - p[-1 - g]; d /= np.linalg.norm(d) + 1e-9
    H, W = bolge.shape
    out = []
    for i in range(1, int(uzun_mm * px_mm)):
        y, x = np.round(q + d * i).astype(int)
        if not (0 <= y < H and 0 <= x < W) or not bolge[y, x]:
            break
        out.append((y, x))
    return np.array(out, int).reshape(-1, 2)


def radyal_mesafe(lm, K):
    """Her piksel için (t, dış_mesafe_px): 2–5 eklem doğrusu boyunca konum ve avuç dışına doğru uzaklık."""
    p2, p5 = lm[2].astype(float), lm[5].astype(float)
    m = lm[[0, 5, 9, 13, 17]].mean(0)
    d = p5 - p2; L = np.linalg.norm(d); d /= L
    n = np.array([-d[1], d[0]])
    if np.dot(m - p2, n) > 0:
        n = -n
    yy, xx = np.mgrid[0:K, 0:K]
    v = np.stack([xx - p2[0], yy - p2[1]], -1)
    return (v @ d) / L, v @ n


def kenara_uzat(yol, rid, bolge, lm, px_mm, yasak=None, en_cok_mm=30.0, ic_mm=3.0):
    """Akıl çizgisi başparmak–işaret kenarında başlar. Başparmak ucu kenara ic_mm'den uzaksa, uçtan kenar
    bandına kırışık sırtı üzerinden en ucuz yolu bulur (kenar bandı: 2–5 doğrusunun 1.5 mm içi ile
    6 mm dışı arası). Yol ortalama sırt gücü çizginin kendi gücünün yarısından azsa eklenmez.
    Dönüş: (yeni_yol, eklenen_px)."""
    from skimage.graph import MCP_Geometric
    H, W = rid.shape
    rs = cv2.GaussianBlur(rid, (0, 0), 0.4 * px_mm)
    med = float(np.median(rs[yol[:, 0], yol[:, 1]])) + 1e-6
    bas_taraf = yol[0, 1] > yol[-1, 1]
    p = yol[::-1] if bas_taraf else yol          # başparmak ucu sonda
    uc = p[-1]
    t, dis = radyal_mesafe(lm, H)
    if dis[uc[0], uc[1]] > -ic_mm * px_mm:
        return yol, 0
    r = int(en_cok_mm * px_mm)
    y0, y1 = max(0, uc[0] - r), min(H, uc[0] + r + 1)
    x0, x1 = max(0, uc[1] - r), min(W, uc[1] + r + 1)
    b = bolge[y0:y1, x0:x1]
    hedef = b & (t[y0:y1, x0:x1] > 0.25) & (t[y0:y1, x0:x1] < 1.05) & \
        (dis[y0:y1, x0:x1] > -1.5 * px_mm) & (dis[y0:y1, x0:x1] < 6.0 * px_mm)
    if not hedef.any():
        return yol, 0
    g = rs[y0:y1, x0:x1] / med
    maliyet = 1.0 / (np.clip(g, 0, 2) + 0.05) ** 1.5
    maliyet[~b] = np.inf
    if yasak is not None:
        maliyet[yasak[y0:y1, x0:x1] < 1.0] = np.inf
    # geri dönüşü önle: yolun kendisi (uç hariç) geçilmez
    for q in p[:-int(2 * px_mm)]:
        if y0 <= q[0] < y1 and x0 <= q[1] < x1:
            maliyet[q[0] - y0, q[1] - x0] = np.inf
    m = MCP_Geometric(maliyet)
    bas = (uc[0] - y0, uc[1] - x0)
    hedefler = [tuple(h) for h in np.argwhere(hedef)]
    cum, _ = m.find_costs([bas], hedefler, find_all_ends=False)
    hc = np.where(hedef, cum, np.inf)
    if not np.isfinite(hc).any():
        return yol, 0
    son = np.unravel_index(np.argmin(hc), hc.shape)
    ek = np.array(m.traceback(son)) + [y0, x0]
    uzun = np.linalg.norm(np.diff(ek, axis=0), axis=1).sum() / px_mm
    gucler = rs[ek[:, 0], ek[:, 1]] / med
    if uzun > en_cok_mm or np.mean(gucler) < 0.5:
        return yol, 0
    yeni = np.vstack([p, ek[1:]])
    return (yeni[::-1] if bas_taraf else yeni), len(ek) - 1


def calistir(bgr, net, esik, el, K=384, ince_kat=None, tta=True, isaret=None, uzatma=True, uzat_ayar=None):
    """Ana giriş. Dönüş: dict(cizgiler={ad: dict(yol=(N,2) x,y foto pikseli, guc=(N,), uzunluk_mm)},
    px_mm, aynala, olasilik (foto boyutunda), lm)."""
    r = isaret if isaret is not None else el(bgr)
    if r is None:
        return None
    ip, wp = r
    pxmm_foto = olcek_px_mm(ip, wp)
    M, aynala, L = cerceve(ip, K)
    s = np.hypot(*M[0, :2])
    pxmm_k = pxmm_foto * s
    img_k = uygula(bgr, M, K)
    lm_k = noktalar(M, ip)
    roi = avuc_maskesi(img_k, lm_k, pxmm_k, pay_mm=12.0)
    P, Q = ag_calistir(net, img_k, roi, aci=(-8, 0, 8) if tta else (0,))
    bol = avuc_maskesi(img_k, lm_k, pxmm_k, pay_mm=16.0)
    P = P * bol
    if Q is None:
        return dict(P=P, M=M, px_mm=pxmm_foto, aynala=aynala, cizgiler={}, lm=ip)
    uc = cizgi_uclari(P, Q, esik, pxmm_k)
    if ince_kat is None:   # fotoğrafın kendi çözünürlüğüne yakın, en çok 6 kat
        ince_kat = int(min(6, max(1, round(pxmm_foto / pxmm_k))))
    # yüksek çözünürlüklü kanonik kesit: ağ olasılığı koridor, kırışık sırtı konum
    Kh = K * ince_kat
    Mh = M * ince_kat; Mh[:, 2] = M[:, 2] * ince_kat
    img_h = uygula(bgr, Mh, Kh, cv2.INTER_AREA if pxmm_k * ince_kat < pxmm_foto else cv2.INTER_CUBIC)
    gray = cv2.cvtColor(img_h, cv2.COLOR_BGR2LAB)[..., 0]
    rid = sirt_haritasi(gray, pxmm_k * ince_kat)
    cizgiler = {}
    yollar = {}
    bol_h = cv2.resize(bol.astype(np.uint8), (Kh, Kh), interpolation=cv2.INTER_NEAREST) > 0
    for ad, u in uc.items():
        c = [k for k, v in ADLAR.items() if v == ad][0]
        pc = P * Q[c - 1]
        pc_h = cv2.resize(pc.astype(np.float32), (Kh, Kh), interpolation=cv2.INTER_LINEAR)
        pc_h = cv2.GaussianBlur(pc_h, (0, 0), 1.0 * pxmm_k * ince_kat)   # ~1 mm koridor yumuşatma
        guc = (pc_h / (pc_h.max() + 1e-6)) ** 1.0 * (0.25 + 0.75 * rid)
        maliyet = 1.0 / (guc + 0.01) ** 1.5
        a, b = (np.array(u['uclar'][0]) * ince_kat, np.array(u['uclar'][1]) * ince_kat)
        yol = yol_bul(maliyet, a, b)
        yollar[ad] = (yol, guc)
    pxmm_h = pxmm_k * ince_kat
    yollar = ortak_baslangic(yollar, pxmm_h)
    lm_h = lm_k * ince_kat
    ten_h = ten_maskesi(img_h, lm_h, pxmm_h)
    e = max(1, int(0.8 * pxmm_h))
    ten_h = cv2.erode(ten_h.astype(np.uint8), np.ones((e, e), np.uint8)) > 0   # kenarın 0.8 mm içi
    uz_bolge = bol_h & ten_h & ~radyal_kenar_disi(lm_h, Kh, pxmm_h) & ~bilek_alti(lm_h, Kh, pxmm_h)
    uzamalar = {}
    if uzatma:
        from scipy.ndimage import distance_transform_edt
        # sırayla uzat; her uzamadan sonra yasak bölge güncellenir (çizgi başka çizgiyi kesip geçmez)
        for ad in [a for a in ('kalp', 'akil', 'hayat', 'kader') if a in yollar]:
            yol, guc = yollar[ad]
            diger = np.ones((Kh, Kh), bool)
            for ad2, (y2, _) in yollar.items():
                if ad2 != ad:
                    diger[y2[:, 0], y2[:, 1]] = False
            if ad in ('hayat', 'kader') and 'akil' in yollar:
                # akıl çizgisinin başparmak ucundan sanal devam: hayat/kader akılın üstüne dolanmasın
                ak = yollar['akil'][0]
                taraf = 'son' if ak[-1, 1] > ak[0, 1] else 'bas'
                sd = _sanal_devam(ak, pxmm_h, uz_bolge, taraf)
                if len(sd):
                    diger[sd[:, 0], sd[:, 1]] = False
            yasak = distance_transform_edt(diger) / pxmm_h if not diger.all() else None
            kenar_ek = 0
            if ad == 'akil':
                yol, kenar_ek = kenara_uzat(yol, rid, uz_bolge, lm_h, pxmm_h, yasak=yasak)
            yol, uz_bas, uz_son = uzat(yol, rid, uz_bolge, pxmm_h, yasak=yasak,
                                      dur_mm=2.0 if ad in ('hayat', 'kader') else None, **(uzat_ayar or {}))
            yollar[ad] = (yol, guc)
            uzamalar[ad] = (round(uz_bas / pxmm_h, 1), round(uz_son / pxmm_h, 1), round(kenar_ek / pxmm_h, 1))
    for ad, (yol, guc) in yollar.items():
        g = guc[np.clip(yol[:, 0], 0, Kh - 1), np.clip(yol[:, 1], 0, Kh - 1)]
        # kanonik-yüksek → foto koordinatı
        xy = np.stack([yol[:, 1], yol[:, 0]], 1).astype(float)
        foto = xy @ ters(Mh)[:, :2].T + ters(Mh)[:, 2]
        uz = float(np.linalg.norm(np.diff(foto, axis=0), axis=1).sum() / pxmm_foto)
        cizgiler[ad] = dict(yol=foto, guc=g, uzunluk_mm=uz, parca=uc[ad]['n_parca'],
                            uzama_mm=uzamalar.get(ad, (0.0, 0.0)))
    P_foto = cv2.warpAffine(P.astype(np.float32), ters(M), (bgr.shape[1], bgr.shape[0]))
    return dict(P=P_foto, M=M, px_mm=pxmm_foto, aynala=aynala, cizgiler=cizgiler, lm=ip, Q=Q, Pk=P)
