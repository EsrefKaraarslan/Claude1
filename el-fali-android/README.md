# El Çekim (Android, v0.1)

El okuması için iki elin fotoğraflarını adım adım, doğru açı ve ışıkla çeken Android uygulaması. Okumayı uygulama yapmaz. Uygulama, okuma için gereken fotoğrafları ve ölçümleri eksiksiz ve aynı düzende toplar, tek bir zip dosyasında verir. Tasarımın gerekçeleri `docs/el-fali/03-mobil-uygulama-cekim-ve-tespit.md` belgesinde.

## Ne yapar

Önce birkaç soru sorar: baskın el, yaş, avucun sertliği, elin sıcaklığı ve nemi. Sonra her el için yedi adımda çekim yapar, baskın elden başlar:

| Adım | Kare | Zorunlu mu |
|---|---|---|
| Avuç içi | 5 | evet |
| Avuç içi, ikinci ışık (ışığa göre çeyrek tur dönerek) | 3 | hayır |
| Dış kenar (serçe parmak tarafı) | 3 | hayır |
| Başparmak tarafı | 2 | hayır |
| El sırtı | 2 | hayır |
| Doğal duruş | 2 | hayır |
| Başparmak esnekliği (4 sn kayıt + 2 kare) | 2 | hayır |

Her adımda canlı görüntü MediaPipe ile telefonda incelenir. Fotoğraf, aşağıdaki koşulların hepsi sağlanınca kendiliğinden çekilir:
- Doğru el ve doğru yüz kamerada. Hangi elin hangi yüzünün göründüğü başparmağın konumundan çıkarılır.
- Parmak uçları, başparmak, bilek ve avucun dış kenarı kadrajda.
- El kadrajı yeterince dolduruyor.
- Avuç telefona paralel; yan çekimlerde el gerçekten yan dönmüş.
- Parmaklar düz.
- Avuçta ne karanlık ne parlama var.
- El ve telefon yaklaşık bir saniye sabit.

"Elle çek" düğmesi ya da ses tuşu her zaman çalışır. Çekimden önce avucun ortasına odaklanır ve pozlamayı oraya ölçer.

Gürültü azaltma ve kenar keskinleştirme, telefon izin veriyorsa en aza indirilir; ikisi de ince çizgileri ya siler ya da sahte çizgi üretir. Flaş kapalıdır.

Çekimden sonra her fotoğraf yeniden incelenir:
- El noktaları fotoğrafın kendisinde bulunur.
- Avuç bölgesinin netliği, parlaklığı ve ışık yönü tam çözünürlükte ölçülür.

Kontrol ekranı en net kareyi ve avucu tam çözünürlükte gösterir; büyütülebilir. Sorun varsa söyler: kesik parmak uçları, titreme, odak, ikinci çekimde ışığın aynı yönden gelmesi gibi. Kullanıcı onaylamadan önceki onaylı kareler silinmez.

## Kurulum (telefona)

1. `app-debug.apk` dosyasını telefona indirin.
2. Dosyaya dokunun. Android "bilinmeyen kaynaklardan yükleme" izni isterse, açtığınız uygulamaya (Dosyalar, Chrome vb.) bu izni verin.
3. "Yükle"ye basın. Play Protect uyarı verirse "Yine de yükle"yi seçin. Uygulama imzalı ama Play Store'dan gelmiyor.

En az Android 9 ve 64 bit (arm64) bir telefon gerekir.

Sonraki sürümler aynı anahtarla imzalandığı için eskisinin üstüne kurulur; kayıtlı çekimler kalır.

## Çıktı

Her çekim `Android/data/com.elfali.cekim/files/oturumlar/<tarih-saat>/` altında durur. "Gönder" bir zip hazırlar ve Android'in paylaşım menüsünü açar. "Telefona kaydet" zip'i `İndirilenler/ElCekim/` klasörüne kopyalar.

