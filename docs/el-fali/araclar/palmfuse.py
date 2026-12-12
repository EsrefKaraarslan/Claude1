#!/usr/bin/env python3
"""Multi-frame fusion + crease enhancement for palm videos.

usage: palmfuse.py VIDEO T_CENTER WINDOW_S OUT_PREFIX [K] [SCALE]
  - extracts all frames in [t-w/2, t+w/2] (ffmpeg, autorotate)
  - keeps the K sharpest, aligns them to the sharpest (ECC, homography)
  - averages them on a SCALE x grid (shift-and-add)  -> OUT_fused.jpg
  - CLAHE contrast                                   -> OUT_clahe.jpg
  - Sato ridge filter at crease scale (dark ridges)  -> OUT_creases.jpg
"""
import sys, os, glob, shutil, subprocess, tempfile
import numpy as np, cv2
from skimage.filters import sato

video, tc, win, out = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]), sys.argv[4]
K = int(sys.argv[5]) if len(sys.argv) > 5 else 15
S = float(sys.argv[6]) if len(sys.argv) > 6 else 2.0

tmp = tempfile.mkdtemp()
subprocess.run(['ffmpeg', '-v', 'error', '-ss', str(max(0, tc - win / 2)), '-i', video,
                '-t', str(win), '-q:v', '1', os.path.join(tmp, 'f_%04d.png')], check=True)
files = sorted(glob.glob(os.path.join(tmp, '*.png')))
frames = [cv2.imread(f) for f in files]
shutil.rmtree(tmp)

def sharp(img):
    g = cv2.cvtColor(img, cv2.COLOR_BGR2GRAY)
    return cv2.Laplacian(g, cv2.CV_64F).var()

scores = sorted(((sharp(f), i) for i, f in enumerate(frames)), reverse=True)
sel = [frames[i] for _, i in scores[:K]]
ref = sel[0]
h, w = ref.shape[:2]
ref_g = cv2.GaussianBlur(cv2.cvtColor(ref, cv2.COLOR_BGR2GRAY), (0, 0), 1.5).astype(np.float32)

Sm = np.array([[S, 0, 0], [0, S, 0], [0, 0, 1]], np.float32)
acc = np.zeros((int(h * S), int(w * S), 3), np.float64)
n = 0
crit = (cv2.TERM_CRITERIA_EPS | cv2.TERM_CRITERIA_COUNT, 200, 1e-6)
for k, img in enumerate(sel):
    g = cv2.GaussianBlur(cv2.cvtColor(img, cv2.COLOR_BGR2GRAY), (0, 0), 1.5).astype(np.float32)
    H = np.eye(3, dtype=np.float32)
    if k > 0:
        try:
            # coarse-to-fine: estimate on half size, then refine at full size
            small = lambda a: cv2.resize(a, (w // 2, h // 2), interpolation=cv2.INTER_AREA)
            Hs = np.eye(3, dtype=np.float32)
            cc, Hs = cv2.findTransformECC(small(ref_g), small(g), Hs, cv2.MOTION_HOMOGRAPHY, crit, None, 5)
            D = np.diag([2, 2, 1]).astype(np.float32); Di = np.diag([.5, .5, 1]).astype(np.float32)
            H = D @ Hs @ Di
            cc, H = cv2.findTransformECC(ref_g, g, H, cv2.MOTION_HOMOGRAPHY, crit, None, 5)
        except cv2.error:
            continue
        if cc < 0.90:
            continue
    # H maps ref coords -> img coords; warp img into the S-times reference grid
    M = H @ np.linalg.inv(Sm)
    warped = cv2.warpPerspective(img, M, (acc.shape[1], acc.shape[0]),
                                 flags=cv2.INTER_CUBIC | cv2.WARP_INVERSE_MAP,
                                 borderMode=cv2.BORDER_REFLECT)
    acc += warped
    n += 1

fused = np.clip(acc / n, 0, 255).astype(np.uint8)
cv2.imwrite(out + '_fused.jpg', fused, [cv2.IMWRITE_JPEG_QUALITY, 93])

lab = cv2.cvtColor(fused, cv2.COLOR_BGR2LAB)
lab[:, :, 0] = cv2.createCLAHE(clipLimit=2.5, tileGridSize=(8, 8)).apply(lab[:, :, 0])
clahe = cv2.cvtColor(lab, cv2.COLOR_LAB2BGR)
cv2.imwrite(out + '_clahe.jpg', clahe, [cv2.IMWRITE_JPEG_QUALITY, 93])

# crease map: dark ridges wider than fingerprint ridges
gray = cv2.cvtColor(fused, cv2.COLOR_BGR2GRAY).astype(np.float32) / 255.0
sig = [s * S for s in (1.6, 2.2, 3.0, 4.0)]
r = sato(gray, sigmas=sig, black_ridges=True)
r = r / (np.percentile(r, 99.5) + 1e-9)
cre = (255 - np.clip(r * 255, 0, 255)).astype(np.uint8)
cv2.imwrite(out + '_creases.jpg', cre, [cv2.IMWRITE_JPEG_QUALITY, 93])
print(f'frames in window: {len(frames)}, used: {n}/{len(sel)}, out size: {fused.shape[1]}x{fused.shape[0]}')
