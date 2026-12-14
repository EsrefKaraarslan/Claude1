"""Avuç bölgesi maskesi (kanonik kesitte): iskelet noktalarının dışbükey zarfı, biraz genişletilmiş, ten ile kesişimi."""
import numpy as np, cv2

AVUC = [0, 1, 2, 5, 9, 13, 17]


def avuc_maskesi(img, lm, px_mm, pay_mm=6.0, ten=True):
    K = img.shape[0]
    hull = cv2.convexHull(np.asarray(lm)[AVUC, :2].astype(np.float32)).astype(np.int32)
    m = np.zeros((K, K), np.uint8)
    cv2.fillConvexPoly(m, hull, 1)
    r = max(1, int(round(pay_mm * px_mm)))
    m = cv2.dilate(m, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * r + 1, 2 * r + 1)))
    if ten:
        hsv = cv2.cvtColor(img, cv2.COLOR_BGR2HSV)
        # beyaz arka planı ve dolgu alanını at: düşük doygunluk + yüksek parlaklık
        bg = (hsv[..., 1] < 25) & (hsv[..., 2] > 200)
        m[bg] = 0
    return m.astype(bool)


DEG_PAY_MM = 16.0   # değerlendirme bölgesi: avuç zarfı + 16 mm, ten ile kesişim (doğru çizgilerin %99,3'ü içinde)


def degerlendirme_bolgesi(img, lm, px_mm):
    return avuc_maskesi(img, lm, px_mm, pay_mm=DEG_PAY_MM)


def ten_maskesi(bgr, lm, px_mm, k=4.0, kapat_mm=2.0):
    """Avucun kendi renginden öğrenilen ten maskesi. Avuç içinden (eklem gövdesinin 6 mm içi) Lab a*, b*
    medyanı ve MAD'ı alınır; renk uzaklığı k MAD'dan küçük ve çok karanlık olmayan pikseller ten sayılır.
    Kırışıklar (biraz koyu/kırmızı) delik bırakmasın diye kapatma ve delik doldurma yapılır; avuç içine
    bağlı en büyük parça tutulur. Desenli/gri kumaş, beyaz çarşaf gibi arka planları ayırır."""
    from scipy.ndimage import binary_fill_holes, label
    lab = cv2.cvtColor(bgr, cv2.COLOR_BGR2LAB).astype(np.float32)
    ic = np.zeros(bgr.shape[:2], np.uint8)
    cv2.fillConvexPoly(ic, cv2.convexHull(np.asarray(lm)[[0, 1, 5, 9, 13, 17]].astype(np.int32)), 1)
    e = max(1, int(6 * px_mm))
    ic2 = cv2.erode(ic, np.ones((e, e), np.uint8))
    if ic2.sum() > 50:
        ic = ic2
    v = lab[ic > 0]
    if len(v) < 50:
        return np.ones(bgr.shape[:2], bool)
    med = np.median(v, 0)
    mad = np.median(np.abs(v - med), 0) * 1.4826
    da = np.abs(lab[..., 1] - med[1]) / max(mad[1], 1.5)
    db = np.abs(lab[..., 2] - med[2]) / max(mad[2], 1.5)
    m = (np.hypot(da, db) < k) & (lab[..., 0] > 0.35 * med[0])
    kk = max(3, int(kapat_mm * px_mm) | 1)
    m = cv2.morphologyEx(m.astype(np.uint8), cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (kk, kk)))
    m = binary_fill_holes(m > 0)
    lb, n = label(m)
    if n > 1:
        ids = np.unique(lb[(ic > 0) & m])
        ids = ids[ids > 0]
        if len(ids):
            m = np.isin(lb, ids)
    return m
