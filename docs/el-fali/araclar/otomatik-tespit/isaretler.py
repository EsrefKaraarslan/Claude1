#!/usr/bin/env python3
"""MediaPipe el iskeletini bir klasördeki tüm fotoğraflar için çıkarır.

python3 isaretler.py MODEL.task GORUNTU_KLASORU CIKTI.json [--dondur180] [--uzun-kenar N]
Her görüntü için: piksel koordinatlı 21 nokta, dünya koordinatı (metre),
el etiketi ve tahmini px/mm ölçeği.
"""
import sys, os, json
import numpy as np
import mediapipe as mp
from mediapipe.tasks import python as mpt
from mediapipe.tasks.python import vision
from PIL import Image, ImageOps


def olcek_px_mm(img_pts, world_pts):
    """Avuç kemiklerinin görüntüdeki uzunluğunu dünya (mm) uzunluğuna böler.
    Bilek-orta parmak kökü ve işaret-serçe kökü çiftleri, öne eğiklikten az etkilenir."""
    pairs = [(0, 9), (5, 17), (0, 5), (0, 17)]
    r = []
    for a, b in pairs:
        dp = np.linalg.norm(img_pts[a, :2] - img_pts[b, :2])
        dw = np.linalg.norm(world_pts[a] - world_pts[b]) * 1000.0
        if dw > 1e-3:
            r.append(dp / dw)
    return float(np.median(r))


def main():
    model, folder, out = sys.argv[1:4]
    rot = '--dondur180' in sys.argv
    uzun = int(sys.argv[sys.argv.index('--uzun-kenar') + 1]) if '--uzun-kenar' in sys.argv else 0
    opts = vision.HandLandmarkerOptions(
        base_options=mpt.BaseOptions(model_asset_path=model), num_hands=1,
        running_mode=vision.RunningMode.IMAGE,
        min_hand_detection_confidence=0.2, min_hand_presence_confidence=0.2)
    det = vision.HandLandmarker.create_from_options(opts)
    res = {}
    names = sorted(f for f in os.listdir(folder) if f.lower().endswith(('.jpg', '.jpeg', '.png')))
    for i, n in enumerate(names):
        im = ImageOps.exif_transpose(Image.open(os.path.join(folder, n))).convert('RGB')
        if rot:
            im = im.rotate(180)
        if uzun and max(im.size) > uzun:
            k = uzun / max(im.size)
            im = im.resize((round(im.width * k), round(im.height * k)), Image.BILINEAR)
        arr = np.asarray(im)
        r = det.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=arr))
        if not r.hand_landmarks:
            res[n] = None
            continue
        ip = np.array([[l.x * im.width, l.y * im.height, l.z * im.width] for l in r.hand_landmarks[0]])
        wp = np.array([[l.x, l.y, l.z] for l in r.hand_world_landmarks[0]])
        res[n] = dict(w=im.width, h=im.height, img=ip.round(2).tolist(), world=wp.round(5).tolist(),
                      label=r.handedness[0][0].category_name, score=round(r.handedness[0][0].score, 3),
                      px_mm=round(olcek_px_mm(ip, wp), 3))
        if i % 100 == 0:
            print(i, n, res[n]['label'], res[n]['px_mm'], flush=True)
    json.dump(res, open(out, 'w'))
    print('bitti', len(names), 'el yok:', sum(v is None for v in res.values()))


if __name__ == '__main__':
    main()
