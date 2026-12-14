"""Temel birim testleri: kanonik çerçeve, ölçütler, iskelet grafı, eğri ölçütleri.
python3 -m pytest -q testler"""
import os, sys
import numpy as np, cv2
sys.path.insert(0, os.path.join(os.path.dirname(__file__), '..'))
from kanonik import cerceve, noktalar, chirality, KENAR_L
from olcut import karsilastir, ozet, iskelet
from iskelet_graf import parcalar
from egri_olcut import karsilastir_egri


def sag_avuc(olcek=10.0, aci=0.0, ayna=False):
    """Kabaca sağ avuç (avuç içi kameraya, parmaklar yukarı): başparmak görüntünün sağında."""
    p = np.zeros((21, 2))
    p[0] = (0, 0); p[1] = (3, -1.5); p[2] = (5, -4); p[3] = (6.5, -6); p[4] = (7.5, -8)
    for k, x in zip((5, 9, 13, 17), (3, 0.5, -1.8, -4)):
        for j in range(4):
            p[k + j] = (x * (1 - 0.03 * j), -9.5 - 2.5 * j)
    if ayna:
        p[:, 0] *= -1
    c, s = np.cos(np.radians(aci)), np.sin(np.radians(aci))
    p = p @ np.array([[c, -s], [s, c]]).T
    return p * olcek + np.array([500, 700])


def test_chirality_sag_avuc_negatif():
    assert chirality(sag_avuc()) < 0
    assert chirality(sag_avuc(ayna=True)) > 0


def test_kanonik_cerceve_dondurme_ve_aynalama():
    for aci in (0, 35, -60, 170):
        for ayna in (False, True):
            p = sag_avuc(aci=aci, ayna=ayna)
            M, aynala, L = cerceve(p, 384)
            assert aynala == ayna
            q = noktalar(M, p)
            # bilek altta ortada, orta parmak kökü üstte, başparmak sağda
            assert abs(q[0, 0] - 192) < 1e-6 and abs(q[9, 0] - 192) < 1e-6
            assert q[0, 1] > q[9, 1]
            assert q[4, 0] > 192
            assert abs((q[0, 1] - q[9, 1]) - 384 / KENAR_L) < 1e-6


def test_olcut_kayik_cizgi():
    K, pxmm = 200, 2.0
    g = np.zeros((K, K), bool); g[100, 20:180] = True
    t = np.zeros((K, K), bool); t[103, 20:180] = True          # 1,5 mm kayık
    s = karsilastir(t, g, pxmm)
    o = ozet([s])
    assert o['F1@1.0'] < 0.05 and o['F1@2.0'] > 0.99
    assert abs(o['sapma_mm'] - 1.5) < 1e-6


def test_olcut_bos_tahmin():
    g = np.zeros((50, 50), bool); g[25, 5:45] = True
    o = ozet([karsilastir(np.zeros_like(g), g, 1.0)])
    assert o['R@2.0'] == 0 and o['F1@2.0'] == 0


def test_iskelet_graf_carpi_iki_cizgi():
    m = np.zeros((200, 200), np.uint8)
    cv2.line(m, (20, 20), (180, 180), 1, 3)
    cv2.line(m, (20, 180), (180, 20), 1, 3)
    ps = parcalar(m > 0, min_px=10)
    assert len(ps) == 2                                      # kavşakta düz devam edenler birleşir
    for p in ps:
        assert len(p) > 140                                  # 161 piksellik köşegen, kavşakta birkaç piksel eksik


def test_egri_olcut_ayni_egri():
    x = np.linspace(0, 300, 100)
    a = np.stack([x, 100 + 20 * np.sin(x / 50)], 1)
    r = karsilastir_egri(a, a, 10.0)
    assert r['sapma_medyan_mm'] == 0 and r['kapsama'] == 1.0 and r['uc1_mm'] == 0 and r['uc2_mm'] == 0
    r = karsilastir_egri(a[10:], a, 10.0)                       # baştan 30 px (3 mm) eksik
    assert 2.5 < max(r['uc1_mm'], r['uc2_mm']) < 3.5


def test_zincir_kademeli_kopuk_cizgiyi_birlestirir():
    import boru
    a = np.array([[10 + i, 30] for i in range(40)])          # dikey parça, satır 10..49
    b = np.array([[47 + i, 36] for i in range(30)])          # 3 px örtüşen, 6 px yana kaymış devam
    c = np.array([[20, 60 + i] for i in range(20)])          # ilgisiz yatay parça
    z, (u1, u2) = boru._zincirle(a, [b, c], 2.0)
    assert len(z) == 2
    assert sorted([u1[0], u2[0]]) == [10, 76]


def test_uzat_kirisik_sonunda_durur():
    import boru
    n = 120
    yy, xx = np.mgrid[0:n, 0:n]
    rid = np.where((xx >= 20) & (xx <= 100), np.exp(-((yy - 50) ** 2) / 4.0), 0.02).astype(np.float32)
    yol = np.array([[50, 40 + i] for i in range(31)])
    yeni, a, b = boru.uzat(yol, rid, np.ones((n, n), bool), 2.0)
    assert abs(yeni[:, 1].min() - 20) <= 3 and abs(yeni[:, 1].max() - 100) <= 3
    assert np.all(np.abs(yeni[:, 0] - 50) <= 1)


def test_akil_kenara_uzar():
    import boru
    n = 200
    lm = np.full((21, 2), 100.0)
    lm[0] = (100, 190); lm[2] = (180, 160); lm[5] = (150, 40); lm[9] = (110, 35); lm[13] = (75, 40); lm[17] = (45, 50)
    yy, xx = np.mgrid[0:n, 0:n]
    rid = np.exp(-((yy - 100) ** 2) / 4.0).astype(np.float32)
    yol = np.array([[100, 40 + i] for i in range(80)])
    yeni, k = boru.kenara_uzat(yol, rid, np.ones((n, n), bool), lm, 2.0)
    assert k > 0
    t, dis = boru.radyal_mesafe(lm, n)
    son = yeni[-1] if yeni[-1, 1] > yeni[0, 1] else yeni[0]
    assert dis[son[0], son[1]] > -4.0


def test_ten_maskesi_gri_kumasi_ayirir():
    from bolge import ten_maskesi
    n = 120
    yy, xx = np.mgrid[0:n, 0:n]
    disk = np.hypot(xx - 60, yy - 60) < 40
    kumas = np.where(((xx // 6 + yy // 6) % 2) == 0, 138, 242).astype(np.uint8)
    img = np.stack([kumas] * 3, -1)
    img[disk] = (150, 170, 215)                                  # BGR ten rengi
    lm = np.full((21, 2), 60.0)
    lm[0] = (60, 95); lm[1] = (85, 85); lm[5] = (85, 30); lm[9] = (62, 25); lm[13] = (45, 28); lm[17] = (30, 35)
    m = ten_maskesi(img, lm, 1.0)
    assert (m != disk).mean() < 0.01
