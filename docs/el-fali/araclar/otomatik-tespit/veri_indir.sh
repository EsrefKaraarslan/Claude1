#!/usr/bin/env bash
# Açık veri setlerini indirir (depoya KONMAZ). Kullanım: ./veri_indir.sh HEDEF_KLASOR
# PLSU (Palm Line Segmentation Unit): 11k Hands'ten 1.039 avuç fotoğrafı + elle çizilmiş ana çizgi maskeleri.
#   Kaynak: https://link.sun-asterisk.vn/palmlinedataset  (makale: arXiv 2102.12127)
# 11k Hands: 190 kişiden 11.076 el fotoğrafı; avuç/sırt ve sol/sağ etiketli. "Makul akademik kullanım" serbest.
#   Kaynak: https://sites.google.com/view/11khands  (M. Afifi, Multimedia Tools and Applications, 2019)
set -euo pipefail
H=${1:?hedef klasör}
mkdir -p "$H/plsu" "$H/11k"
gd() { curl -sL -o "$2" "https://drive.usercontent.google.com/download?id=$1&export=download&confirm=t"; }
[ -f "$H/plsu/plsu.zip" ] || gd 1B4uj-b4RuUNkC_oeCsRkuih4rjuQ6tHH "$H/plsu/plsu.zip"
[ -d "$H/plsu/PLSU" ] || unzip -q "$H/plsu/plsu.zip" -d "$H/plsu"
[ -f "$H/11k/HandInfo.csv" ] || gd 1RC86-rVOR8c93XAfM9b9R45L7C2B0FdA "$H/11k/HandInfo.csv"
[ -f "$H/11k/Hands.zip" ] || gd 1KcMYcNJgtK1zZvfl_9sTqnyBUTri2aP2 "$H/11k/Hands.zip"
[ -d "$H/11k/Hands" ] || unzip -q "$H/11k/Hands.zip" -d "$H/11k"
ls "$H/plsu/PLSU/img" | wc -l; ls "$H/11k/Hands" | wc -l
