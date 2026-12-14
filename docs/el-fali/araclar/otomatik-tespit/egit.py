#!/usr/bin/env python3
"""U-Net eğitimi (CPU). python3 egit.py VERI.npz AYRIM.json CIKTI_KLASORU [--devir N] [--kesit 256]
Bozulmalar: döndürme/ölçek, ışık yönü gradyanı, gölge, renk/kontrast/gama, bulanıklık, gürültü, JPEG."""
import sys, os, json, time, math, random
import numpy as np, cv2, torch
import torch.nn.functional as F
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ag import UNet, girdi_hazirla
from bolge import avuc_maskesi, degerlendirme_bolgesi
from olcut import iskelet, karsilastir, ozet


def arg(ad, vars):
    return type(vars)(sys.argv[sys.argv.index(ad) + 1]) if ad in sys.argv else vars


def boz(img, msk, roi, rng, sinif=None):
    K = img.shape[0]
    # geometri
    a = rng.uniform(-18, 18); s = rng.uniform(0.85, 1.18)
    M = cv2.getRotationMatrix2D((K / 2 + rng.uniform(-15, 15), K / 2 + rng.uniform(-15, 15)), a, s)
    img = cv2.warpAffine(img, M, (K, K), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_REFLECT)
    msk = cv2.warpAffine(msk.astype(np.float32), M, (K, K), flags=cv2.INTER_LINEAR) > 0.5
    if sinif is not None:
        sinif = cv2.warpAffine(sinif, M, (K, K), flags=cv2.INTER_NEAREST)
    roi = cv2.warpAffine(roi.astype(np.uint8), M, (K, K), flags=cv2.INTER_NEAREST) > 0
    f = img.astype(np.float32)
    # yönlü ışık gradyanı ve yumuşak gölge
    if rng.random() < 0.7:
        th = rng.uniform(0, 2 * math.pi); g = rng.uniform(0.15, 0.55)
        yy, xx = np.mgrid[0:K, 0:K].astype(np.float32) / K - 0.5
        f *= (1 + g * (xx * math.cos(th) + yy * math.sin(th)))[..., None]
    if rng.random() < 0.3:
        c = (rng.uniform(0, K), rng.uniform(0, K)); r = rng.uniform(0.2, 0.6) * K
        yy, xx = np.mgrid[0:K, 0:K].astype(np.float32)
        sh = np.exp(-((xx - c[0]) ** 2 + (yy - c[1]) ** 2) / (2 * r * r))
        f *= (1 - rng.uniform(0.2, 0.5) * sh)[..., None]
    # renk / kontrast / gama
    f *= rng.uniform(0.85, 1.15, 3)[None, None, :]
    mu = f.mean((0, 1), keepdims=True)
    f = (f - mu) * rng.uniform(0.6, 1.4) + mu * rng.uniform(0.7, 1.25)
    f = np.clip(f, 0, 255)
    f = 255 * (f / 255) ** rng.uniform(0.7, 1.4)
    if rng.random() < 0.4:
        f = cv2.GaussianBlur(f, (0, 0), rng.uniform(0.3, 1.3))
    if rng.random() < 0.5:
        f += rng.normal(0, rng.uniform(1, 8), f.shape)
    img = np.clip(f, 0, 255).astype(np.uint8)
    if rng.random() < 0.5:
        q = int(rng.uniform(35, 95))
        img = cv2.imdecode(cv2.imencode('.jpg', img, [cv2.IMWRITE_JPEG_QUALITY, q])[1], 1)
    if sinif is not None:
        return img, msk, roi, sinif
    return img, msk, roi


def kayip(logit, hedef, agirlik, sinif=None):
    if logit.shape[1] > 1:
        l = kayip(logit[:, :1], hedef, agirlik)
        if sinif is not None:
            m = sinif > 0
            if m.any():
                ce = F.cross_entropy(logit[:, 1:], (sinif - 1).clamp(min=0), reduction='none')
                l = l + 0.5 * (ce * m).sum() / m.sum()
        return l
    bce = F.binary_cross_entropy_with_logits(logit, hedef, weight=agirlik, pos_weight=torch.tensor(4.0))
    p = torch.sigmoid(logit) * agirlik
    t = hedef * agirlik
    dice = 1 - (2 * (p * t).sum((1, 2, 3)) + 1) / (p.sum((1, 2, 3)) + t.sum((1, 2, 3)) + 1)
    return bce + dice.mean()


