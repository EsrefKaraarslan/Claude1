"""Write MediaPipe hand landmarks of photos in the text format RealPhotoFixtureTest reads.

    python3 landmark_fixture.py hand_landmarker.task out.txt right_palm_cut photo1.jpg left_palm photo2.jpg

Name each photo by hand and side (right/left, palm/back) and add "cut" when its fingertips are
cut off. The output describes a real hand: keep it out of git.
"""
import sys

import mediapipe as mp
import numpy as np
from mediapipe.tasks import python as mpt
from mediapipe.tasks.python import vision
from PIL import Image, ImageOps

model, out = sys.argv[1], sys.argv[2]
opts = vision.HandLandmarkerOptions(base_options=mpt.BaseOptions(model_asset_path=model), num_hands=1,
                                    min_hand_detection_confidence=0.3, min_hand_presence_confidence=0.3)
det = vision.HandLandmarker.create_from_options(opts)
lines = []
for name, path in zip(sys.argv[3::2], sys.argv[4::2]):
    im = ImageOps.exif_transpose(Image.open(path)).convert('RGB')
    s = 1280 / max(im.size)
    im = im.resize((round(im.width * s), round(im.height * s)))
    r = det.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=np.asarray(im)))
    if not r.hand_landmarks:
        print(name, 'no hand found')
        continue
    h = r.handedness[0][0]
    lines.append(f'{name} {im.width} {im.height} {h.category_name} {h.score:.4f}')
    lines += [f'{l.x:.6f} {l.y:.6f} {l.z:.6f}' for l in r.hand_landmarks[0]]
    lines += [f'{l.x:.6f} {l.y:.6f} {l.z:.6f}' for l in r.hand_world_landmarks[0]]
    print(name, h.category_name, round(h.score, 3))
open(out, 'w').write('\n'.join(lines) + '\n')
