#!/usr/bin/env python3
"""Çizgi tespiti ölçütleri: mm toleranslı kesinlik/duyarlılık/F1 ve merkez-çizgi sapması.

Tahmin ve doğru maske ikisi de iskelete (1 px merkez çizgi) indirgenir.
kesinlik  = tahmin iskeletinin, doğru iskelete tau mm'den yakın olan payı
duyarlılık = doğru iskeletin, tahmin iskeletine tau mm'den yakın olan payı
"""
import numpy as np
from scipy.ndimage import distance_transform_edt
from skimage.morphology import skeletonize


def iskelet(b):
    b = np.asarray(b) > 0
    return skeletonize(b) if b.any() else b


def karsilastir(pred_sk, gt_sk, px_mm, taus=(1.0, 2.0, 3.0)):
    """Sayımları döner; birleştirme için toplanabilir."""
    pred_sk = pred_sk > 0
    gt_sk = gt_sk > 0
    np_, ng = int(pred_sk.sum()), int(gt_sk.sum())
    out = dict(n_pred=np_, n_gt=ng)
    if ng:
        dgt = distance_transform_edt(~gt_sk) / px_mm      # her pikselin doğru çizgiye uzaklığı (mm)
    if np_:
        dpr = distance_transform_edt(~pred_sk) / px_mm
    for t in taus:
        out[f'tp_p@{t}'] = int((dgt[pred_sk] <= t).sum()) if (ng and np_) else 0
        out[f'tp_r@{t}'] = int((dpr[gt_sk] <= t).sum()) if (ng and np_) else 0
    # eşleşen tahmin piksellerinin ortalama sapması (3 mm içinde)
    if ng and np_:
        d = dgt[pred_sk]
        d = d[d <= 3.0]
        out['sapma_top'] = float(d.sum())
        out['sapma_n'] = int(d.size)
    else:
        out['sapma_top'] = 0.0
        out['sapma_n'] = 0
    return out


def ozet(sayimlar, taus=(1.0, 2.0, 3.0)):
    tot = {}
    for s in sayimlar:
        for k, v in s.items():
            tot[k] = tot.get(k, 0) + v
    r = {}
    for t in taus:
        p = tot[f'tp_p@{t}'] / max(tot['n_pred'], 1)
        rc = tot[f'tp_r@{t}'] / max(tot['n_gt'], 1)
        r[f'P@{t}'] = round(p, 4)
        r[f'R@{t}'] = round(rc, 4)
        r[f'F1@{t}'] = round(2 * p * rc / max(p + rc, 1e-9), 4)
    r['sapma_mm'] = round(tot['sapma_top'] / max(tot['sapma_n'], 1), 3)
    # görüntü başı F1@2 ortalaması
    f = []
    for s in sayimlar:
        p = s['tp_p@2.0'] / max(s['n_pred'], 1)
        rc = s['tp_r@2.0'] / max(s['n_gt'], 1)
        f.append(2 * p * rc / max(p + rc, 1e-9))
    r['F1@2_goruntu_ort'] = round(float(np.mean(f)), 4)
    r['F1@2_goruntu_p10'] = round(float(np.percentile(f, 10)), 4)
    return r
