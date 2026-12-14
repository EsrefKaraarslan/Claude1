#!/usr/bin/env python3
"""Otomatik tespiti elle doğrulanmış referans çizgilerle karşılaştırır ve kaplama görüntüsü çizer.
python3 kendi_test.py MODEL.pt EL_MODELI.task REFERANS.json CIKTI_KLASORU [--ince N]"""
import sys, os, json
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import boru
from egri_olcut import karsilastir_egri
from bolge import ten_maskesi

RENK = {'kalp': (0, 0, 255), 'akil': (0, 170, 0), 'hayat': (255, 80, 0), 'kader': (0, 140, 255)}


def ciz(bgr, sonuc, ref=None, gen=1400):
    k = gen / bgr.shape[1]
    im = cv2.resize(bgr, (gen, round(bgr.shape[0] * k)), interpolation=cv2.INTER_AREA)
    if ref:
        for ad, r in ref.items():
            q = (np.array(r['uzatilmis']) * k).astype(np.int32)
            cv2.polylines(im, [q], False, (255, 255, 255), 5, cv2.LINE_AA)
    for ad, c in sonuc['cizgiler'].items():
        q = (c['yol'] * k).astype(np.int32)
        cv2.polylines(im, [q], False, RENK[ad], 2, cv2.LINE_AA)
    return im


def main():
    model, task, refp, out = sys.argv[1:5]
    ince = int(sys.argv[sys.argv.index('--ince') + 1]) if '--ince' in sys.argv else None
    os.makedirs(out, exist_ok=True)
    net, esik = boru.ag_yukle(model)
    el = boru.ElBulucu(task)
    ref = json.load(open(refp))
    base = os.path.dirname(os.path.abspath(refp))
    tum = {}
    for ad, r in ref.items():
        foto = r['foto'] if os.path.isabs(r['foto']) else os.path.join(base, '..', r['foto'])
        bgr = cv2.imread(foto)
        s = boru.calistir(bgr, net, esik, el, ince_kat=ince)
        # referans uçlarını ten maskesine kırp: kırışık avuç dışında (arka planda) olamaz
        ten = ten_maskesi(bgr, s['lm'], s['px_mm'])
        H, W = ten.shape
        for cad, rc in r['cizgiler'].items():
            q = np.array(rc['uzatilmis'])
            ic = ten[np.clip(q[:, 1].astype(int), 0, H - 1), np.clip(q[:, 0].astype(int), 0, W - 1)]
            if ic.any():
                i0, i1 = np.argmax(ic), len(ic) - np.argmax(ic[::-1])
                if i0 > 0 or i1 < len(q):
                    print('   referans', cad, 'ten dışı uç kırpıldı:', i0, len(q) - i1, 'nokta')
                rc['uzatilmis'] = q[i0:i1].tolist()
        res = {}
        for cad, rc in r['cizgiler'].items():
            if cad not in s['cizgiler']:
                res[cad] = 'bulunamadı'; continue
            res[cad] = karsilastir_egri(s['cizgiler'][cad]['yol'], np.array(rc['uzatilmis']), s['px_mm'])
        for cad in s['cizgiler']:
            if cad not in r['cizgiler']:
                res[cad] = dict(fazla=True, uzunluk_mm=round(s['cizgiler'][cad]['uzunluk_mm'], 1))
        tum[ad] = dict(px_mm=round(s['px_mm'], 2), sonuc=res)
        cv2.imwrite(os.path.join(out, f'{ad}_kaplama.jpg'), ciz(bgr, s, r['cizgiler']))
        print(ad, 'px/mm', round(s['px_mm'], 2))
        for cad, v in res.items():
            print('  ', cad, v)
    json.dump(tum, open(os.path.join(out, 'sonuc.json'), 'w'), indent=1, ensure_ascii=False)


if __name__ == '__main__':
    main()
