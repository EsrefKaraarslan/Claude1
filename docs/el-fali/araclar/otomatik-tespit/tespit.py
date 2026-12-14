#!/usr/bin/env python3
"""Eğitilmiş U-Net ile bir avuç fotoğrafında ana çizgi olasılık haritası çıkarır.

python3 tespit.py MODEL.pt EL_MODELI.task FOTO.jpg CIKTI_ONEKI [--K 384]
Çıktılar: ONEK_olasilik.png (fotoğraf boyutunda, 0-255), ONEK_iskelet.png, ONEK_kaplama.jpg
"""
import sys, os
import numpy as np, cv2, torch
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ag import UNet, girdi_hazirla
from kanonik import cerceve, uygula, noktalar, ters
from bolge import avuc_maskesi
from olcut import iskelet


def isaret_bul(model_task, bgr):
    import mediapipe as mp
    from mediapipe.tasks import python as mpt
    from mediapipe.tasks.python import vision
    opts = vision.HandLandmarkerOptions(base_options=mpt.BaseOptions(model_asset_path=model_task), num_hands=1,
                                        min_hand_detection_confidence=0.2, min_hand_presence_confidence=0.2)
    det = vision.HandLandmarker.create_from_options(opts)
    h, w = bgr.shape[:2]
    k = min(1.0, 1280 / max(h, w))
    sm = cv2.resize(bgr, (round(w * k), round(h * k)), interpolation=cv2.INTER_AREA)
    r = det.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=cv2.cvtColor(sm, cv2.COLOR_BGR2RGB)))
    if not r.hand_landmarks:
        return None
    return np.array([[l.x * w, l.y * h] for l in r.hand_landmarks[0]])


def ag_yukle(yol):
    ck = torch.load(yol, map_location='cpu', weights_only=False)
    net = UNet(k=tuple(ck.get('k', (16, 32, 64, 128, 192))), cikis=ck.get('cikis', 1))
    net.load_state_dict(ck['durum']); net.eval()
    return net, ck.get('esik', 0.5)


def olasilik_kanonik(net, img_k, lm_k, px_mm, tta=True):
    roi = avuc_maskesi(img_k, lm_k, px_mm, pay_mm=12.0)
    x = torch.from_numpy(girdi_hazirla(img_k, roi))[None]
    with torch.no_grad():
        p = torch.sigmoid(net(x))[0, 0].numpy()
        if tta:  # küçük döndürmelerle ortalama: tek bir açıya bağımlılığı azaltır
            K = img_k.shape[0]; acc = [p]
            for a in (-8, 8):
                M = cv2.getRotationMatrix2D((K / 2, K / 2), a, 1.0)
                im2 = cv2.warpAffine(img_k, M, (K, K), borderMode=cv2.BORDER_REFLECT)
                r2 = cv2.warpAffine(roi.astype(np.uint8), M, (K, K), flags=cv2.INTER_NEAREST) > 0
                q = torch.sigmoid(net(torch.from_numpy(girdi_hazirla(im2, r2))[None]))[0, 0].numpy()
                acc.append(cv2.warpAffine(q, cv2.invertAffineTransform(M), (K, K)))
            p = np.mean(acc, 0)
    return p, roi


def main():
    mp_, task, foto, onek = sys.argv[1:5]
    K = int(sys.argv[sys.argv.index('--K') + 1]) if '--K' in sys.argv else 384
    net, esik = ag_yukle(mp_)
    bgr = cv2.imread(foto)
    lm = isaret_bul(task, bgr)
    if lm is None:
        print('el bulunamadı'); return
    M, aynala, L = cerceve(lm, K)
    img_k = uygula(bgr, M, K)
    lm_k = noktalar(M, lm)
    px_mm_k = K / (1.55 * L) * (L / 95.0)  # yaklaşık: avuç boyu ~95 mm varsayımı yalnızca ROI payı için
    p, roi = olasilik_kanonik(net, img_k, lm_k, px_mm_k * 0 + K / (1.55 * 95.0))
    p[~roi] *= 0.5
    h, w = bgr.shape[:2]
    P = cv2.warpAffine(p.astype(np.float32), ters(M), (w, h), flags=cv2.INTER_LINEAR)
    cv2.imwrite(onek + '_olasilik.png', np.clip(P * 255, 0, 255).astype(np.uint8))
    sk = iskelet(P > esik)
    cv2.imwrite(onek + '_iskelet.png', sk.astype(np.uint8) * 255)
    ov = bgr.copy()
    ov[cv2.dilate(sk.astype(np.uint8), np.ones((5, 5), np.uint8)) > 0] = (0, 0, 255)
    cv2.imwrite(onek + '_kaplama.jpg', ov)
    print('eşik', esik, 'aynala', aynala)


if __name__ == '__main__':
    main()
