#!/usr/bin/env bash
# El görüntüsü analiz araçlarının kurulumu (Linux / Ubuntu bulut oturumu)
set -e
pip install -q opencv-python-headless scikit-image mediapipe
apt-get install -y -q libegl1 libgles2 || (apt-get update -q && apt-get install -y -q libegl1 libgles2)
mkdir -p "$(dirname "$0")/models"
[ -f "$(dirname "$0")/models/hand_landmarker.task" ] || curl -sSL -o "$(dirname "$0")/models/hand_landmarker.task" \
  https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/latest/hand_landmarker.task
echo "kurulum tamam"
