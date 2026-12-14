"""İki eğri (polyline) arası ölçütler, mm cinsinden: ortalama/medyan/en büyük sapma, uç nokta hataları,
kapsama (referansın ne kadarı tahmine 1,5 mm'den yakın)."""
import numpy as np


def yogunlastir(p, adim=1.0):
    p = np.asarray(p, float)
    if len(p) < 2:
        return p
    d = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p, axis=0), axis=1))]
    t = np.arange(0, d[-1] + 1e-9, adim)
    return np.stack([np.interp(t, d, p[:, 0]), np.interp(t, d, p[:, 1])], 1)


def _en_yakin(a, b):
    from scipy.spatial import cKDTree
    return cKDTree(b).query(a)[0]


def karsilastir_egri(tahmin, ref, px_mm, tol_mm=1.5):
    t = yogunlastir(tahmin); r = yogunlastir(ref)
    d_tr = _en_yakin(t, r) / px_mm     # tahminden referansa
    d_rt = _en_yakin(r, t) / px_mm     # referanstan tahmine
    # uç noktalar: referansın her ucuna tahminin en yakın ucu
    tu = [t[0], t[-1]]; ru = [r[0], r[-1]]
    e1 = min(np.linalg.norm(ru[0] - tu[0]) + np.linalg.norm(ru[1] - tu[1]),
             np.linalg.norm(ru[0] - tu[1]) + np.linalg.norm(ru[1] - tu[0]))
    if np.linalg.norm(ru[0] - tu[0]) + np.linalg.norm(ru[1] - tu[1]) <= np.linalg.norm(ru[0] - tu[1]) + np.linalg.norm(ru[1] - tu[0]):
        u1, u2 = np.linalg.norm(ru[0] - tu[0]), np.linalg.norm(ru[1] - tu[1])
    else:
        u1, u2 = np.linalg.norm(ru[0] - tu[1]), np.linalg.norm(ru[1] - tu[0])
    ortak = d_tr <= tol_mm
    return dict(
        sapma_ort_mm=round(float(np.mean(d_tr[ortak])) if ortak.any() else float('nan'), 2),
        sapma_medyan_mm=round(float(np.median(d_tr)), 2),
        sapma_max_mm=round(float(d_tr.max()), 2),
        kapsama=round(float((d_rt <= tol_mm).mean()), 3),      # referansın bulunan payı
        kesinlik=round(float((d_tr <= tol_mm).mean()), 3),     # tahminin referans üstündeki payı
        uc1_mm=round(u1 / px_mm, 1), uc2_mm=round(u2 / px_mm, 1),
        ref_uzunluk_mm=round(len(r) / px_mm, 1), tahmin_uzunluk_mm=round(len(t) / px_mm, 1))


def karsilastir_kume(tahmin_yol, ref_pix, ref_uclar, px_mm, tol_mm=2.0):
    """Referans sırasız piksel kümesi (iskelet) ve iki ucu ile verildiğinde."""
    from scipy.spatial import cKDTree
    t = yogunlastir(tahmin_yol)
    r = np.asarray(ref_pix, float)
    d_tr = cKDTree(r).query(t)[0] / px_mm
    d_rt = cKDTree(t).query(r)[0] / px_mm
    tu = [t[0], t[-1]]; ru = [np.asarray(ref_uclar[0], float), np.asarray(ref_uclar[1], float)]
    s1 = np.linalg.norm(ru[0] - tu[0]) + np.linalg.norm(ru[1] - tu[1])
    s2 = np.linalg.norm(ru[0] - tu[1]) + np.linalg.norm(ru[1] - tu[0])
    u = sorted([np.linalg.norm(ru[0] - tu[0]), np.linalg.norm(ru[1] - tu[1])] if s1 <= s2
               else [np.linalg.norm(ru[0] - tu[1]), np.linalg.norm(ru[1] - tu[0])])
    return dict(sapma_medyan_mm=float(np.median(d_tr)), kapsama=float((d_rt <= tol_mm).mean()),
                kesinlik=float((d_tr <= tol_mm).mean()), uc_iyi_mm=u[0] / px_mm, uc_kotu_mm=u[1] / px_mm)
