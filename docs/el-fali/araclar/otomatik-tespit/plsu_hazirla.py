#!/usr/bin/env python3
"""PLSU görüntü+maskelerini kanonik avuç kesitine çevirir.
python3 plsu_hazirla.py PLSU_KLASORU ISARETLER.json CIKTI.npz [K]
Çıktı: x (N,K,K,3) uint8, y (N,K,K) uint8 (0/1), adlar, M (N,2,3), aynala, px_mm_kanonik
"""
import sys, os, json
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from kanonik import cerceve, uygula, noktalar

root, lmf, out = sys.argv[1:4]
K = int(sys.argv[4]) if len(sys.argv) > 4 else 384
lm = json.load(open(lmf))
X, Y, names, Ms, mir, pxmm, P = [], [], [], [], [], [], []
for n in sorted(lm):
    if lm[n] is None:
        continue
    p = np.array(lm[n]['img'])
    M, aynala, L = cerceve(p, K)
    im = cv2.imread(os.path.join(root, 'img', n))
    mk = cv2.imread(os.path.join(root, 'Mask', n.rsplit('.', 1)[0] + '.png'), cv2.IMREAD_GRAYSCALE)
    if aynala:
        pass  # afin matris aynalamayı içeriyor
    xi = uygula(im, M, K, cv2.INTER_AREA)
    yi = uygula(mk, M, K, cv2.INTER_LINEAR, border=0)
    X.append(xi); Y.append((yi > 127).astype(np.uint8)); names.append(n); Ms.append(M); mir.append(aynala)
    s = np.hypot(*M[0, :2])
    pxmm.append(lm[n]['px_mm'] * s)
    P.append(noktalar(M, p))
np.savez_compressed(out, x=np.array(X), y=np.array(Y), adlar=np.array(names), M=np.array(Ms),
                    aynala=np.array(mir), px_mm=np.array(pxmm), lm=np.array(P))
print(len(X), 'aynalanan', sum(mir), 'kanonik px/mm medyan', np.median(pxmm), 'min', np.min(pxmm), 'max', np.max(pxmm))
