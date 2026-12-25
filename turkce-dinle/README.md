# Türkçe Dinle

Yabancı dildeki YouTube videolarını **Türkçe sesle** izleten Android uygulaması. Altyazı
göstermez, Türkçe konuşur. Abonelik gerektirmez.

## Nasıl çalışır?

**Linkle (önerilen):** YouTube'da videonun altındaki **Paylaş**'a, sonra **Türkçe Dinle**'ye
dokunursunuz ya da linki kopyalayıp uygulamada **Kopyaladığım linki aç** dersiniz. Uygulama
videonun ilk saniyelerinin Türkçesini hazırlar, sonra videoyu kendi içinde açıp Türkçe sesi
görüntüyle aynı anda çalar. Siz izlerken devamını hazırlar.

1. Google'ın Gemini hizmeti videoyu YouTube adresinden dinler ve söylenenlerin Türkçesini
   başlangıç ve bitiş süreleriyle yazar.
2. Yazılanlar Google'ın Türkçe sesleriyle okutulur.
3. Her söz, videoda aslının başladığı anda çalınır. Türkçesi uzun gelirse söz biraz
   hızlanır; yetmezse video biraz yavaşlar ya da kısa süre bekler.

**Link olmadan canlı çeviri:** Başka uygulamalar, canlı yayınlar ve YouTube dışında
oynatılamayan videolar için. **Başlat**'a dokunur, videoyu kendi uygulamasında izlersiniz.
Uygulama telefonda çalan sesi Google'ın canlı çeviri hizmetine (Gemini Live Translate)
gönderir ve gelen Türkçe sesi çalar. Türkçesi birkaç saniye geriden gelir, çevirisi de daha
zayıftır. Bildirim perdesine eklenebilen düğmeyle YouTube'dan çıkmadan açılıp kapatılır.

## Kurulum

Android 10 veya üstü gerekir.

