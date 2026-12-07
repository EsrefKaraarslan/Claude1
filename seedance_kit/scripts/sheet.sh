#!/bin/bash
# Riskli bir anı yoğun karelerle tek görselde gösterir (yüz, el, nesne sayımı, birleşme noktası).
# Kullanım: sheet.sh <video> <baslangic_sn> <sure_sn> <fps> <cikti.jpg> [crop=w:h:x:y] [kare_genisligi]
# Örnek:   sheet.sh r.mp4 2.1 2.6 4 yuz.jpg               (2,1-4,7 sn arası saniyede 4 kare)
#          sheet.sh r.mp4 4.8 2.5 4 kol.jpg 360:400:0:500  (sadece bir bölgeyi kırparak — küçük nesneler için)
set -euo pipefail
V="$1"; SS="$2"; T="$3"; FPS="$4"; OUT="$5"; CROP="${6:-}"; W="${7:-180}"
N=$(python3 -c "import math;print(max(1,math.ceil($T*$FPS)))")
F="fps=$FPS"; [ -n "$CROP" ] && F="$F,crop=$CROP"
ffmpeg -v error -y -ss "$SS" -t "$T" -i "$V" -vf "$F,scale=$W:-1,tile=${N}x1:padding=2" -frames:v 1 "$OUT"
echo "$OUT: $N kare, $SS sn'den itibaren, her kare $(python3 -c "print(round(1/$FPS,3))") sn"