def degerlendir(net, d, idx, rois, bolgeler, esikler=(0.3, 0.4, 0.5, 0.6, 0.7)):
    net.eval()
    olas = []; sinif = []
    with torch.no_grad():
        for j in range(0, len(idx), 8):
            ii = idx[j:j + 8]
            x = torch.from_numpy(np.stack([girdi_hazirla(d['x'][i], rois[i]) for i in ii]))
            o = net(x)
            olas += list(torch.sigmoid(o[:, 0]).numpy())
            if o.shape[1] > 1:
                sinif += list(o[:, 1:].argmax(1).numpy() + 1)
    sonuc = {}
    for e in esikler:
        s = []
        for k, i in enumerate(idx):
            bol = bolgeler[i]
            b = (olas[k] > e) & bol
            s.append(karsilastir(iskelet(b), iskelet((d['y'][i] > 0) & bol), float(d['px_mm'][i])))
        sonuc[e] = ozet(s)
    if sinif and 'ysinif' in d:
        e = max(sonuc, key=lambda k: sonuc[k]['F1@2.0'])
        for c, ad in enumerate(['kalp', 'akil', 'hayat', 'kader'], 1):
            s = []
            for k, i in enumerate(idx):
                bol = bolgeler[i]
                b = (olas[k] > e) & bol & (sinif[k] == c)
                g = (d['ysinif'][i] == c) & bol
                s.append(karsilastir(iskelet(b), iskelet(g), float(d['px_mm'][i])))
            o = ozet(s)
            sonuc[e]['F1@2_' + ad] = o['F1@2.0']
    net.train()
    return sonuc


def main():
    veri, ayr, out = sys.argv[1:4]
    os.makedirs(out, exist_ok=True)
    devir = arg('--devir', 40); kes = arg('--kesit', 256); bs = arg('--grup', 8)
    torch.set_num_threads(arg('--is', 4))
    d = dict(np.load(veri)); ay = json.load(open(ayr))
    sinif_yolu = arg('--sinif', '')
    if sinif_yolu:
        d['ysinif'] = np.load(sinif_yolu)['ysinif']
    cikis = 5 if sinif_yolu else 1
    ad = [str(n) for n in d['adlar']]
    tr = [i for i, n in enumerate(ad) if ay[n] == 'egitim']
    va = [i for i, n in enumerate(ad) if ay[n] == 'dogrulama']
    if arg('--sinir', 0):   # hızlı deneme için
        tr, va = tr[:arg('--sinir', 0)], va[:arg('--sinir', 0)]
    rois = [avuc_maskesi(d['x'][i], d['lm'][i], float(d['px_mm'][i]), pay_mm=12.0) for i in range(len(ad))]
    bolgeler = {i: degerlendirme_bolgesi(d['x'][i], d['lm'][i], float(d['px_mm'][i])) for i in va}
    net = UNet(cikis=cikis)
    opt = torch.optim.AdamW(net.parameters(), lr=2e-3, weight_decay=1e-4)
    adim_devir = math.ceil(len(tr) / bs)
    sch = torch.optim.lr_scheduler.OneCycleLR(opt, max_lr=3e-3, total_steps=devir * adim_devir, pct_start=0.1)
    rng = np.random.default_rng(1)
    K = d['x'].shape[1]
    en_iyi = -1; gunluk = []
    for ep in range(devir):
        t0 = time.time(); random.Random(ep).shuffle(tr); tk = 0
        for b in range(adim_devir):
            ii = tr[b * bs:(b + 1) * bs]
            X, Y, W, C = [], [], [], []
            for i in ii:
                if cikis > 1:
                    im, mk, roi, cs = boz(d['x'][i], d['y'][i] > 0, rois[i], rng, d['ysinif'][i])
                else:
                    im, mk, roi = boz(d['x'][i], d['y'][i] > 0, rois[i], rng); cs = None
                oy, ox = rng.integers(0, K - kes + 1, 2)
                sl = (slice(oy, oy + kes), slice(ox, ox + kes))
                X.append(girdi_hazirla(im[sl], roi[sl]))
                Y.append(mk[sl].astype(np.float32)[None])
                # avuç dışını az ağırlıkla öğren (kenar/parmak kıvrımları yanlış pozitif olmasın)
                W.append(np.where(roi[sl], 1.0, 0.3).astype(np.float32)[None])
                if cs is not None:
                    C.append(cs[sl].astype(np.int64))
            X, Y, W = map(lambda a: torch.from_numpy(np.stack(a)), (X, Y, W))
            l = kayip(net(X), Y, W, torch.from_numpy(np.stack(C)) if C else None)
            opt.zero_grad(); l.backward(); opt.step(); sch.step(); tk += l.item()
        kayit = dict(devir=ep + 1, kayip=round(tk / adim_devir, 4), sure=round(time.time() - t0))
        if (ep + 1) % 4 == 0 or ep == devir - 1:
            r = degerlendir(net, d, va, rois, bolgeler)
            e, rr = max(r.items(), key=lambda kv: kv[1]['F1@2.0'])
            kayit.update(esik=e, **rr)
            if rr['F1@2.0'] > en_iyi:
                en_iyi = rr['F1@2.0']
                torch.save(dict(durum=net.state_dict(), esik=e, k=(16, 32, 64, 128, 192), cikis=cikis), os.path.join(out, 'en_iyi.pt'))
        torch.save(dict(durum=net.state_dict(), k=(16, 32, 64, 128, 192), cikis=cikis), os.path.join(out, 'son.pt'))
        gunluk.append(kayit); print(json.dumps(kayit), flush=True)
        json.dump(gunluk, open(os.path.join(out, 'gunluk.json'), 'w'), indent=1)


if __name__ == '__main__':
    main()
