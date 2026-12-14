#!/usr/bin/env python3
"""Uç uzatma ayarlarını PLSU doğrulama kümesi ve elle doğrulanmış kişisel referanslarla birlikte karşılaştırır.
Ağ çıktısı her görüntü için bir kez hesaplanır; yalnızca son işlem ayarları değişir.
python3 ayar_ara.py MODEL.pt VERI_KOK KUME N CIKTI.json [--kendi EL_MODELI.task REFERANS.json]
VERI_KOK: plsu/PLSU, plsu_lm.json, plsu384.npz, plsu384_sinif.npz, ayrim.json dosyalarını içeren çalışma klasörü."""
import sys, os, json
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import boru
from plsu_cizgi_test import gt_cizgi
from egri_olcut import karsilastir_kume, karsilastir_egri
from bolge import ten_maskesi

AYARLAR = {
    'kapali': None,
    'e35_b4': dict(esik_oran=0.35, bosluk_mm=4.0),
    'e50_b4': dict(esik_oran=0.5, bosluk_mm=4.0),
    'e50_b25': dict(esik_oran=0.5, bosluk_mm=2.5),
    'e65_b25': dict(esik_oran=0.65, bosluk_mm=2.5),
    'e35_b25_m25': dict(esik_oran=0.35, bosluk_mm=2.5, en_cok_mm=25),
}

_bellek = {}
_orj = boru.ag_calistir


def _ag(net, img_k, roi, aci=(-8, 0, 8)):
    k = (_anahtar[0], aci)
    if k not in _bellek:
        _bellek.clear()
        _bellek[k] = _orj(net, img_k, roi, aci)
    return _bellek[k]


boru.ag_calistir = _ag
_anahtar = [None]


def ozet(lst):
    if not lst:
        return {}
    ku = np.array([q['uc_kotu_mm'] for q in lst])
    return dict(n=len(lst), uc_kotu_medyan=round(float(np.median(ku)), 2), uc_kotu_ort=round(float(ku.mean()), 2),
                le3=round(float((ku <= 3).mean()), 3), le6=round(float((ku <= 6).mean()), 3),
                kesinlik=round(float(np.median([q['kesinlik'] for q in lst])), 3),
                kapsama=round(float(np.median([q['kapsama'] for q in lst])), 3))


def main():
    model, kok, kume, n, out = sys.argv[1:6]
    n = int(n)
    net, esik = boru.ag_yukle(model)
    lm = json.load(open(os.path.join(kok, 'plsu_lm.json')))
    d = dict(np.load(os.path.join(kok, 'plsu384.npz')))
    ys = np.load(os.path.join(kok, 'plsu384_sinif.npz'))['ysinif']
    ay = json.load(open(os.path.join(kok, 'ayrim.json')))
    idx = [i for i, a in enumerate(d['adlar']) if ay[str(a)] == kume][:n]
    sonuc = {a: {ad: [] for ad in boru.ADLAR.values()} for a in AYARLAR}
    for j, i in enumerate(idx):
        ad_img = str(d['adlar'][i])
        _anahtar[0] = ad_img
        bgr = cv2.imread(os.path.join(kok, 'plsu', 'PLSU', 'img', ad_img))
        v = lm[ad_img]
        for an, ay_ in AYARLAR.items():
            s = boru.calistir(bgr, net, esik, None, isaret=(np.array(v['img'])[:, :2], np.array(v['world'])), ince_kat=2,
                              uzatma=ay_ is not None, uzat_ayar=ay_)
            pxk = float(d['px_mm'][i])
            for c, ad in boru.ADLAR.items():
                g = gt_cizgi(ys[i], c, s['M'], pxk); t = s['cizgiler'].get(ad)
                if g is None or t is None:
                    continue
                o = karsilastir_kume(t['yol'], g[0], g[1], s['px_mm'])
                if o['kesinlik'] < 0.3 and o['kapsama'] < 0.3:
                    continue
                sonuc[an][ad].append(o)
        if j % 10 == 9:
            print('görüntü', j + 1, flush=True)
    rapor = {an: {ad: ozet(l) for ad, l in v.items()} for an, v in sonuc.items()}
    if '--kendi' in sys.argv:
        k = sys.argv.index('--kendi')
        el = boru.ElBulucu(sys.argv[k + 1]); ref = json.load(open(sys.argv[k + 2]))
        base = os.path.dirname(os.path.abspath(sys.argv[k + 2]))
        for ad, r in ref.items():
            foto = r['foto'] if os.path.isabs(r['foto']) else os.path.join(base, '..', r['foto'])
            bgr = cv2.imread(foto); _anahtar[0] = foto
            isaret = el(bgr)
            for an, ay_ in AYARLAR.items():
                s = boru.calistir(bgr, net, esik, el, ince_kat=2, isaret=isaret, uzatma=ay_ is not None, uzat_ayar=ay_)
                ten = ten_maskesi(bgr, s['lm'], s['px_mm']); H, W = ten.shape
                for cad, rc in r['cizgiler'].items():
                    q = np.array(rc['uzatilmis'])
                    ic = ten[np.clip(q[:, 1].astype(int), 0, H - 1), np.clip(q[:, 0].astype(int), 0, W - 1)]
                    if ic.any():
                        q = q[np.argmax(ic): len(ic) - np.argmax(ic[::-1])]
                    if cad not in s['cizgiler']:
                        rapor[an].setdefault('kendi', {})[f'{ad}_{cad}'] = 'yok'; continue
                    o = karsilastir_egri(s['cizgiler'][cad]['yol'], q, s['px_mm'])
                    rapor[an].setdefault('kendi', {})[f'{ad}_{cad}'] = (round(float(o['uc1_mm']), 1), round(float(o['uc2_mm']), 1))
    for an, v in rapor.items():
        print('==', an)
        for k_, x in v.items():
            print('  ', k_, x)
    json.dump(rapor, open(out, 'w'), indent=1, ensure_ascii=False)


if __name__ == '__main__':
    main()
