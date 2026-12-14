"""İskeleti dallara ayırır, kavşaklarda yön sürekliliğine göre dalları birleştirip çizgi parçaları (polyline) üretir."""
import numpy as np
from scipy.ndimage import convolve, label, binary_dilation
from skimage.morphology import skeletonize

N8 = [(-1, -1), (-1, 0), (-1, 1), (0, -1), (0, 1), (1, -1), (1, 0), (1, 1)]


def _sirala(pix):
    """Bir dalın piksellerini uçtan uca sıralar (açgözlü komşu yürüyüşü)."""
    s = set(map(tuple, pix))
    def komsu(p):
        return [(p[0] + a, p[1] + b) for a, b in N8 if (p[0] + a, p[1] + b) in s]
    uclar = [p for p in s if len(komsu(p)) <= 1]
    bas = uclar[0] if uclar else next(iter(s))
    yol = [bas]; gor = {bas}
    while True:
        k = [q for q in komsu(yol[-1]) if q not in gor]
        if not k:
            break
        # önce 4-komşu (köşegenden önce)
        k.sort(key=lambda q: abs(q[0] - yol[-1][0]) + abs(q[1] - yol[-1][1]))
        yol.append(k[0]); gor.add(k[0])
    return np.array(yol)  # (n,2) satır,sütun


def parcalar(maske, min_px=6, birlestir_cos=0.6):
    sk = skeletonize(maske > 0) if maske.dtype != bool or not maske.any() else skeletonize(maske)
    if not sk.any():
        return []
    nb = convolve(sk.astype(np.int32), np.ones((3, 3), np.int32), mode='constant') - 1
    nb[~sk] = 0
    kav = sk & (nb >= 3)
    kd = binary_dilation(kav, np.ones((3, 3), bool))
    dal = sk & ~kd
    lb, n = label(dal, structure=np.ones((3, 3)))
    dallar = []
    for i in range(1, n + 1):
        pix = np.argwhere(lb == i)
        if len(pix) < 2:
            continue
        dallar.append(_sirala(pix))
    # kavşak kümeleri
    kl, kn = label(kd & sk | kav, structure=np.ones((3, 3)))
    kl = binary_dilation(kl > 0, np.ones((5, 5), bool)) * 0 + kl  # yalnızca etiket için
    kld, _ = label(binary_dilation(kd, np.ones((3, 3), bool)), structure=np.ones((3, 3)))
    # her dal ucunun bağlı olduğu kavşak ve yönü
    uclar = {}
    for di, d in enumerate(dallar):
        for taraf, (u, ic) in enumerate([(d[0], d[min(6, len(d) - 1)]), (d[-1], d[max(-7, -len(d))])]):
            j = kld[u[0], u[1]]
            if j == 0:
                continue
            v = (u - ic).astype(float)
            nv = np.linalg.norm(v)
            if nv == 0:
                continue
            uclar.setdefault(j, []).append((di, taraf, v / nv))
    # birleşim: kavşaktaki uçları en düz devam edecek şekilde eşle
    ebeveyn = list(range(len(dallar)))
    def bul(a):
        while ebeveyn[a] != a:
            ebeveyn[a] = ebeveyn[ebeveyn[a]]; a = ebeveyn[a]
        return a
    for j, lst in uclar.items():
        cift = []
        for a in range(len(lst)):
            for b in range(a + 1, len(lst)):
                if lst[a][0] == lst[b][0]:
                    continue
                c = -float(np.dot(lst[a][2], lst[b][2]))   # karşılıklı gelen yönler: v_a ≈ -v_b
                cift.append((c, a, b))
        cift.sort(reverse=True); kul = set()
        for c, a, b in cift:
            if c < birlestir_cos or a in kul or b in kul:
                continue
            kul |= {a, b}
            ebeveyn[bul(lst[a][0])] = bul(lst[b][0])
    gruplar = {}
    for di in range(len(dallar)):
        gruplar.setdefault(bul(di), []).append(dallar[di])
    out = [np.vstack(g) for g in gruplar.values()]
    return [p for p in out if len(p) >= min_px]
