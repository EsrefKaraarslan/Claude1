#!/bin/bash
# Bir klibin ilk kontrolü: teknik bilgi, kesme noktaları, 0,5 sn arayla kontak tablosu.
# Kullanım: analyze.sh <video.mp4> <cikti_klasoru>
# Çıktı: <klasor>/all.jpg (tüm klip, 10 sütun, 2 fps), <klasor>/cuts.txt (kesme saniyeleri)
# Not: Kesme tespiti eşiği 0.25; el kamerası/flaşta yanlış kesme, benzer iki çekimde eksik kesme
#      çıkabilir. Kontak tablosuyla karşılaştırarak doğrula.
set -euo pipefail
V="$1"; O="${2:?ikinci argüman: çıktı klasörü}"; mkdir -p "$O"
ffprobe -v error -show_entries stream=codec_type,width,height,r_frame_rate,duration,sample_rate -of compact "$V"
ffmpeg -hide_banner -i "$V" -vf "select='gt(scene,0.25)',showinfo" -f null - 2>&1 \
  | grep -o 'pts_time:[0-9.]*' | sed 's/pts_time://' | tee "$O/cuts.txt" | sed 's/^/kesme @ /'
D=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$V")
ROWS=$(python3 -c "import math;print(math.ceil($D*2/10))")
ffmpeg -v error -y -i "$V" -vf "fps=2,scale=150:-1,tile=10x${ROWS}:padding=2" -frames:v 1 "$O/all.jpg"
echo "Kontak tablosu: $O/all.jpg (soldan sağa, her kare 0,5 sn; satır = 5 sn)"