Zip'te iki tür dosya var:
- `<el>_<adım>_<sıra>.jpg`, örneğin `sag_avuc_3.jpg`. Pikseller kameranın kaydettiği gibidir; dik hâle getirmek için EXIF yönü uygulanmalı (`ImageOps.exif_transpose`).
- `metadata.json` (`"bicim": "el-cekim/1"`). İçinde şunlar var:
  - **Cihaz ve kamera:** odak uzaklıkları, sensör boyutu, en yakın odak, gürültü azaltma ve keskinleştirme ayarı, çözünürlük, zoom.
  - **Kullanıcının cevapları.**
  - **Her adım:** durumu, deklanşör anındaki uyarılar ve en net kare.
  - **Her kare:** jiroskop tepe değeri, canlı görüntüdeki ve fotoğraftaki 21 el noktası (dik görüntüye göre 0..1 ve metre cinsinden), elin eğimi, parmak düzlüğü, parmak aralık açıları, kadraj doluluğu, kesik bölgeler. Avuç bölgesi için ortalama parlaklık, patlak ve kapkara oranları, netlik (Laplace varyansı) ve ışık yönü.
  - **Esneklik adımı:** her karede başparmak ucunun bükülmesi ve başparmak ile işaret parmağı arasındaki açıklık, ayrıca en büyük geriye esneme.

"Hafif" paket her adımın en net karesini alır; avuç içi adımından üç kare. Kareleri birleştirmek (`docs/el-fali/araclar/palmfuse.py`) için "Tümü" daha iyidir.

## Gizlilik

El ve parmak fotoğrafları biyometrik veridir (KVKK md. 6, GDPR md. 9):
- Fotoğraflar yalnızca uygulamanın kendi klasöründe durur ve uygulama silinince silinir.
- Yedeklemeye ve cihaz taşımaya dahil edilmez (`veri_cikarma.xml`).
- El tespiti telefonda çalışır; uygulamanın kendisi internete hiçbir şey göndermez.

MediaPipe kütüphanesi Google'ın kendi gizlilik notuna göre görüntü içermeyen, anonim kullanım istatistikleri gönderebilir (`goo.gle/mediapipe-privacy`).

Uygulama çökerse hata kaydı (fotoğrafsız) bir dosyaya yazılır ve ana sayfada "Hata kaydını gönder" çıkar.

## Derleme

```bash
cd el-fali-android
export ANDROID_HOME=/path/to/android-sdk   # platforms;android-37.2 ve build-tools;37.0.0 kurulu olmalı
./gradlew assembleDebug                   # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest               # kalite kurallarının birim testleri
```

İlk derlemede el modeli (`hand_landmarker.task`, Apache 2.0, ~7,8 MB) Google'ın sunucusundan indirilir ve SHA-256'sı denetlenir.

Kullanılan sürümler:
- Android Gradle Plugin 9.5.3, Gradle 9.9.4, Kotlin 2.5.0
- CameraX 1.7.0, MediaPipe Tasks Vision 1.3.0, Compose BOM 2026.12.00

`app/debug-imza.keystore` yalnızca bu kişisel sürümü elle kurmak için kullanılan hata ayıklama anahtarıdır; parolası `android`. Mağazaya çıkacak bir sürüm başka bir anahtarla imzalanmalı.

### Testler

`app/src/test/` altındaki testler el geometrisi kurallarını yapay bir el üzerinde sınar:
- Hangi el ve hangi yüzü
- Eğim
- Parmak bükülmesi
- Kadrajdan taşma
- Sabitlik
- Işık yönü
- Netlik
- EXIF koordinat dönüşümleri

Gerçek fotoğraflarla sınamak için `tools/landmark_fixture.py` ile bir nokta dosyası üretin ve `EL_FIXTURE=/yol/dosya.txt ./gradlew testDebugUnitTest` çalıştırın. Bu dosya gerçek bir elin geometrisini taşır; repoya koymayın.

## Bilinen sınırlar (v0.1)

- **Eşikler:** Eğim, sabitlik ve ışık eşikleri iki gerçek fotoğraf ve yapay testlerle ayarlandı; telefonda denendikçe düzeltilecek.
- **Yan çekimler:** MediaPipe eli yandan her zaman bulamaz. Bu adımlarda "Elle çek" gerekebilir.
- **Esneklik:** Esneklik açısı tek kameradan kaba bir tahmindir.
- **RAW yok:** RAW (DNG) çekim henüz yok.
- **Sunucu yok:** Analiz şimdilik zip'in elle gönderilmesiyle yapılıyor.
