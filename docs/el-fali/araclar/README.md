# El görüntüsü analiz araçları

| Araç | Ne yapar |
|---|---|
| `kurulum.sh` | OpenCV, scikit-image, MediaPipe ve el modeli (`models/hand_landmarker.task`) kurar |
| `palmfuse.py` | Videodan seçilen anın en net 12–15 karesini hizalar (ECC homografi), 2× ızgarada ortalar; gürültüyü ve sıkıştırma bozulmasını azaltır. Çıktılar: `_fused` (birleşik), `_clahe` (kontrast), `_creases` (Sato filtresiyle avuç kıvrımı haritası; parmak izi dokusu bastırılır) |
| `handmeasure.py` | MediaPipe ile 21 el noktasını bulur; hangi el olduğunu (sağ/sol), işaret/yüzük oranını, orta parmak/avuç oranını, serçe parmağın yüzük parmağının üst boğumuna erişimini birçok karenin medyanıyla ölçer |

Kullanım:

```bash
./kurulum.sh
python3 palmfuse.py VIDEO.mp4 <saniye> <pencere_sn> cikti/onek 15 2.0
ffmpeg -i VIDEO.mp4 -vf fps=4 kareler/h_%03d.jpg
python3 handmeasure.py models/hand_landmarker.task cikti/iskelet.jpg kareler/h_*.jpg
```

Notlar:
- Süper çözünürlük yapay zekâları (ör. Real-ESRGAN) **kullanılmaz**: olmayan çizgi
  "uydurabilirler". Kare birleştirme yalnızca gerçekten çekilmiş bilgiyi kullanır.
- MediaPipe'ın el (sağ/sol) etiketi ayna (ön kamera) görüntüsünde ters döner.
- Ölçüler parmak kökü eklemlerinden (MCP) alınır; klasik "avuç kıvrımından uç"
  ölçüsüyle birebir aynı değildir, karşılaştırma amaçlıdır.
