#!/usr/bin/env python3
"""Taban çizgi: çok ölçekli Sato sırt süzgeci + eşik + iskelet (öğrenmesiz).
python3 taban_sirt.py VERI.npz AYRIM.json KUME [yuzdelik]"""
import sys, os, json
import numpy as np, cv2
from skimage.filters import sato, apply_hysteresis_threshold
from skimage.morphology import remove_small_objects
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from olcut import iskelet, karsilastir, ozet
from bolge import avuc_maskesi, degerlendirme_bolgesi


def sirt(img, px_mm, sig_mm=(0.5, 0.8, 1.2)):
    L = cv2.cvtColor(img, cv2.COLOR_BGR2LAB)[..., 0].astype(np.float32)
    bg = cv2.GaussianBlur(L, (0, 0), 6 * px_mm)
    Lf = L - bg
    return sato(Lf, sigmas=[s * px_mm for s in sig_mm], black_ridges=True)


def tespit(img, lm, px_mm, yuz=93.0, alt=85.0, min_mm=8.0):
    roi = degerlendirme_bolgesi(img, lm, px_mm)
    r = sirt(img, px_mm)
    r[~roi] = 0
    v = r[roi]
    hi, lo = np.percentile(v, yuz), np.percentile(v, alt)
    b = apply_hysteresis_threshold(r, lo, hi)
    sk = iskelet(b)
    sk = remove_small_objects(sk, max_size=int(min_mm * px_mm), connectivity=2)
    return sk


if __name__ == '__main__':
    d = dict(np.load(sys.argv[1])); ay = json.load(open(sys.argv[2])); kume = sys.argv[3]
    yuz = float(sys.argv[4]) if len(sys.argv) > 4 else 93.0
    idx = [i for i, n in enumerate(d['adlar']) if ay[str(n)] == kume]
    s = []
    for i in idx:
        pm = float(d['px_mm'][i])
        sk = tespit(d['x'][i], d['lm'][i], pm, yuz=yuz, alt=yuz - 8)
        bol = degerlendirme_bolgesi(d['x'][i], d['lm'][i], pm)
        s.append(karsilastir(sk & bol, iskelet((d['y'][i] > 0) & bol), pm))
    print(kume, 'yüzdelik', yuz, ozet(s))
