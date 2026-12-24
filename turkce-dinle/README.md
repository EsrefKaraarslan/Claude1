# Türkçe Dinle

Yabancı dildeki YouTube videolarını (ve sesini paylaşan başka uygulamaları) izlerken konuşmayı
birkaç saniye geriden **Türkçe sesle** çeviren Android uygulaması. Altyazı göstermez,
Türkçe konuşur. Abonelik gerektirmez.

## Nasıl çalışır?

1. Uygulamada **Başlat**'a dokunursunuz, YouTube açılır.
2. Videoyu her zamanki gibi YouTube'da izlersiniz. Link vermeniz gerekmez.
3. Uygulama telefonda çalan sesi alır, Google'ın canlı çeviri hizmetine
   (Gemini Live Translate) gönderir ve gelen Türkçe sesi çalar. Türkçe konuşurken
   videonun kendi sesi kısılır. Türkçe geride kaldıkça konuşma hızlanır ve arayı kapatır.

Bildirim perdesine eklenebilen düğmeyle YouTube'dan çıkmadan da açılıp kapatılır.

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

- **Gizlilik:** Uygulama açıkken telefonda çalan sesler, sesli mesajlar dahil, Google'a
  gönderilir. Ücretsiz katmanda Google bu verileri ürünlerini geliştirmek için
  kullanabilir. Mikrofon dinlenmez, ekran görüntüsü alınmaz. Anahtar yalnızca telefonda
  saklanır. 10 dakika ses gelmezse uygulama kendini kapatır.
- **İnternet:** Kesintisiz konuşmada saatte en fazla 400 MB kadar harcar. Video
  duraklayınca gönderim durur.
- **YouTube uygulamasında izleyin:** Bazı uygulamalar sesini başka uygulamalarla
  paylaşmaz, onlarda çeviri çalışmaz. Netflix gibi korumalı yayınlar genelde böyledir.
  Chrome da 149'dan (Haziran 2026) eski sürümlerinde sesini paylaşmaz.
- **Sınırlar:** Ücretsiz katmanın kullanım sınırları vardır ve Google bunları
  değiştirebilir. Google hesabının yaşı 18 veya üstü olmalıdır.

## Bir şey çalışmazsa

Uygulama sorunu ana ekranda ve bildirimde yazar. Kırmızı kutudaki "Google'ın yanıtı"
satırı nedeni bulmaya yarar; yardım isterken ekran görüntüsünü ekleyin.

- **"Google bu anahtarı kabul etmedi":** Anahtarı baştan sona yeniden kopyalayın.
- **Türkçe ses gelmiyor, uyarı da yok:** Video zaten Türkçe olabilir ya da konuşma
  içermiyordur. Çeviri birkaç saniye geriden gelir.
- **"Ses çalıyor ama buraya ulaşmıyor":** Çalan uygulama sesini paylaşmıyordur. Videoyu
  YouTube uygulamasında açın.

## Geliştirme

Android SDK 36 ve JDK 17+ gerekir.

```bash
./gradlew :app:testMockUnitTest   # bağlantı ve ses hesapları için birim testleri
./gradlew :app:assembleRelease    # app/build/outputs/apk/release/app-release.apk
./gradlew :app:assembleMock       # 127.0.0.1:8765'teki sahte sunucuyla deneme (adb reverse ile)
```

Dağıtılacak sürümü imzalamak için kök klasöre `storeFile`, `storePassword`, `keyAlias` ve
`keyPassword` içeren bir `keystore.properties` koyun. Yoksa debug imzası kullanılır. İki
sürümün imzası farklıysa yenisini kurmadan önce eskisini kaldırmak gerekir.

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
