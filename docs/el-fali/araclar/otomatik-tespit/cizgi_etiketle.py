#!/usr/bin/env python3
"""PLSU doğru maskelerini çizgi adlarına ayırır (kalp/akıl/hayat/kader/diğer) — kanonik çerçevede.
Önce tüm parçaların öznitelikleri çıkarılır (adim=oznitelik), sonra kurallar uygulanır (adim=etiket).

Kanonik çerçeve: başparmak sağda, parmaklar yukarıda. X = (x - K/2)/L, Y = (y_bilek - y)/L, L = avuç boyu (px)."""
import sys, os, json
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from iskelet_graf import parcalar
from kanonik import KENAR_L, MERKEZ_ORAN

SINIF = ['arka', 'kalp', 'akil', 'hayat', 'kader']


def norm_koord(pix, K):
    L = K / KENAR_L
    y0 = K / 2 + MERKEZ_ORAN * L
    X = (pix[:, 1] - K / 2) / L
    Y = (y0 - pix[:, 0]) / L
    return X, Y


def oznitelik(p, K):
    X, Y = norm_koord(p, K)
    P = np.stack([X, Y], 1)
    # en uzak iki uç (örnekleyerek)
    s = P[:: max(1, len(P) // 200)]
    D = ((s[:, None] - s[None]) ** 2).sum(-1)
    a, b = np.unravel_index(D.argmax(), D.shape)
    e1, e2 = s[a], s[b]
    ust, alt = (e1, e2) if e1[1] >= e2[1] else (e2, e1)
    c = P - P.mean(0)
    w, v = np.linalg.eigh(c.T @ c)
    yon = v[:, -1]
    aci = np.degrees(np.arctan2(yon[1], yon[0])) % 180    # 0 = yatay, 90 = dikey
    return dict(n=len(P), mx=float(X.mean()), my=float(Y.mean()), ust=ust.tolist(), alt=alt.tolist(),
                uzun=float(np.sqrt(D.max())), aci=float(aci), xmin=float(X.min()), xmax=float(X.max()),
                ymin=float(Y.min()), ymax=float(Y.max()))


# Başlangıç şablonları (X, Y) — PLSU yoğunluk haritasından; ogren() ile veriden iyileştirilir.
SABLON = {
    1: [(-0.58, 0.58), (-0.3, 0.70), (-0.1, 0.79), (0.0, 0.85), (0.08, 0.93)],                          # kalp
    2: [(0.34, 0.86), (0.2, 0.82), (0.08, 0.76), (-0.1, 0.62), (-0.3, 0.48), (-0.5, 0.35)],           # akıl
    3: [(0.34, 0.86), (0.2, 0.78), (0.1, 0.65), (0.06, 0.5), (0.04, 0.35), (0.06, 0.2), (0.13, 0.05)],  # hayat
    4: [(-0.08, 0.05), (-0.08, 0.25), (-0.06, 0.45), (-0.03, 0.62), (0.0, 0.78)],                      # kader
}
ESIK = 0.075    # şablona ortalama uzaklık sınırı (avuç boyu birimi, ~7 mm)


def _yogun(pts, n=60):
    pts = np.asarray(pts, float)
    d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(pts, axis=0), axis=1))]
    t = np.linspace(0, d[-1], n)
    return np.stack([np.interp(t, d, pts[:, 0]), np.interp(t, d, pts[:, 1])], 1)


def sablon_uzaklik(P, T):
    T = _yogun(T)
    D = np.sqrt(((P[:, None, :] - T[None]) ** 2).sum(-1))
    return float(D.min(1).mean())


def sinifla_P(P, sablon=None):
    sablon = sablon or SABLON
    u = {c: sablon_uzaklik(P, T) for c, T in sablon.items()}
    c = min(u, key=u.get)
    return (c if u[c] < ESIK else 0), u


def _dikey_duzelt(ps, feats, K):
    """Hayat/kader ayrımı göreli yapılır: aşağıya (bilek tarafına) inen dikey çizgiler arasında
    başparmak tarafındaki en uzun olan hayat, onun serçe tarafında avucun ortasından yükselen kader.
    Tek dikey çizgi varsa üst ucu başparmak–işaret arasına kıvrılıyorsa ya da medyan X > 0.02 ise hayat.
    Aşağı inmeyen, başparmak–işaret arasından çapraz inen parça akıl çizgisidir."""
    V = []
    for k, (p, f) in enumerate(zip(ps, feats)):
        dik = 50 < f['aci'] < 130
        if f['sinif'] in (3, 4) or (dik and f['ymin'] < 0.55 and f['uzun'] > 0.12):
            X, Y = norm_koord(p, K)
            V.append((k, float(np.median(X)), f))
    if not V:
        return
    inen = [v for v in V if v[2]['ymin'] < 0.5 and v[2]['ymax'] - v[2]['ymin'] > 0.18]
    uzun = [v for v in inen if v[2]['uzun'] > 0.2] or inen
    hayat = max(uzun, key=lambda v: v[1]) if uzun else None
    if hayat is not None and len(inen) == 1:
        ust = hayat[2]['ust']
        if not (hayat[1] > 0.02 or (ust[0] > 0.12 and ust[1] > 0.62)):
            hayat = None
    for k, mx, f in V:
        if hayat is not None and k == hayat[0]:
            f['sinif'] = 3
        elif hayat is not None and mx > hayat[1] - 0.02 and f['ust'][1] > 0.55 and f['ymin'] > hayat[2]['ymin']:
            f['sinif'] = 3   # hayat çizgisinin üst parçası (başparmak tarafında)
        elif f['ymin'] < 0.45 and 55 < f['aci'] < 125 and -0.25 < mx < 0.15:
            f['sinif'] = 4
        elif f['ust'][0] > 0.05 and f['ust'][1] > 0.62:
            f['sinif'] = 2   # başparmak–işaret arasından çapraz inen: akıl
        else:
            f['sinif'] = 0


