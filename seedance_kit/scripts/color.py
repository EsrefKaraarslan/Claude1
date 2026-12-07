#!/usr/bin/env python3
"""Çekim başına renk ölçümü (R/B, G/B, parlaklık) + renk düzeltme önerisi.

Kullanım: python3 color.py <video.mp4> [--cuts 2.1,4.8,...] [--target 1.03]
          python3 color.py <kare.png>                 (tek görsel: başlangıç karesi kontrolü)

Yorumlama (testlerden):
  - Nötr beyaz ışıklı geniş çekim: tüm kare R/B ~1.00-1.08. >1.08 sarı, >1.25 belirgin sarı/turuncu.
  - Ten ağırlıklı yakın plan doğal olarak daha sıcaktır: R/B ~1.20-1.30 normal.
  - Ahşap masa üstü insert: ~1.39 normal (içerik sıcak).
  - R/B < 0.95 veya G/B < 0.9 olan ten yakın planı = mavi/mor kayma (ör. "cool phone light" yazınca 0.88/0.81).
  En sağlam kural: AYNI ışıktaki komşu çekimlerle karşılaştır; içerik farkını renk kayması sanma.
Öneri formülü kanal çarpanı verir: colorchannelmixer=rr=..:gg=..:bb=..  (gözle kontrol et, gerekirse yumuşat)
"""
import argparse, subprocess, re, sys
import cv2, numpy as np

ap = argparse.ArgumentParser()
ap.add_argument("path"); ap.add_argument("--cuts", default=None); ap.add_argument("--target", type=float, default=None)
a = ap.parse_args()

def stats(f):
    b, g, r = [f[..., k].astype(np.float64).mean() for k in range(3)]
    return r / b, g / b, (r + g + b) / 3

def suggest(rb, gb, target_rb, target_gb=1.0):
    # kırmızı ve maviyi zıt yönde bölüştür, yeşili G/B hedefine çek
    k = (target_rb / rb) ** 0.5
    rr, bb = k, 1 / k
    gg = (target_gb / gb) * bb
    return f"colorchannelmixer=rr={rr:.2f}:gg={gg:.2f}:bb={bb:.2f}"

if a.path.lower().endswith((".png", ".jpg", ".jpeg", ".webp")):
    rb, gb, l = stats(cv2.imread(a.path))
    print(f"R/B {rb:.3f}  G/B {gb:.3f}  parlaklık {l:.1f}")
    if rb > 1.08: print("sıcak -> öneri:", suggest(rb, gb, a.target or 1.03, min(gb, 1.02)))
    sys.exit()

cap = cv2.VideoCapture(a.video if hasattr(a, "video") else a.path); fps = cap.get(cv2.CAP_PROP_FPS) or 24
if a.cuts:
    cuts = [float(x) for x in a.cuts.split(",")]
else:
    out = subprocess.run(["ffmpeg", "-hide_banner", "-i", a.path, "-vf", "select='gt(scene,0.25)',showinfo",
                          "-f", "null", "-"], capture_output=True, text=True).stderr
    cuts = [float(x) for x in re.findall(r"pts_time:([0-9.]+)", out)]
vals = {}; n = 0
while True:
    ok, f = cap.read()
    if not ok: break
    t = n / fps; n += 1
    i = sum(1 for c in cuts if c <= t)
    vals.setdefault(i, []).append(stats(f))
bounds = [0.0] + cuts + [n / fps]
for i in sorted(vals):
    rb, gb, l = np.mean(vals[i], axis=0)
    note = ""
    if rb < 0.95 or gb < 0.9: note = "  <-- mavi/mor kayma şüphesi; öneri: " + suggest(rb, gb, a.target or 1.10, 0.98)
    elif rb > 1.25: note = "  <-- çok sıcak (içerik mi ışık mı? gözle bak)"
    print(f"çekim {i+1} ({bounds[i]:5.2f}-{bounds[i+1]:5.2f}): R/B {rb:.3f}  G/B {gb:.3f}  parlaklık {l:5.1f}{note}")
