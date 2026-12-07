#!/usr/bin/env python3
"""Çekim başına hareket ölçümü ve DONMA tespiti (Seedance'ın en sık oyunculuk hatası).

Kullanım: python3 motion.py <video.mp4> [--cuts 2.6,6.0,...] [--th 0.3]
  --cuts verilmezse ffmpeg sahne tespiti (eşik 0.25) kullanılır.

Ölçü: ardışık karelerin 180x320 gri sürümlerinin ortalama mutlak farkı (0-255 ölçeğinde).
Testlerden referans değerler (720x1280, 24 fps):
  - Normal oyunculuk / el kamerası çekimleri: ortalama 0.8-4.5
  - Sabit kamera, sakin okuma çekimi: 0.35-0.5  (donma DEĞİL, gözle bak)
  - Gerçek donma (ağzı açık, kıpırtısız "şok yüzü"): 0.22-0.27, ~2 sn sürdü
  - Küçük nesne olayı (kapı kolu iner) tüm karede ~0.44 görünür -> bölgeyi sheet.sh ile kırparak kontrol et
Kural: 0,5 sn'lik pencere ortalaması < --th (varsayılan 0.3) ve bu durum >= 1 sn sürüyorsa "DONMA ŞÜPHESİ".
Bu bir uyarıdır; karar her zaman karelere bakarak verilir.
"""
import argparse, subprocess, re
import cv2, numpy as np

ap = argparse.ArgumentParser()
ap.add_argument("video"); ap.add_argument("--cuts", default=None); ap.add_argument("--th", type=float, default=0.3)
a = ap.parse_args()

cap = cv2.VideoCapture(a.video); fps = cap.get(cv2.CAP_PROP_FPS) or 24
prev = None; d = []
while True:
    ok, f = cap.read()
    if not ok: break
    g = cv2.cvtColor(cv2.resize(f, (180, 320)), cv2.COLOR_BGR2GRAY).astype(np.float32)
    if prev is not None: d.append(float(np.abs(g - prev).mean()))
    prev = g
d = np.array(d); dur = (len(d) + 1) / fps

if a.cuts:
    cuts = [float(x) for x in a.cuts.split(",")]
else:
    out = subprocess.run(["ffmpeg", "-hide_banner", "-i", a.video, "-vf", "select='gt(scene,0.25)',showinfo",
                          "-f", "null", "-"], capture_output=True, text=True).stderr
    cuts = [float(x) for x in re.findall(r"pts_time:([0-9.]+)", out)]
bounds = [0.0] + cuts + [dur]
win = max(2, int(round(fps / 2)))
print(f"süre {dur:.2f} sn, kesmeler: {cuts}")
for i in range(len(bounds) - 1):
    s0, s1 = bounds[i], bounds[i + 1]
    a0, a1 = int(s0 * fps) + 2, int(s1 * fps) - 1      # kesme karelerinin sıçramasını dışarıda bırak
    seg = d[a0:a1]
    if len(seg) < win:
        print(f"çekim {i+1} ({s0:.2f}-{s1:.2f}): çok kısa"); continue
    w = np.convolve(seg, np.ones(win) / win, "valid")
    low = w < a.th
    # en uzun düşük-hareket serisi
    best = cur = 0; best_end = 0
    for k, v in enumerate(low):
        cur = cur + 1 if v else 0
        if cur > best: best, best_end = cur, k
    longest = (best + win - 1) / fps if best else 0.0
    flag = ""
    if longest >= 1.0:
        st = s0 + (a0 - int(s0 * fps) + best_end - best + 1) / fps
        flag = f"  <-- DONMA ŞÜPHESİ: ~{longest:.1f} sn, yaklaşık {st:.2f} sn'den itibaren"
    print(f"çekim {i+1} ({s0:5.2f}-{s1:5.2f}): ort {seg.mean():.2f}  en düşük 0,5sn {w.min():.2f} "
          f"@ {s0 + (w.argmin() + 2) / fps:.2f}s{flag}")
