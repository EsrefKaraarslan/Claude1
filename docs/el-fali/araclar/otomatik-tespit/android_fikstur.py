#!/usr/bin/env python3
"""Android (Kotlin) çizgi hattı ile Python hattının uçtan uca eşleşme testi için ara veri yazar.
Ağ çıktısı (P, Q), avuç bölgesi, 2× kanonik fotoğraf kesiti ve Python'un bulduğu çizgiler bir klasöre yazılır;
Kotlin testi (LineParityTest) KOTLIN_FIKSTUR ortam değişkeni bu klasörü gösterdiğinde onları okur.
Kişisel fotoğraftan üretilen klasör depoya konmaz.
python3 android_fikstur.py FOTO EL_MODELI.task MODEL.pt CIKTI_KLASORU"""
import sys, os, json
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import boru
from kanonik import uygula, noktalar


def main():
    foto, task, model, out = sys.argv[1:5]
    os.makedirs(out, exist_ok=True)
    net, esik = boru.ag_yukle(model)
    el = boru.ElBulucu(task)
    bgr = cv2.imread(foto)
    s = boru.calistir(bgr, net, esik, el, ince_kat=2)
    M = s['M']; K = s['Pk'].shape[0]; f = 2
    ip = s['lm']
    lm_k = noktalar(M, ip)
    pxmm_k = s['px_mm'] * np.hypot(*M[0, :2])
    from bolge import avuc_maskesi
    img_k = uygula(bgr, M, K)
    bol = avuc_maskesi(img_k, lm_k, pxmm_k, pay_mm=16.0)
    Mh = M * f
    img_h = uygula(bgr, Mh, K * f, cv2.INTER_AREA)
    argb = (0xFF << 24) | (img_h[..., 2].astype(np.uint32) << 16) | (img_h[..., 1].astype(np.uint32) << 8) | img_h[..., 0].astype(np.uint32)
    s['Pk'].astype('<f4').tofile(os.path.join(out, 'P.f32'))
    s['Q'].astype('<f4').tofile(os.path.join(out, 'Q.f32'))
    bol.astype(np.uint8).tofile(os.path.join(out, 'region.u8'))
    argb.astype('<u4').tofile(os.path.join(out, 'argb.i32'))
    meta = dict(K=int(K), factor=f, threshold=float(esik), canonPxPerMm=float(pxmm_k), imagePxPerMm=float(s['px_mm']),
                M=M.ravel().tolist(), mirrored=bool(s['aynala']), L=float(np.hypot(*(ip[9] - ip[0]))),
                canonPts=lm_k.tolist(),
                lines={ad: dict(points=c['yol'].tolist(), lengthMm=c['uzunluk_mm']) for ad, c in s['cizgiler'].items()})
    json.dump(meta, open(os.path.join(out, 'meta.json'), 'w'))
    # JSON ayrıştırıcısı gerektirmeyen düz metin kopyası (JVM birim testi için)
    with open(os.path.join(out, 'meta.txt'), 'w') as fh:
        for k in ['K', 'factor', 'threshold', 'canonPxPerMm', 'imagePxPerMm', 'mirrored', 'L']:
            fh.write(f'{k} {int(meta[k]) if isinstance(meta[k], bool) else meta[k]}\n')
        fh.write('M ' + ' '.join(map(str, meta['M'])) + '\n')
        fh.write('canonPts ' + ' '.join(f'{x} {y}' for x, y in meta['canonPts']) + '\n')
        for ad, c in meta['lines'].items():
            fh.write(f'line {ad} {c["lengthMm"]} ' + ' '.join(f'{x:.2f} {y:.2f}' for x, y in c['points']) + '\n')
    print({ad: round(c['uzunluk_mm'], 1) for ad, c in s['cizgiler'].items()})


if __name__ == '__main__':
    main()
