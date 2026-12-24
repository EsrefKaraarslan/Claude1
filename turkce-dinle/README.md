# Türkçe Dinle

Yabancı dildeki YouTube videolarını (ve sesini paylaşan başka uygulamaları) izlerken konuşmayı
birkaç saniye geriden **Türkçe sesle** çeviren Android uygulaması. Altyazı göstermez,
Türkçe konuşur. Ücretsizdir; hesap, anahtar ya da abonelik istemez. Çeviri telefonun içinde
yapılır, videonun sesi telefondan çıkmaz.

## Nasıl çalışır?

1. Uygulamada **Başlat**'a dokunursunuz, YouTube açılır.
2. Videoyu her zamanki gibi YouTube'da izlersiniz. Link vermeniz gerekmez.
3. Uygulama telefonda çalan sesi dinler, konuşmayı yazıya döker, Türkçeye çevirir ve
   telefonun Türkçe sesiyle söyler. Türkçe konuşurken videonun kendi sesi kısılır.

Geride kalmamak için cümlenin bitmesini beklemez, konuşan soluklandıkça parça parça çevirir.
Ama kelime kelime de çevirmez: başka dillerde yüklem çoğu zaman öndedir, Türkçede sonda. Bir
parçanın Türkçesi yarım kaldıysa söylemez, devamını bekleyip ikisini birlikte yeniden çevirir.
Türkçe sesin hızı videodaki konuşmaya göre kendiliğinden ayarlanır.

Bildirim perdesine eklenebilen düğmeyle YouTube'dan çıkmadan da açılıp kapatılır.

## Kurulum

Android 10 veya üstü, 64 bit bir telefon ve yaklaşık 1 GB boş yer gerekir. Çalışırken 1 GB'tan
çok bellek (RAM) kullanır; belleği 4 GB'tan az olan telefonlara uygun değildir.

