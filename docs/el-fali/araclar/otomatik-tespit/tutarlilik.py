#!/usr/bin/env python3
"""Etiketsiz kararlılık testi: aynı elin video karelerinde bulunan çizgiler, kareler birbirine
hizalandıktan sonra ne kadar üst üste düşüyor (mm)?
python3 tutarlilik.py MODEL.pt EL_MODELI.task KARE_KLASORU CIKTI_ONEKI [--n 15]"""
import sys, os, json, itertools
import numpy as np, cv2
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import boru
from egri_olcut import yogunlastir
from scipy.spatial import cKDTree

RENK = {'kalp': (0, 0, 255), 'akil': (0, 170, 0), 'hayat': (255, 80, 0), 'kader': (0, 140, 255)}


def egim(wp):
    n = np.cross(wp[5] - wp[0], wp[17] - wp[0])
    return float(np.degrees(np.arccos(abs(n[2]) / np.linalg.norm(n))))


def keskinlik(bgr, ip):
    hull = cv2.convexHull(ip[[0, 1, 2, 5, 9, 13, 17]].astype(np.float32)).astype(np.int32)
    m = np.zeros(bgr.shape[:2], np.uint8); cv2.fillConvexPoly(m, hull, 1)
    g = cv2.cvtColor(bgr, cv2.COLOR_BGR2GRAY)
    lap = cv2.Laplacian(g, cv2.CV_32F)
    return float(lap[m > 0].var()), m


def hizala(ref, refm, img, imgm):
    sift = cv2.SIFT_create(4000)
    k1, d1 = sift.detectAndCompute(cv2.cvtColor(img, cv2.COLOR_BGR2GRAY), imgm)
    k2, d2 = sift.detectAndCompute(cv2.cvtColor(ref, cv2.COLOR_BGR2GRAY), refm)
    if d1 is None or d2 is None or len(k1) < 20 or len(k2) < 20:
        return None, 0
    mt = cv2.BFMatcher().knnMatch(d1, d2, k=2)
    good = [m for m, n in (x for x in mt if len(x) == 2) if m.distance < 0.75 * n.distance]
    if len(good) < 20:
        return None, len(good)
    a = np.float32([k1[m.queryIdx].pt for m in good]); b = np.float32([k2[m.trainIdx].pt for m in good])
    H, inl = cv2.findHomography(a, b, cv2.RANSAC, 3.0)
    return H, int(inl.sum()) if inl is not None else 0


def ortalama_uzaklik(a, b):
    a = yogunlastir(a); b = yogunlastir(b)
    return 0.5 * (cKDTree(b).query(a)[0].mean() + cKDTree(a).query(b)[0].mean())


def main():
    model, task, klasor, onek = sys.argv[1:5]
    n = int(sys.argv[sys.argv.index('--n') + 1]) if '--n' in sys.argv else 15
    net, esik = boru.ag_yukle(model)
    el = boru.ElBulucu(task)
    adaylar = []
    for f in sorted(os.listdir(klasor)):
        bgr = cv2.imread(os.path.join(klasor, f))
        r = el(bgr)
        if r is None:
            continue
        ip, wp = r
        h, w = bgr.shape[:2]
        if egim(wp) > 25 or ip[:, 0].min() < 5 or ip[:, 1].min() < 5 or ip[:, 0].max() > w - 5 or ip[:, 1].max() > h - 5:
            continue
        k, m = keskinlik(bgr, ip)
        adaylar.append((k, f, ip, wp))
    adaylar.sort(key=lambda t: -t[0])
    sec = adaylar[:n]
    print('uygun kare', len(adaylar), 'seçilen', len(sec))
    ref_k, ref_f, ref_ip, ref_wp = sec[0]
    ref = cv2.imread(os.path.join(klasor, ref_f)); _, refm = keskinlik(ref, ref_ip)
    sonuclar = []
    for k, f, ip, wp in sec:
        bgr = cv2.imread(os.path.join(klasor, f))
        s = boru.calistir(bgr, net, esik, None, isaret=(ip, wp))
        _, m = keskinlik(bgr, ip)
        H, inl = (np.eye(3), 999) if f == ref_f else hizala(ref, refm, bgr, m)
        if H is None or inl < 30:
            print(f, 'hizalanamadı', inl); continue
        cz = {}
        for ad, c in s['cizgiler'].items():
            p = cv2.perspectiveTransform(c['yol'][None].astype(np.float64), H)[0]
            cz[ad] = p
        sonuclar.append(dict(f=f, px_mm=s['px_mm'], cz=cz, inl=inl))
    px_mm = float(np.median([r['px_mm'] for r in sonuclar]))
    rap = {}
    for ad in boru.ADLAR.values():
        var = [r for r in sonuclar if ad in r['cz']]
        d = [ortalama_uzaklik(a['cz'][ad], b['cz'][ad]) / px_mm for a, b in itertools.combinations(var, 2)]
        uz = [len(yogunlastir(r['cz'][ad])) / px_mm for r in var]
        rap[ad] = dict(bulunma=f'{len(var)}/{len(sonuclar)}',
                       ikili_sapma_medyan_mm=round(float(np.median(d)), 2) if d else None,
                       ikili_sapma_p90_mm=round(float(np.percentile(d, 90)), 2) if d else None,
                       uzunluk_mm_medyan=round(float(np.median(uz)), 1) if uz else None,
                       uzunluk_mm_ceyrekler_arasi=round(float(np.subtract(*np.percentile(uz, [75, 25]))), 1) if uz else None)
    print(json.dumps(rap, ensure_ascii=False, indent=1))
    im = ref.copy()
    for r in sonuclar:
        for ad, p in r['cz'].items():
            cv2.polylines(im, [p.astype(np.int32)], False, RENK[ad], 1, cv2.LINE_AA)
    cv2.imwrite(onek + '_ust_uste.jpg', im)
    json.dump(dict(px_mm=px_mm, kare=len(sonuclar), rapor=rap), open(onek + '_tutarlilik.json', 'w'), ensure_ascii=False, indent=1)


if __name__ == '__main__':
    main()
