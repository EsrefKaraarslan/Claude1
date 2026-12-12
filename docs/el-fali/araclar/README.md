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

## Çizgi izleme (`cizgi-izleme/`)

Elle çizgi yerleştirmek yerine kırışığın kendisini izler. Çizginin uzunluğu,
yönü ve bittiği yer ölçülür; göz kararı değildir.

| Araç | Ne yapar |
|---|---|
| `ridge.py` | Işık farkını düzler (LAB L − Gauss σ=25), çok ölçekli Sato filtresiyle koyu kırışık haritası çıkarır (`_ridge.npy`, `_ridgevis.jpg`) |
| `segs.py` | Deri maskesi + histerezis eşik + iskelet: numaralı kırışık parçaları (`_segs.jpg`); hangi parçanın hangi çizgi olduğunu seçmek için |
| `tracer.py` | Verilen ara noktalar arasında, kırışık haritasında en düşük maliyetli yolu bulur (`route_through_array`, maliyet 1/(r+0.02)^1.5). Uçları kırışık zayıflayana kadar uzatır, zayıf uçları kırpar |
| `probe.py` | İzlenen çizginin iki ucundan, kırışık belirli bir eşiğin altına düşene kadar devam eder: çizgi gerçekte nerede bitiyor? |
| `ovzoom.py` | 50 px ızgaralı, koordinat etiketli yakın çekim + izlenen yol: ara noktaları ve sonucu doğrulamak için |
| `finalmap.py` | Son harita: net kısımlar kalın düz, silik kısımlar kesikli, düşük güvenli çizgiler ince kesikli; Türkçe açıklama kutusu |

Çalışma klasörü `EL_CALISMA` ortam değişkeniyle verilir (yoksa bulunulan
klasör). İçinde `fused/AD_fused.jpg` (fotoğraf ya da `palmfuse.py` çıktısı)
ve boş bir `trace/` klasörü olmalı.

```bash
export EL_CALISMA=$PWD
python3 cizgi-izleme/ridge.py AD 0,0,GENISLIK,YUKSEKLIK 4,5.5,7.5
python3 cizgi-izleme/segs.py AD
# trace/AD_spec.json: her çizgi için 3-8 ara nokta (bkz. tracer.py başlığı)
python3 cizgi-izleme/tracer.py trace/AD_spec.json
python3 cizgi-izleme/probe.py AD trace/AD_paths.json <eşik>
python3 cizgi-izleme/ovzoom.py AD trace/AD_paths.json x0,y0,x1,y1 900 trace/kontrol.jpg ridgevis,roi
python3 cizgi-izleme/finalmap.py trace/AD_final.json
```

Eşik seçimi: her görüntüde, deri üzerindeki yumuşatılmış kırışık değerlerinin
90. yüzdeliği `tracer` eşiği, 80. yüzdeliği `probe` eşiği olarak iyi çalıştı.

Dikkat:
- Parmak izi sırtları (özellikle tepelerdeki ilmek desenleri) yanlış "çizgi"
  üretebilir. Kısa ve zayıf (ortanca r < ~0,12) izler düşük güvenli sayılmalı.
- Tek ara nokta yanlışsa yol komşu kırışığa atlar. Her izi `ovzoom.py` ile
  hem kırışık haritası hem fotoğraf üzerinde kontrol edin.
- Fotoğraf, videodan belirgin biçimde daha iyi sonuç verir. En iyisi: gün
  ışığı, yandan gelen ışık, avuç düz, flaşsız, aynı pozda 3-4 kare.
