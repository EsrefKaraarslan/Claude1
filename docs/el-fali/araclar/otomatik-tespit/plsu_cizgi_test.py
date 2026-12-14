#!/usr/bin/env python3
"""PLSU üzerinde çizgi düzeyi ölçüm: her ana çizgi bulundu mu, doğru adla mı, uçlar kaç mm şaşıyor.
python3 plsu_cizgi_test.py MODEL.pt PLSU_KLASORU ISARETLER.json VERI.npz SINIF.npz AYRIM.json KUME [--n N]
       [--uzatma 0|1] [--json CIKTI.json] [--tta 0|1]"""
import sys, os, json
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import boru
from kanonik import ters
from iskelet_graf import parcalar
from egri_olcut import karsilastir_kume


def gt_cizgi(ys, c, M, px_mm_k):
    m = ys == c
    if m.sum() < 10:
        return None
    ps = [p for p in parcalar(m, min_px=4)]
    if not ps:
        return None
    pix = np.vstack(ps)
    a, b = boru._uclar(pix)
    Mi = ters(M)
    f = lambda rc: np.stack([rc[..., 1], rc[..., 0]], -1).astype(float) @ Mi[:, :2].T + Mi[:, 2]
    if len(pix) < 5 * px_mm_k:
        return None
    return f(pix), (f(a), f(b))


def main():
    model, root, lmf, veri, sinif, ayr, kume = sys.argv[1:8]
    arg = lambda k, v: sys.argv[sys.argv.index(k) + 1] if k in sys.argv else v
    n = int(arg('--n', 10 ** 9)); uzatma = arg('--uzatma', '1') == '1'; tta = arg('--tta', '1') == '1'
    jout = arg('--json', None)
    kayit = {}
    net, esik = boru.ag_yukle(model)
    lm = json.load(open(lmf)); d = dict(np.load(veri)); ys = np.load(sinif)['ysinif']; ay = json.load(open(ayr))
    idx = [i for i, a in enumerate(d['adlar']) if ay[str(a)] == kume][:n]
    st = {ad: dict(tp=0, fn=0, fp=0, olc=[]) for ad in boru.ADLAR.values()}
    for i in idx:
        ad_img = str(d['adlar'][i])
        bgr = cv2.imread(os.path.join(root, 'img', ad_img))
        v = lm[ad_img]
        s = boru.calistir(bgr, net, esik, None, isaret=(np.array(v['img'])[:, :2], np.array(v['world'])), ince_kat=2,
                          uzatma=uzatma, tta=tta)
        kayit[ad_img] = {}
        M = s['M']; pxk = float(d['px_mm'][i])
        for c, ad in boru.ADLAR.items():
            g = gt_cizgi(ys[i], c, M, pxk)
            t = s['cizgiler'].get(ad)
            if g is None and t is None:
                continue
            if g is None:
                st[ad]['fp'] += 1; continue
            if t is None:
                st[ad]['fn'] += 1; continue
            o = karsilastir_kume(t['yol'], g[0], g[1], s['px_mm'])
            kayit[ad_img][ad] = {k: round(float(x), 3) for k, x in o.items()}
            if o['kesinlik'] < 0.3 and o['kapsama'] < 0.3:   # yanlış yerde: hem kaçırma hem fazla
                st[ad]['fn'] += 1; st[ad]['fp'] += 1; continue
            st[ad]['tp'] += 1; st[ad]['olc'].append(o)
    for ad, v in st.items():
        o = v['olc']
        rap = dict(bulundu=v['tp'], kacti=v['fn'], fazla=v['fp'],
                   duyarlilik=round(v['tp'] / max(v['tp'] + v['fn'], 1), 3), kesinlik=round(v['tp'] / max(v['tp'] + v['fp'], 1), 3))
        if o:
            for k in ['sapma_medyan_mm', 'kapsama', 'kesinlik', 'uc_iyi_mm', 'uc_kotu_mm']:
                rap[k + '_medyan'] = round(float(np.median([q[k] for q in o])), 2)
            ku = np.array([q['uc_kotu_mm'] for q in o])
            rap['kotu_uc<=3mm_oran'] = round(float((ku <= 3).mean()), 3)
            rap['kotu_uc<=6mm_oran'] = round(float((ku <= 6).mean()), 3)
            rap['kapsama>=0.9_oran'] = round(float((np.array([q['kapsama'] for q in o]) >= 0.9).mean()), 3)
        print(ad, rap)
    if jout:
        json.dump(kayit, open(jout, 'w'), indent=0)


if __name__ == '__main__':
    main()