1. `TurkceDinle.apk` dosyasını telefonda açın. Telefon sorarsa "bu kaynaktan yüklemeye"
   izin verin. Yeni Samsung telefonlarda
   [Otomatik Engelleyici](https://www.samsung.com/tr/support/mobile-devices/galaxy-cihazinizi-yeni-otomatik-engelleyici-ozelligi-ile-koruyun)
   kurulumu engelliyorsa Ayarlar > Güvenlik ve Gizlilik > Otomatik Engelleyici'den kapatın,
   kurduktan sonra yeniden açın.
2. Uygulamayı açıp **İndir**'e dokunun. Konuşma tanıma ve çeviri dosyaları bir kez iner
   (yaklaşık 700 MB); Wi-Fi kullanın. Yarıda kesilirse kaldığı yerden sürer.

## Bilinmesi gerekenler

- **Gizlilik:** Videonun sesi ve çevrilen yazılar telefondan çıkmaz. Mikrofon dinlenmez,
  ekran görüntüsü alınmaz. 10 dakika ses gelmezse uygulama kendini kapatır. Konuşmanın dilini
  anlayan Google kitaplığı
  [kullanım istatistikleri](https://developers.google.com/ml-kit/android-data-disclosure) gönderebilir.
- **İnternet:** Yeni bir dil ilk kez duyulduğunda o dilin çeviri paketi iner (13-33 MB).
  İngilizcenin paketi kurulumla gelir. Bunun dışında çeviri internet kullanmaz.
- **Diller:** İngilizce, Arapça, Almanca, Fransızca, İspanyolca, İtalyanca, Portekizce,
  Rusça, Ukraynaca, Hintçe, Çince, Japonca ve Korece dahil otuzdan fazla dil. Dili kendisi anlar.
- **Pil:** Telefon sürekli hesap yaptığı için ısınabilir, pil daha hızlı biter.
- **Doğruluk:** Çeviriyi makine yapar, yanlış olabilir. Özel adlarda, üst üste
  konuşmalarda ve yüksek müzikte daha çok yanılır. İngilizce dışındaki diller önce
  İngilizceye, oradan Türkçeye çevrilir. Şarkı, şiir ve Kur'an tilavetinde çeviriye
  güvenmeyin.
- **YouTube uygulamasında izleyin:** Bazı uygulamalar sesini başka uygulamalarla
  paylaşmaz, onlarda çeviri çalışmaz. Netflix gibi korumalı yayınlar genelde böyledir.
  Chrome da 149'dan (Haziran 2026) eski sürümlerinde sesini paylaşmaz.

## Bir şey çalışmazsa

Uygulama sorunu ana ekranda ve bildirimde yazar. **Son çeviri** kutusu duyduğu cümleyi,
Türkçesini ve videonun kaç saniye gerisinden geldiğini gösterir; yardım isterken ekran
görüntüsünü ekleyin.

- **"Telefon konuşmaya yetişemiyor":** Açık diğer uygulamaları kapatın. Telefon ısındıysa
  biraz dinlendirin, pil tasarrufu açıksa kapatın.
- **"Telefonda Türkçe ses yüklü değil ya da çalışmıyor":** Uygulamadaki **Türkçe sesi yükle**
  düğmesini kullanın.
- **Türkçe ses gelmiyor, uyarı da yok:** Video zaten Türkçe olabilir ya da konuşma
  içermiyordur.
- **"Ses çalıyor ama buraya ulaşmıyor":** Çalan uygulama sesini paylaşmıyordur. Videoyu
  YouTube uygulamasında açın.

## Geliştirme

Android SDK 36 ve JDK 17+ gerekir.

```bash
./gradlew :app:testMockUnitTest   # birim testleri
./gradlew :app:assembleRelease    # app/build/outputs/apk/release/app-release.apk
./gradlew :app:assembleMock       # emülatörde (x86_64) deneme; küçük modeli 127.0.0.1:8766'dan indirir
```

Dağıtılacak sürümü imzalamak için kök klasöre `storeFile`, `storePassword`, `keyAlias` ve
`keyPassword` içeren bir `keystore.properties` koyun. Yoksa debug imzası kullanılır. İki
sürümün imzası farklıysa yenisini kurmadan önce eskisini kaldırmak gerekir.

Büyük dosya isteyen testler ortam değişkenleriyle açılır, verilmezse atlanır. `LagTest` gecikmeyi
gerçek konuşma tanıma ve çeviriyle ölçer: `MODEL` (model klasörü), `SES` (16 kHz tek kanal wav),
`DIL` (sesin dili), `PAKETLER` (dil paketlerinin duracağı klasör) ve `SHERPA` (sherpa-onnx'in
bilgisayar kitaplığının klasörü). `YAVAS` ve `TAKILMA` ile yavaş bir telefon taklit edilir; ayrıntısı
testin başında yazar. `MarianTest` çeviriyi dener: `PAKETLER`; kendi metinleriniz
için `CEVRILECEK` (içinde `en.txt` gibi dosyalar olan klasör) ve `DILLER` (`en ar` gibi kodlar).

| Dosya | Görevi |
| --- | --- |
| `core/PhoneTranslator.kt` | Akış: dinle, böl, çevir, söyle. Geride kalınca ne yapılacağı |
| `core/Phrases.kt` | Akan konuşmayı çevrilecek parçalara böler |
| `core/PauseFinder.kt` | Konuşmadaki araları sesin kendisinden bulur |
| `core/MeaningJoiner.kt` | Türkçesi yarım kalan parçayı devamıyla birleştirir |
| `core/Turkish.kt`, `core/English.kt` | Bir parçanın anlamca tamamlanıp tamamlanmadığı |
| `core/Pace.kt` | Türkçe sesin hızı |
| `core/Downloader.kt` | Büyük dosyaları kaldığı yerden sürdürerek ve denetleyerek indirir |
| `marian/` | Mozilla'nın çeviri modelini indirir, ONNX'e dönüştürür ve çalıştırır |
| `phone/SherpaEars.kt` | Konuşma tanıma |
| `phone/OfflineInterpreter.kt` | Hangi dilden çevrileceği, gereken dil paketleri |
| `phone/SystemMouth.kt` | Telefonun Türkçe sesi |
| `PlaybackCapture.kt` | Telefonda çalan sesi alır |
| `TurkishPlayer.kt` | Türkçe sesi çalar |
| `Ducker.kt` | Türkçe konuşurken videonun sesini kıstırır |
| `PrepareService.kt` | Bir kerelik kurulum |
| `ListenService.kt` | Hepsini arka planda bir arada çalıştırır |

### Kullanılanlar

- Konuşma tanıma: NVIDIA
  [Nemotron 3.5 ASR Streaming 0.6B](https://huggingface.co/nvidia/nemotron-3.5-asr-streaming-0.6b)
  (OpenMDW-1.1), [sherpa-onnx](https://k2-fsa.github.io/sherpa/onnx/) (Apache-2.0) ile.
- Çeviri: Mozilla'nın Firefox için eğittiği
  [açık modeller](https://github.com/mozilla/firefox-translations-models) (MPL-2.0),
  [ONNX Runtime](https://onnxruntime.ai) (MIT) ile. Modeller telefonda, uygulamanın kendi koduyla
  ONNX biçimine dönüştürülür.
- Dilin anlaşılması: Google
  [ML Kit Language ID](https://developers.google.com/ml-kit/language/identification), telefonda.
- Testlerdeki konuşma kayıtları: [FLEURS](https://huggingface.co/datasets/google/fleurs) (CC BY 4.0).
