#!/usr/bin/env python3
"""Replik kontrolü: kelime zamanlı transkripsiyon (faster-whisper small, CPU int8).

Kullanım: python3 transcribe.py <video_veya_ses> [--lang en] [--novad]

ÖNEMLİ (testlerde görüldü):
- VAD kapalıyken Whisper sessiz/oda sesli bölümde uydurma metin üretir
  ("Thank you for watching!", kapı vuruşundan "I"). Varsayılan VAD açık.
- Çok konuşmacılı ve gürültülü klipte kelime zamanları kayabilir (VAD kapalıyken "hey" 1,4-6,8 sn çıktı).
  Zamanlamayı VAD açık sonuçla, kesme noktalarıyla ve ağız hareketiyle doğrula.
- Kurulum yoksa: pip install faster-whisper   (ilk çalıştırmada model indirilir)
"""
import subprocess, sys, argparse
import numpy as np
from faster_whisper import WhisperModel

ap = argparse.ArgumentParser()
ap.add_argument("path"); ap.add_argument("--lang", default="en"); ap.add_argument("--novad", action="store_true")
a = ap.parse_args()
# ffmpeg ile 16 kHz mono float32'ye çöz (bazı PyAV sürümleri doğrudan dosya açarken hata veriyor)
raw = subprocess.run(["ffmpeg", "-v", "error", "-i", a.path, "-ac", "1", "-ar", "16000", "-f", "f32le", "-"],
                     capture_output=True, check=True).stdout
audio = np.frombuffer(raw, np.float32)
m = WhisperModel("small", device="cpu", compute_type="int8")
segs, _ = m.transcribe(audio, language=a.lang, word_timestamps=True, vad_filter=not a.novad)
n = 0
for s in segs:
    n += 1
    print(f"[{s.start:6.2f}-{s.end:6.2f}] {s.text.strip()}")
    for w in s.words:
        print(f"     {w.start:6.2f}-{w.end:6.2f} {w.word.strip()}")
if n == 0:
    print("(konuşma bulunamadı)")
