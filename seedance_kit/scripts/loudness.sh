#!/bin/bash
# Final ses seviyesi: -14 LUFS (±1), true peak <= -1 dB. Görüntüye dokunmaz (-c:v copy).
# Kullanım: loudness.sh <girdi.mp4|mkv> <cikti.mp4> [hedef_LUFS=-14]
# Neden tek geçişli loudnorm değil: oda sesi + sert efektler çok dinamik (LRA 12-18); loudnorm -14'e ulaşmadı.
# Zincir: kompresör -> kazanç -> 192 kHz'de limiter (true peak'i yakalar) -> 48 kHz.
# Kazanç otomatik bulunur (en fazla 5 deneme, ±0,5 LU).
set -euo pipefail
IN="$1"; OUT="$2"; T="${3:--14}"
measure(){ ffmpeg -hide_banner -i "$1" -af ebur128=peak=true -f null - 2>&1 | awk '/I:/{i=$2} /Peak:/{p=$2} END{print i, p}'; }
G=10
for try in 1 2 3 4 5; do
  ffmpeg -v error -y -i "$IN" -c:v copy -af "acompressor=threshold=-26dB:ratio=3:attack=5:release=120:makeup=1,volume=${G}dB,aresample=192000,alimiter=limit=0.7:attack=1:release=50:level=false,aresample=48000" -c:a aac -b:a 192k -movflags +faststart "$OUT"
  read I P < <(measure "$OUT")
  echo "deneme $try: kazanç ${G} dB -> ${I} LUFS, tepe ${P} dBFS"
  D=$(python3 -c "print(round($T-($I),1))")
  python3 -c "import sys;sys.exit(0 if abs($D)<=0.5 else 1)" && break
  G=$(python3 -c "print(round($G+$D,1))")
done
