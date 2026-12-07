#!/bin/bash
# Argo (argolink.io) ile başlangıç karesi üretir: gpt-image-2.6-sunburst, 1152x2048 (9:16).
# Kullanım:
#   export ARGO_KEY=...          # anahtarı kullanıcıdan iste; ASLA dosyaya, prompta, commit'e yazma
#   argo_image.sh <prompt.txt> <cikti_klasoru> [model] [boyut]
# Çıktı: <klasor>/start_raw.png (tam çözünürlük), <klasor>/start_720.png (720x1280, video için),
#        ekrana ortalama R/B ve G/B oranı (renk kontrolü için; bkz. SKILL.md §4).
set -euo pipefail
PROMPT_FILE="$1"; OUT="$2"; MODEL="${3:-gpt-image-2.6-sunburst}"; SIZE="${4:-1152x2048}"
: "${ARGO_KEY:?ARGO_KEY ortam değişkeni yok. Anahtarı kullanıcıdan iste.}"
mkdir -p "$OUT"
python3 - "$PROMPT_FILE" "$MODEL" "$SIZE" > "$OUT/req.json" <<'E'
import json,sys
p=open(sys.argv[1]).read().strip()
print(json.dumps({"model":sys.argv[2],"size":sys.argv[3],"quality":"high","n":1,"prompt":p}))
E
curl -s --max-time 240 https://argolink.io/v1/images/generations \
  -H "Authorization: Bearer $ARGO_KEY" -H "Content-Type: application/json" \
  -d @"$OUT/req.json" -o "$OUT/resp.json"
python3 - "$OUT" <<'E'
import json,base64,sys
o=sys.argv[1]; d=json.load(open(o+"/resp.json"))
if "data" not in d: sys.exit("HATA: "+str(d)[:400])
open(o+"/start_raw.png","wb").write(base64.b64decode(d["data"][0]["b64_json"]))
E
rm -f "$OUT/resp.json"   # büyük base64 yanıtı tutma
ffmpeg -v error -y -i "$OUT/start_raw.png" -vf scale=720:1280:flags=lanczos "$OUT/start_720.png"
ffmpeg -v error -y -i "$OUT/start_raw.png" -vf scale=360:-1 "$OUT/preview.jpg"
python3 -c "
import cv2,sys;i=cv2.imread('$OUT/start_720.png').astype(float);b,g,r=[i[...,k].mean() for k in range(3)]
print(f'R/B {r/b:.3f}  G/B {g/b:.3f}  (nötr sahne hedefi R/B ~1.00-1.05; >1.08 ise colorchannelmixer ile nötrle)')"
echo "Hazır: $OUT/start_720.png  (önizleme: $OUT/preview.jpg — mutlaka gözle kontrol et)"