def _ust_alt_duzelt(ps, feats, K):
    """Aynı X aralığında iki yatay çizgi varsa üstteki kalp, alttaki akıl olmalı."""
    H = []
    for k, (p, f) in enumerate(zip(ps, feats)):
        if f['sinif'] in (1, 2):
            X, Y = norm_koord(p, K)
            H.append((k, X, Y, f))
    for i in range(len(H)):
        for j in range(len(H)):
            if i == j:
                continue
            ka, Xa, Ya, fa = H[i]; kb, Xb, Yb, fb = H[j]
            lo, hi = max(Xa.min(), Xb.min()), min(Xa.max(), Xb.max())
            if hi - lo < 0.06:
                continue
            ma = (Xa >= lo) & (Xa <= hi); mb = (Xb >= lo) & (Xb <= hi)
            fark = Ya[ma].mean() - Yb[mb].mean()       # a, b'den ne kadar yukarıda
            if fa['sinif'] == 1 and fb['sinif'] == 1 and fark > 0.05:
                fb['sinif'] = 2
            elif fa['sinif'] == 2 and fb['sinif'] == 1 and fark > 0.05:
                fa['sinif'], fb['sinif'] = 1, 2


def etiket_maskesi(gt, K, sablon=None):
    """İnce doğru maskeyi sınıf maskesine çevirir: her GT pikseli en yakın sınıflı iskelet parçasının adını alır."""
    ps = parcalar(gt > 0, min_px=4)
    sk_sinif = np.zeros(gt.shape, np.uint8)
    feats = []
    for p in ps:
        f = oznitelik(p, K)
        X, Y = norm_koord(p, K)
        c, u = (0, {}) if f['uzun'] < 0.05 else sinifla_P(np.stack([X, Y], 1)[::2], sablon)
        f['sinif'] = c; f['uz'] = u; feats.append(f)
        sk_sinif[p[:, 0], p[:, 1]] = c if c else 255
    _dikey_duzelt(ps, feats, K)
    _ust_alt_duzelt(ps, feats, K)
    for p, f in zip(ps, feats):
        sk_sinif[p[:, 0], p[:, 1]] = f['sinif'] if f['sinif'] else 255
    # en yakın iskelet pikselinin sınıfı
    from scipy.ndimage import distance_transform_edt
    msk = sk_sinif > 0
    if not msk.any():
        return np.zeros_like(gt), feats
    _, (iy, ix) = distance_transform_edt(~msk, return_indices=True)
    lab = sk_sinif[iy, ix]
    lab[lab == 255] = 0
    lab[gt == 0] = 0
    return lab, feats


def ogren(d, idx, K, tur=3):
    """Şablonları veriden iyileştirir: atanmış parçaların noktalarından medyan eğri (EM benzeri)."""
    sab = {c: list(T) for c, T in SABLON.items()}
    for _ in range(tur):
        top = {c: [] for c in sab}
        for i in idx:
            for p in parcalar(d['y'][i] > 0, min_px=4):
                X, Y = norm_koord(p, K)
                P = np.stack([X, Y], 1)
                if len(P) < 0.05 * K / KENAR_L:
                    continue
                c, _ = sinifla_P(P[::2], sab)
                if c:
                    top[c].append(P)
        for c, lst in top.items():
            if c not in (1, 2) or not lst:
                continue
            P = np.vstack(lst)
            if c in (1, 2):           # Y = f(X)
                bins = np.arange(P[:, 0].min(), P[:, 0].max() + 0.04, 0.04)
                yeni = [(b + 0.02, float(np.median(P[(P[:, 0] >= b) & (P[:, 0] < b + 0.04), 1])))
                        for b in bins if ((P[:, 0] >= b) & (P[:, 0] < b + 0.04)).sum() > 30]
            else:                     # X = f(Y)
                bins = np.arange(P[:, 1].min(), P[:, 1].max() + 0.04, 0.04)
                yeni = [(float(np.median(P[(P[:, 1] >= b) & (P[:, 1] < b + 0.04), 0])), b + 0.02)
                        for b in bins if ((P[:, 1] >= b) & (P[:, 1] < b + 0.04)).sum() > 30]
            if len(yeni) >= 3:
                sab[c] = yeni
        print({c: len(v) for c, v in top.items()})
    return sab


if __name__ == '__main__':
    veri, cikti = sys.argv[1:3]
    d = dict(np.load(veri)); K = d['x'].shape[1]
    ay = json.load(open(sys.argv[3]))
    tr = [i for i, n in enumerate(d['adlar']) if ay[str(n)] == 'egitim']
    sab = ogren(d, tr, K)
    json.dump({SINIF[c]: v for c, v in sab.items()}, open(cikti.replace('.npz', '_sablon.json'), 'w'))
    Y = np.zeros(d['y'].shape, np.uint8); tum = []
    for i in range(len(d['y'])):
        Y[i], f = etiket_maskesi(d['y'][i], K, sab)
        for ff in f:
            ff['img'] = i
        tum += f
    np.savez_compressed(cikti, ysinif=Y)
    json.dump(tum, open(cikti.replace('.npz', '_parcalar.json'), 'w'))
    from collections import Counter
    print('parça sınıfları', Counter(SINIF[f['sinif']] for f in tum))
    print('görüntü başı sınıf varlığı', {SINIF[c]: int(sum((Y[i] == c).any() for i in range(len(Y)))) for c in range(1, 5)})
