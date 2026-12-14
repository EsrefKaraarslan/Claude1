#!/usr/bin/env python3
"""Avucu ortak bir çerçeveye oturtur: bilek→orta parmak kökü yukarı bakar,
sol avuçlar aynalanır (başparmak hep sağda, sağ avuç görünümü), ölçek avuç boyuna göre.

Çerçeve: L = |P0-P9| (bilek - orta parmak kökü). Merkez = P0 + 0.5 L yukarı.
Kesit KxK piksel, kenar = KENAR_L * L.
"""
import numpy as np
import cv2

KENAR_L = 1.55          # kesitin bir kenarı, avuç boyunun katı
MERKEZ_ORAN = 0.50      # merkez bilekten avuç boyunun bu kadarı yukarıda


def chirality(p):
    """(P5-P0)x(P17-P0) z bileşeni, görüntü pikselinde (y aşağı).
    Aynalanmamış arka kamera: negatif = sağ avuç ya da sol sırt."""
    a = p[5, :2] - p[0, :2]
    b = p[17, :2] - p[0, :2]
    return float(a[0] * b[1] - a[1] * b[0])


def cerceve(p, K=384, aynala=None):
    """p: (21,2+) piksel noktaları. Görüntüden kanonik kesite 2x3 afin matris döner.
    aynala None ise chirality'ye göre seçilir (pozitif → sol avuç → aynala)."""
    p = np.asarray(p, float)[:, :2]
    if aynala is None:
        aynala = chirality(p) > 0
    v = p[9] - p[0]
    L = np.linalg.norm(v)
    u = v / L                       # yukarı (görüntüde)
    r = np.array([-u[1], u[0]])     # u'yu saat yönünde 90° çevir: y aşağı eksende "sağ"
    if aynala:
        r = -r
    c = p[0] + MERKEZ_ORAN * L * u
    s = K / (KENAR_L * L)           # piksel / görüntü pikseli
    # kanonik (x,y): x = K/2 + s*(q-c)·r ; y = K/2 - s*(q-c)·u
    A = np.array([[s * r[0], s * r[1]], [-s * u[0], -s * u[1]]])
    t = np.array([K / 2, K / 2]) - A @ c
    return np.hstack([A, t[:, None]]), bool(aynala), float(L)


def uygula(img, M, K, interp=cv2.INTER_AREA, border=255):
    return cv2.warpAffine(img, M, (K, K), flags=interp, borderMode=cv2.BORDER_CONSTANT,
                          borderValue=(border,) * 3 if img.ndim == 3 else border)


def ters(M):
    return cv2.invertAffineTransform(M)


def noktalar(M, p):
    p = np.asarray(p, float)[:, :2]
    return p @ M[:, :2].T + M[:, 2]