1. `TurkceDinle.apk` dosyasını telefonda açın. Telefon sorarsa "bu kaynaktan yüklemeye"
   izin verin. Yeni Samsung telefonlarda
   [Otomatik Engelleyici](https://www.samsung.com/tr/support/mobile-devices/galaxy-cihazinizi-yeni-otomatik-engelleyici-ozelligi-ile-koruyun)
   kurulumu engelliyorsa Ayarlar > Güvenlik ve Gizlilik > Otomatik Engelleyici'den kapatın,
   kurduktan sonra yeniden açın.
2. Uygulamadaki **Google'da anahtar al** düğmesiyle
   [Google AI Studio](https://aistudio.google.com/apikey)'yu açın, Google hesabınızla
   girin, bir API anahtarı oluşturup kopyalayın.
3. Uygulamaya dönüp **Yapıştır**'a, sonra **Dene ve kaydet**'e dokunun.

Google projenizde faturalandırmayı (billing) **açmayın**. Açılmadığı sürece hizmet
[ücretsiz katmanda](https://aistudio.google.com/docs/pricing) çalışır.

## Bilinmesi gerekenler

- **Gizlilik:** Linkle izlerken Google'a videonun adresi, adı ve Türkçe metni gönderilir.
  Canlı çeviri açıkken ise telefonda çalan sesler, sesli mesajlar dahil, gönderilir.
  Ücretsiz katmanda Google bu verileri ürünlerini geliştirmek için kullanabilir. Mikrofon
  dinlenmez, ekran görüntüsü alınmaz. Anahtar yalnızca telefonda saklanır. Canlı çeviri,
  10 dakika ses gelmezse kendini kapatır.
- **İnternet:** Videonun kendisine ek olarak saatte en fazla 400 MB kadar harcar.
- **Linkle açılamayan videolar:** Gizli, liste dışı, yaş sınırlı ve üyelere özel videolar,
  canlı yayınlar, sahibi YouTube dışında oynatılmasına izin vermeyen videolar.
- **Canlı çeviri her uygulamada çalışmaz:** Bazı uygulamalar sesini başka uygulamalarla
  paylaşmaz. Netflix gibi korumalı yayınlar genelde böyledir. Chrome da 149'dan (Haziran
  2026) eski sürümlerinde sesini paylaşmaz.
- **Sınırlar:** Ücretsiz katmanın kullanım sınırları vardır ve Google bunları
  değiştirebilir. Örneğin
  [günde en çok 8 saatlik YouTube videosu](https://ai.google.dev/gemini-api/docs/video-understanding)
  verilebilir. Hazır Türkçe seslerin her biri günde yalnız 10 istek kabul ediyor. Uygulama
  bu yüzden bir istekte 100 saniyeye kadar konuşma okutur. Dört ses de dolunca Google'ın
  canlı sohbet sesine, o da okuyamazsa telefonun kendi Türkçe sesine geçer. Haklar her gün
  saat 11.00'de (yazın 10.00'da) yenilenir. Google hesabının yaşı 18 veya üstü olmalıdır.

## Bir şey çalışmazsa

Uygulama sorunu ana ekranda ve bildirimde yazar. Kırmızı kutudaki "Google'ın yanıtı"
satırı nedeni bulmaya yarar; yardım isterken ekran görüntüsünü ekleyin. Linkle izlerken
**Sorun raporunu kopyala** düğmesi olup bitenlerin kaydını kopyalar; içinde anahtarınız
yoktur ama izlediğiniz videonun adresi ve çevirisi vardır.

- **"Google bu anahtarı kabul etmedi":** Anahtarı baştan sona yeniden kopyalayın.
- **Canlı çeviride Türkçe ses gelmiyor, uyarı da yok:** Video zaten Türkçe olabilir ya da konuşma
  içermiyordur. Çeviri birkaç saniye geriden gelir.
- **"Ses çalıyor ama buraya ulaşmıyor":** Çalan uygulama sesini paylaşmıyordur. Videoyu
  YouTube uygulamasında açın.

## Geliştirme

Android SDK 36 ve JDK 17+ gerekir.

```bash
./gradlew :app:testMockUnitTest   # bağlantı ve ses hesapları için birim testleri
node --test app/src/test/js/*.test.js  # Türkçe sesle videoyu eşleyen kodun testleri
./gradlew :app:assembleRelease    # app/build/outputs/apk/release/app-release.apk
./gradlew :app:assembleMock       # 127.0.0.1:8765'teki sahte sunucuyla deneme (adb reverse ile)
```

Dağıtılacak sürümü imzalamak için kök klasöre `storeFile`, `storePassword`, `keyAlias` ve
`keyPassword` içeren bir `keystore.properties` koyun. Yoksa debug imzası kullanılır. İki
sürümün imzası farklıysa yenisini kurmadan önce eskisini kaldırmak gerekir.

Linkle izleme:

| Dosya | Görevi |
| --- | --- |
| `WatchActivity.kt` | İzleme ekranı; aşağıdakileri birbirine bağlar |
| `core/Dubbing.kt` | Oynayan yerin önünden giderek Türkçesini hazırlatır |
| `core/Script.kt` | Türkçe seslendirme metnini yazdırır |
| `core/Speech.kt`, `core/LiveSpeech.kt`, `PhoneSpeech.kt` | Metni okuyan asıl ses, yedeği ve son çare |
| `core/Pauses.kt` | Tek istekte okutulan sözleri aralarındaki sessizlikten böler |
| `core/Google.kt`, `core/Models.kt` | Google'a istek; dolan ya da yanıt vermeyen modelden ötekine geçiş |
| `VideoPage.kt`, `assets/player/page.js` | YouTube'un oynatıcısı ve ses parçaları |
| `assets/player/director.js` | Hangi sözün ne zaman, hangi hızla çalınacağı |

Canlı çeviri:

| Dosya | Görevi |
| --- | --- |
| `core/Translator.kt` | Google bağlantısı: ne zaman açılacağı, kopunca ne olacağı |
| `core/Protocol.kt` | Giden ve gelen mesajların biçimi |
| `PlaybackCapture.kt` | Telefonda çalan sesi alır |
| `TurkishPlayer.kt` | Türkçe sesi çalar |
| `core/PlaybackPace.kt` | Türkçenin hızını belirler: geride kaldıkça hızlanır |
| `core/PauseTrimmer.kt` | Geride kalınca cümle aralarındaki uzun durakları kısaltır |
| `Ducker.kt` | Türkçe konuşurken videonun sesini kıstırır |
| `ListenService.kt` | Bunları arka planda bir arada çalıştırır |
| `StartActivity.kt` | İzinleri sorar ve dinlemeyi başlatır |
