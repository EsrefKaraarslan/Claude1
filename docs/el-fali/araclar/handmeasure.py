#!/usr/bin/env python3
"""Hand landmark measurements with MediaPipe over many frames (medians).

usage: handmeasure.py MODEL.task OUT_OVERLAY.jpg FRAME1.jpg [FRAME2.jpg ...]
"""
import sys, numpy as np, cv2, mediapipe as mp
from mediapipe.tasks import python as mpt
from mediapipe.tasks.python import vision

model, overlay_out, frames = sys.argv[1], sys.argv[2], sys.argv[3:]
opts = vision.HandLandmarkerOptions(base_options=mpt.BaseOptions(model_asset_path=model),
                                    num_hands=1, min_hand_detection_confidence=0.5)
det = vision.HandLandmarker.create_from_options(opts)

def L(w, a, b): return float(np.linalg.norm(w[a] - w[b]))
def chain(w, idx): return sum(L(w, idx[i], idx[i + 1]) for i in range(len(idx) - 1))

rows, labels, best = [], [], None
for f in frames:
    img = cv2.imread(f)
    res = det.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=cv2.cvtColor(img, cv2.COLOR_BGR2RGB)))
    if not res.hand_landmarks:
        continue
    lab = res.handedness[0][0]
    labels.append((lab.category_name, lab.score))
    w = np.array([[p.x, p.y, p.z] for p in res.hand_world_landmarks[0]])
    up = w[9] - w[0]; up /= np.linalg.norm(up)            # wrist -> middle MCP axis
    fing = {n: chain(w, ix) for n, ix in [('thumb', [2, 3, 4]), ('index', [5, 6, 7, 8]),
            ('middle', [9, 10, 11, 12]), ('ring', [13, 14, 15, 16]), ('little', [17, 18, 19, 20])]}
    palm_len, palm_w = L(w, 0, 9), L(w, 5, 17)
    t = w[4] - w[2]; i = w[8] - w[5]
    ang = np.degrees(np.arccos(np.clip(t @ i / np.linalg.norm(t) / np.linalg.norm(i), -1, 1)))
    rows.append(dict(index_ring=fing['index'] / fing['ring'],
                     middle_palm=fing['middle'] / palm_len,
                     palmW_palmL=palm_w / palm_len,
                     little_reach=float((w[20] - w[15]) @ up / L(w, 15, 16)),  # >0: past ring DIP
                     little_ring=fing['little'] / fing['ring'],
                     thumb_index_deg=ang))
    if best is None or lab.score > best[0]:
        best = (lab.score, img, res.hand_landmarks[0])

if not rows:
    sys.exit('no hand detected')
from collections import Counter
print('detections:', len(rows), '/', len(frames))
print('handedness votes:', Counter(l for l, _ in labels), 'mean score %.2f' % np.mean([s for _, s in labels]))
for k in rows[0]:
    v = np.array([r[k] for r in rows])
    print(f'{k:16s} median {np.median(v):7.3f}   IQR {np.percentile(v,25):7.3f}-{np.percentile(v,75):7.3f}')

_, img, lm = best
h, wd = img.shape[:2]
pts = [(int(p.x * wd), int(p.y * h)) for p in lm]
for a, b in [(0,1),(1,2),(2,3),(3,4),(0,5),(5,6),(6,7),(7,8),(5,9),(9,10),(10,11),(11,12),
             (9,13),(13,14),(14,15),(15,16),(13,17),(17,18),(18,19),(19,20),(0,17)]:
    cv2.line(img, pts[a], pts[b], (0, 220, 255), 2)
for p in pts: cv2.circle(img, p, 4, (0, 0, 255), -1)
cv2.imwrite(overlay_out, img)
