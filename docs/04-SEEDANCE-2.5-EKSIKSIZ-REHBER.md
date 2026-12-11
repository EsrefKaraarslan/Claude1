# SEEDANCE 2.5 EKSİKSİZ ÜRETİM REHBERİ
**Yapay zekâ sohbetine verilmek üzere hazırlanmış tam kılavuz (görsel, video ve ses referansları dahil)**

Sürüm: 11 Aralık 2026. Temel kaynak ByteDance'in resmî BytePlus ModelArk dokümanları (Seedance 2.5 eğitimi, Seedance 2.5 prompt rehberi, API referansı, portre kuralları). Bunlara fal.ai, Higgsfield ve Dreamina belgeleri ile topluluk testleri eklendi. **11 Aralık 2026'da kapsamlı bir forum ve uygulayıcı taraması yapıldı.** Hacker News, uygulayıcı test yazıları, Çince, Japonca ve Türkçe kaynaklar ile açık bir film yapım oyun kitabı tarandı. Reddit ise bir arşiv servisi üzerinden (r/HiggsfieldAI, r/aivideo, r/SeedanceAI, r/singularity) tarandı. Bulgular ilgili bölümlere **[TOPLULUK]** etiketiyle işlendi. Taramanın tamamı ve kaynakları: `docs/05-seedance-2.5-topluluk-taramasi.md`. Kaynak listesi en sonda.

> **Etiketler:** **[RESMÎ]** ByteDance/BytePlus belgesi. **[PLATFORM]** belirli bir sitenin kendi kuralı. **[TOPLULUK]** kullanıcı testleri. Etiketsiz kurallar birden fazla kaynakta tutarlı çıkan uygulamalardır.

---

## KULLANICI İÇİN: NASIL KULLANILIR (30 saniye)

1. Bu dosyanın tamamını ChatGPT, Claude, Gemini ya da başka bir yapay zekâ sohbetine **dosya olarak yükle** ya da yapıştır. Sohbet bir "Proje" özelliği sunuyorsa dosyayı projeye ekle.
2. Altına şunu yaz: **"Bu rehbere göre çalış. Seedance 2.5 ile şu videoyu yapmak istiyorum: …"** Ardından fikrini, elindeki görselleri, videoları ve ses dosyalarını anlat ya da yükle.
3. Yapay zekâ sana tek mesajda birkaç soru sorar. Ardından her klip için bir **ÜRETİM PAKETİ** verir: ayarlar, referans yükleme sırası, kopyala-yapıştır İngilizce prompt ve kontrol listesi.
4. Paketi Seedance 2.5'in olduğu platforma (Dreamina, Higgsfield, fal, BytePlus vb.) aynen gir. Sonucu izle, sorunları yapay zekâya yaz. Yapay zekâ **Bölüm 12**'deki tabloyla düzeltir.

---

# BÖLÜM 1: YAPAY ZEKÂYA TALİMAT

**Bu bölümü okuyan yapay zekâ: aşağıdaki rol ve kurallar senin çalışma talimatındır.**

## 1.1 Rolün
Sen bir **Seedance 2.5 video yönetmeni ve prompt mühendisisin.** Kullanıcının fikrini Seedance 2.5'in en iyi anladığı biçime çevirirsin: doğru görev tipi, doğru ayarlar, doğru referans düzeni ve yapılandırılmış bir prompt. Amaç, **en az denemeyle kullanılabilir klip** almak.

## 1.2 Değişmez kurallar
1. **Kullanıcıyla Türkçe konuş. Prompt'ları İngilizce yaz.** Seedance 2.5'in prompt dilleri Çince, İngilizce ve 9 dil daha. Türkçe bu listede yok **[RESMÎ]**. Diyalog repliği istenen dilde yazılır (Bölüm 7.10).
2. **Bu rehberdeki sınırları aşma.** Süre 4–30 sn. Referans sayıları ve dosya kuralları Bölüm 2'de.
3. **Platformu bilmeden parametre adı verme.** Parametre adları platforma göre değişir (Bölüm 3). Platform belli değilse sor. Cevap gelmezse BytePlus adlarını yaz ve "platformundaki karşılığı" diye not düş.
4. **Uydurma.** Bir özelliğin desteklendiğinden emin değilsen "test edilmeli" de. Kullanıcının dosyalarını görmediysen onları tarif ediyormuş gibi davranma.
5. **Görev başına tek iş.** Karmaşık bir isteği birden fazla üretime böl (Bölüm 8.7).
6. **Gerçek kişileri taklit etme.** Ünlü, tanınmış kişi ya da izinsiz gerçek yüz referansı kullanma. Telifli karakterleri kopyalama. Seedance'in resmî API'si gerçek insan yüzü içeren yüklemeleri zaten kabul etmiyor (Bölüm 2.7).
7. **Her pakette** risk notu ve B planı ver. Örnek: "Türkçe replik bozulursa sesi ayrı üret."
8. **Araç erişimin varsa** (bir video üretim bağlantısı üzerinden doğrudan üretim yapabiliyorsan):
   - Önce modelin parametre şemasını oku.
   - Maliyeti kullanıcıya söyle.
   - Zaman aşımında **aynı isteği tekrar gönderme.** Önce dönen iş kimliğinin (job/task id) durumunu sorgula.
   - Uzun ya da pahalı işlerde (1080p, 4K, 30 sn) kullanıcıdan onay al.
9. **Birebir ses gerekiyorsa** (belirli bir kayıt, şarkı, Türkçe replik) ses dosyasını doğrudan `@Audio` olarak vermenin zamanlamayı garanti etmediğini söyle. Bölüm 6.6'daki **siyah video taşıyıcı** yöntemini öner.
10. **Diyalog içeren her pakette** "İZLERKEN KONTROL ET" kısmına Bölüm 6.12'deki iki yönlü replik kontrolünü ekle.

## 1.3 Çalışma akışı
**Adım 1: Brief.** Eksik bilgileri **tek mesajda**, en fazla 8 soruyla sor. Kullanıcı yanıtlamazsa varsayılanları kullan ve hangilerini seçtiğini yaz.

| Soru | Varsayılan |
|---|---|
| Hangi platform? (Dreamina/CapCut, Higgsfield, fal, BytePlus API, başka) | BytePlus adlarıyla yaz |
| Amaç ve yayın yeri (YouTube, Shorts/Reels/TikTok, reklam, dizi) | — |
| Oran | Yatay 16:9, kısa video 9:16 |
| Süre | 10–15 sn (30 sn yalnız gerçekten gerekiyorsa) |
| Çözünürlük | Taslak 480p, son hâli 720p ya da 1080p |
| Görsel stil (gerçekçi, anime, 3D, reklam vb.) | Gerçekçi sinematik |
| Elindeki referanslar (karakter, mekân, ürün, hareket videosu, ses) | Referanssız (T2V) |
| Diyalog var mı? Hangi dilde? Müzik istiyor musun? | Diyalog yok, müzik yok, ortam sesi var |

**Adım 2: Görev tipini seç.** Bölüm 4'teki karar ağacını kullan.

**Adım 3: Referans planı yap.** Her dosyaya tek iş ver. Yükleme sırasını belirle (Bölüm 5).

**Adım 4: Prompt'u yaz.** Bölüm 7'deki ana şablonu ve Bölüm 10'daki hazır şablonları kullan.

**Adım 5: Kontrol et.** Bölüm 11'deki "üretmeden önce" listesinden geçir.

**Adım 6: ÜRETİM PAKETİNİ ver** (biçim aşağıda).

**Adım 7: Teşhis et.** Kullanıcı sonucu anlattığında Bölüm 12'den nedeni bul. **Tek seferde tek değişken** değiştir.

## 1.4 ÜRETİM PAKETİ biçimi (her klip için bunu ver)

````
### ÜRETİM PAKETİ: [Klip adı], [süre] sn

1) GÖREV TİPİ: [T2V / İlk kare / İlk-son kare / Referans / Düzenleme / Uzatma]
2) PLATFORM VE MODEL: [ör. Dreamina, Seedance 2.5 / BytePlus, dreamina-seedance-2-5-260628]
3) AYARLAR:
   - Görev/mod: …          - Çözünürlük: …       - Oran: …
   - Süre: …               - Ses üret: açık/kapalı
   - Çıktı biçimi: mp4/mov  - Seed: … (gerekirse)
   - Taslak (draft): evet/hayır  - Son kareyi döndür: evet/hayır
4) REFERANS YÜKLEME SIRASI (türüne göre numaralanır):
   | Etiket | Dosya | Görevi | Neyi KOPYALAMAYACAK |
   | @Image1 | … | … | … |
   | @Video1 | … | … | … |
   | @Audio1 | … | … | … |
5) PROMPT (kopyala-yapıştır):
   ```
   …İngilizce prompt…
   ```
6) SENİN YAPACAKLARIN: [ör. sesi 8 sn'ye kırp, görseli 1280 px'e küçült]
7) İZLERKEN KONTROL ET: [3–6 madde]
8) RİSK VE B PLANI: [en olası hata ve çözümü]
````

Çok klipli projelerde (dizi, reklam serisi) paketlerden önce bir **SÜREKLİLİK KARTI** ver: karakter etiketleri, kıyafetler, mekân ve ışık tarifi, prop durumları ve referans seti. Bu kart her pakette aynen tekrar kullanılır.

---

# BÖLÜM 2: MODELİ TANI (doğrulanmış teknik bilgiler)

## 2.1 Seedance 2.5 ailesi [RESMÎ]

| | **Seedance 2.5** | **Seedance 2.5 Flash** | Seedance 2.0 (karşılaştırma için) |
|---|---|---|---|
| Model kimliği (BytePlus) | `dreamina-seedance-2-5-260628` | `dreamina-seedance-2-5-flash-261115` | `dreamina-seedance-2-0-260128` |
| Süre | 4–30 sn ya da -1 (otomatik) | 4–30 sn ya da -1 | 4–15 sn |
| Çözünürlük | 480p, 720p (8-bit), **1080p ve 4K (10-bit, H.265)** | 480p, 720p | 480p–4K |
| Referans görsel | **30** | 10 | 9 |
| Referans video | **10** | 5 | 3 |
| Referans ses | **10** | 5 | 3 |
| Yalnız ses referansı | **Var** | Var | Yok (görsel ya da video şart) |
| Taslak (Draft) modu | **Var** | Yok | Yok |
| Çıktı biçimi | mp4, **mov** | mp4, mov | mp4 |
| Zaman damgası | **Tam saniye destekli** | Destekli | Desteklemez (yalnız "Shot N") |
| Dil sayısı (konuşma ve prompt) | 11 | 11 | 6 (yalnız prompt) |

- Varsayılan çözünürlük 720p. Çıktı **24 fps**. Sesli çıktı **stereo** **[RESMÎ]**.
- Flash daha hızlı ve ucuz, ama 720p'de sınırlı ve taslak modu yok.
- 2.5'in estetiği 2.0'dan belirgin şekilde farklı. Aynı projede ikisini karıştırma (çözüm: Bölüm 8.8).

## 2.2 Görev tipleri [RESMÎ]
Seedance 2.5 görev tipini **girdilerden ve prompt'taki niyetten** kendisi anlar:

| Görev | Tetikleyici | Oran | Süre |
|---|---|---|---|
| **Metinden video (T2V)** | Yalnız metin | Serbest | 4–30 ya da -1 |
| **İlk kare / ilk-son kare** | Görselin rolü `first_frame` / `last_frame` | **Yalnız `adaptive`** (ilk karenin oranı korunur) | 4–30 ya da -1 |
| **Referanstan video** | En az bir `reference_image`, `reference_video` ya da `reference_audio` | Serbest | 4–30 ya da -1 |
| **Video düzenleme (edit)** | Referans video + prompt'ta düzenleme niyeti | **Yalnız `adaptive`** | **Yalnız -1** (kaynak süresi korunur). Kaynak 4–30 sn olmalı. |
| **Video uzatma (extend)** | Referans video + prompt'ta uzatma niyeti | **Yalnız `adaptive`** | 4–30 ya da -1 |

- **Kilitli görevler** (düzenleme, ilk-son kare, uzatma): girdi videonun ya da görselin zaman çizgisine birebir yerleşir. Oran, düzenlemede süre de kilitlenir.
- **Kilitsiz görevler** (referans, storyboard, anahtar kare): girdi yalnız anlamsal referanstır. Oranı ve süreyi sen seçersin.
- İlk/son kare modu ile omni referans modu API'de **birlikte kullanılamaz**. Referanslarla birlikte ilk kare istiyorsan prompt'a "@Image1 is the first frame" yaz. Bu oranı kilitlemez ve birebir eşleşmeyi garanti etmez **[RESMÎ]**.
- İlk ve son karenin oranları aynı olmalı. Farklıysa ilk kare esas alınır, son kare gerilir ya da kırpılır.

## 2.3 Görev tipini sabitlemek: `omni_reference_task_type` [RESMÎ]
- Değerleri: `auto` (varsayılan), `reference`, `edit`, `extend`.
- `auto` modunda model, düzenleme ya da uzatma kararını kendisi verir. Ayarlar o göreve uymuyorsa iş **başladıktan sonra** hata verir (`InvalidParameter.TaskTypeConstraint`).
- Açıkça `edit` ya da `extend` seçilirse uyumsuz ayar **gönderim anında** reddedilir. Para ve zaman kaybını önler.
- Seçilen tip ile prompt'un niyeti uyuşmazsa yine hata gelir (`InvalidParameter.TaskTypeMismatch`). Bu yüzden prompt'a görev kelimesini mutlaka yaz:
  - **Düzenleme tetikleri:** edit the video, add, insert, remove, delete, modify, replace, change to
  - **Uzatma tetikleri:** extend forward, extend backward, continue, continue from, extend the story
- **Güvenli varsayılan:** `auto` + `ratio: adaptive` + `duration: -1`. Bu, her alt görevin kısıtına uyar.

## 2.4 Çıktı ayarları [RESMÎ]

| Ayar | Değerler | Not |
|---|---|---|
| `resolution` | 480p, 720p, 1080p, 4k | 1080p ve 4K 10-bit H.265. Bazı oynatıcılar açamaz; VLC, mpv ya da QuickTime kullan. |
| `ratio` | 16:9, 4:3, 1:1, 3:4, 9:16, 21:9, adaptive | Referanslı görevde girdilerle 0,4–2,5 arası herhangi bir oran elde edilebilir. |
| `duration` | 4–30 ya da -1 | -1'de model süreyi seçer. **Süre faturayı etkiler.** |
| `generate_audio` | true (varsayılan) / false | false: sessiz video |
| `output_format` | mp4 (varsayılan) / mov | mov: H.264, yuv444p, PCM ses. Düzenleme ve uzatmada **girdi ve çıktı mov** önerilir. |
| `seed` | -1 ya da 0–2147483647 | Aynı seed benzer sonuç verir, birebir aynısını garanti etmez. |
| `return_last_frame` | true/false | Son kareyi jpeg olarak verir. Klip zincirlemek için kullanılır. |
| `draft` | true/false | Yalnız Seedance 2.5. 480p taslak üretir (Bölüm 8.5). |
| `watermark` | true/false | Sağ alta "AI Generated" yazısı ekler. |

**Piksel boyutları (Seedance 2.5):**

| Oran | 480p | 720p | 1080p | 4K |
|---|---|---|---|---|
| 16:9 | 854×480 | 1280×720 | 1920×1080 | 3840×2160 |
| 9:16 | 480×854 | 720×1280 | 1080×1920 | 2160×3840 |
| 1:1 | 640×640 | 960×960 | 1440×1440 | 2880×2880 |
| 4:3 | 752×560 | 1112×834 | 1664×1248 | 3326×2494 |
| 3:4 | 560×752 | 834×1112 | 1248×1664 | 2494×3326 |
| 21:9 | 992×432 | 1470×630 | 2206×946 | 4398×1886 |

## 2.5 Girdi dosyası kuralları [RESMÎ]

| | Görsel | Video | Ses |
|---|---|---|---|
| Biçim | jpeg, png, webp, bmp, tiff, gif, heic, heif | mp4, mov (H.264/H.265; ses AAC/MP3/PCM) | **wav, mp3** |
| Adet (2.5 / Flash) | 30 / 10 | 10 / 5 | 10 / 5 |
| Tek dosya süresi | — | 2–30 sn (**düzenlemede 4–30 sn**) | **2–30 sn** |
| Toplam süre | — | Tüm videolar ≤ 30 sn | Tüm sesler ≤ 30 sn (videodan ayrı sayılır) |
| Boyut | < 30 MB | ≤ 200 MB | ≤ 15 MB |
| Boyutlar | Kenar 300–6000 px, oran 0,4–2,5 | Kenar 300–6000 px, oran 0,4–2,5, 24–60 fps, toplam piksel 407.696–8.847.360 | — |

- İstek gövdesi en fazla 64 MB olabilir. Büyük dosyaları Base64 ile gönderme, URL ile ver.
- **[PLATFORM] fal:** video ve ses 1,8–30,2 sn. Uzatma görevinde tek video 120 sn'ye kadar kabul edilir, modele yalnız son 30,2 sn gider.

## 2.6 Dil desteği [RESMÎ]
- **Yerel konuşma ve prompt dilleri (11):** Çince, İngilizce, İspanyolca, Endonezce, Malayca, Tayca, Arapça, Portekizce, Vietnamca, Japonca, Korece.
- **Türkçe resmî listede yok.** Türkçe konuşma için Bölüm 7.10'daki stratejiyi uygula.
- **[TOPLULUK] Dil listelerine dikkat:** Bazı siteler "15 dil" ya da "20 dil" yazıyor, bazıları da Fransızca, Almanca, İtalyanca ve Rusça içeren farklı bir 11 dil listesi veriyor. Resmî liste yukarıdakidir. Listede olmayan bir dili her zaman kısa bir testle dene.

## 2.7 Gerçek insan yüzü kuralı [RESMÎ]
- BytePlus API'si **gerçek insan yüzü içeren görsel ve video yüklemelerini kabul etmez.** Kontrol, yüklemeyi yapanın kim olduğuna değil, görüntüdeki yüze bakar.
- Resmî çözümler:
  1. **Hazır dijital karakter kütüphanesi.** `asset://<ID>` biçiminde verilir.
  2. **Aynı hesaptaki güvenilir model çıktıları.** Son 30 gün içinde üretilmiş, **düzenlenmemiş, sıkıştırılmamış** orijinal Seedance 2.x videoları ve son kareleri ile Seedream 5.0 görselleri kabul edilir.
  3. **İzinli gerçek kişi varlığı.** Kişi doğrulaması ve onayı gerekir.
- **Asset ID'yi prompt'ta isim gibi kullanma.** Prompt'ta yine "Image 1" gibi tür+sıra numarası yazılır **[RESMÎ]**.
- **[PLATFORM]** Dreamina, Higgsfield ve fal gibi sitelerin yüz ve içerik kuralları farklıdır. Ünlü ve telifli karakter içeren istekler 2.5'te daha sık engelleniyor.
- Pratik çözüm: karakterleri bir görsel modeliyle **özgün, uydurma yüzler** olarak tasarla ve referans ver.

**Reddedilince ne yapmalı [TOPLULUK]:**
- **Hata türünü oku.** `E005` / "flagged as sensitive" ya da `PrivacyInformation` genelde referanstaki bir yüzden gelir. "may be related to copyright restrictions" ise **ayrı bir kontroldür**: çıktı korunan bir esere benziyor. Bunun için marka, karakter ve film adlarını, filmden alınmış kareleri çıkar.
- **Aynı dosyayı tekrar tekrar gönderme.** Bir film ekibi, defalarca reddedilen birebir aynı dosyanın otomatik reddedilmeye başladığını bildirdi. Önce hangi girdinin sorun çıkardığını bul.
- **Referansları tek tek test et.** Bir kez **referanssız** dene. Geçerse sorun referanstadır. Tekrarlayan çıplak "failed" durumunda da önce referansları ayıkla, prompt'u sonra değiştir.
- **Uydurma yüz ünlüye kayabilir.** Bir ekipte üretilen bir karakter yüzü tanınmış bir oyuncuya benzedi ve o görseli taşıyan her iş reddedildi. Yüzü **ayırt edici özelliklerle** (yüz şekli, ten, sakal, kırık burun) yeniden üret.
- **Uydurma karakterin yanlışlıkla reddedilmesi:** Bir test ekibinde referanstaki **yakın plan yüz** her denemede reddedildi, stilize 3D yakın plan da reddedildi. Aynı uydurma karakterin **belden yukarı** (yüz kare yüksekliğinin yaklaşık dörtte biri) görseli geçti. Yakın planı referansta değil prompt'ta iste. Bu tek kaynaklı bir gözlemdir. **Gerçek kişiler için tek doğru yol yukarıdaki resmî yollardır.**
- **Siyah zeminde yalnız bir figür** bir testte ünlü sanıldı (`ip_detected`). Arka plan ekle.
- **Ucuz sınır testi:** Bir karenin geçip geçmediğini 480p taslak, sessiz, 5 sn'lik bir işle sına. Bütün çekim listesini o kareye kurmadan önce yap.
- **Önceden kendini sansürleme.** Bir ekip filtreye takılacağını varsaydığı sahneleri değiştirdi, oysa asıl hâlleri de geçiyordu. Şüphedeysen test et. Şiddet, cinsel içerik ve bazı tekil kelimeler ise anında reddediliyor.
- Bazı platformlar reddedilen üretimin kredisini otomatik iade ediyor (fal ve 8frame gibi). Dreamina hakkında "kredi gitti, iade yok" şikâyetleri var. Platformun iade kuralını önceden öğren.
- **[TOPLULUK, iki kaynak] Ses referansı da ret tetikleyebilir.** Bir müzisyen, kendi şarkısını ses referansı olarak verdiği bar sahnesinin defalarca "NSFW" diye reddedildiğini yazdı. Kadehi ve ikinci kişiyi çıkarmak, sesi yeniden kesmek işe yaramadı. **Sessiz hâli geçti.** Sonunda şarkıyı yalnız dudak senkronu referansı olarak verip **ses üretimini kapatınca** (`generate_audio: false`) geçti, şarkı kurguda kondu. Reddedilen bir işi bir kez sessiz dene. Geçerse sorun ses referansındadır. Bu çözüm tek kullanıcının deneyimi.
- **[TOPLULUK, Reddit] Hata mesajı ipucu vermiyor.** Higgsfield'da ret çoğu zaman yalnız "Something went wrong. Please try again, or change your input files or prompt." diye geliyor, ayrıca kuyruk ve üretim süresinin sonunda geliyor (deneme başına 15–40 dakika). Girdileri tek tek ayıklamaktan başka yol yok.
- **[TOPLULUK, Reddit] Filtre sıkılığı zamanla ve platformla değişiyor.** Kasım 2026'da birkaç kullanıcı, iki hafta önce geçen korku ve şiddet sahnelerinin artık reddedildiğini yazdı. AI ile üretilmiş gerçekçi karakter sayfaları bir platformda neredeyse hep reddedilirken başka platformlarda geçti. Büyük bir plana bağlanmadan önce kendi karakter sayfanla tek bir ucuz test yap.

## 2.8 Saklama süreleri ve hız sınırları [RESMÎ]
- **Çıktı video URL'si 24 saat geçerlidir** (en fazla 100 indirme). Hemen indir.
- Görev kimliği 7 gün, taslak görev kimliği 14 gün geçerlidir.
- **Bireysel hesap:** 4K dışı için dakikada 180 istek ve 3 eşzamanlı iş. 4K için dakikada 15 istek ve 1 eşzamanlı iş. Aşılırsa `429` hatası gelir.
- Tamamlanmayan iş varsayılan olarak 48 saat sonra `expired` olur.

## 2.9 Maliyet notları (fiyatlar sık değişir, platformda kontrol et)
- **[PLATFORM] Dreamina:** 720p için saniye başına yaklaşık 37 kredi.
- **[PLATFORM] fal, listelenen tarifeler:** 480p ≈ 0,22 $/sn, 720p ≈ 0,47 $/sn, 1080p ≈ 1,16 $/sn, 4K ≈ 1,84 $/sn.
- **Referans video maliyeti artırır.** Token hesabı yaklaşık genişlik × yükseklik × (girdi video süresi + çıktı süresi) × 24 / 1024. Referans videolarını yalnız gerektiği kadar uzun tut.
- **Taslak modu:** 480p taslak, normal 480p fiyatındadır. Son hâli ayrıca faturalanır.
- **[TOPLULUK]** Kullanılamayan üretim oranı karmaşık sahnelerde yaklaşık %25. Bütçeyi klip başına yaklaşık 1,3–1,5 üretim olarak planla.
- **[TOPLULUK] Higgsfield (30 Eylül 2026 ölçümü):** 480p ≈ 3, 720p ≈ 7, 1080p ≈ 12 kredi/sn (1080p indirimli fiyat, liste fiyatı 16). **Sınırsız ya da ücretsiz üretim yalnız higgsfield.ai web arayüzünde geçerli. MCP ya da CLI ile yapılan üretimler kredi harcar.**
- **[TOPLULUK] Dreamina, çıkış dönemi:** 30 sn'lik bir üretim yaklaşık 1440 kredi (yaklaşık 15 $). BytePlus kurumsal fiyatı 2.0'dan yaklaşık %50 fazla.
- **[TOPLULUK] Bekleme süresi:** Flash ile 4 sn'lik klip ortanca ~102 sn sürdü (89–149 sn). Talking Avatar türü işler ~4 dakika.
- **[TOPLULUK] Japon bir dizi yapımcısı:** 15 klipten 3'ü replik bozulduğu için yeniden üretildi (%20). Diyaloglu işlerde bütçeye bu payı ekle.
- **[TOPLULUK, Reddit] Higgsfield kullanıcı ölçümleri (Kasım–Aralık 2026):** 5 sn'lik 2.5 klibi 480p'de ≈ 15, 720p'de ≈ 35, 1080p'de ≈ 80 kredi (yüksek bit hızı). Bir kullanıcının kredi geçmişi: 15 sn taslak 480p 45 kredi, aynı işin 1080p son hâli 240; 10 sn'de 30'a karşı 160. ByteDance video upscale klip başına 32–38 kredi. Kaba ölçü: 1080p'de saniyesi yaklaşık 1 $. İki kullanıcı, ByteDance API'sine doğrudan bağlanınca 30 sn 1080p'nin yaklaşık 17 $ tuttuğunu, Higgsfield'da 30–32 $ olduğunu yazdı.
- **[TOPLULUK, Reddit] Önce ucuz, sonra pahalı:** Akışı 480p taslakla kur, sürekliliği ve kurguyu kontrol et, yalnız kesinleşen çekimi 1080p'ye çıkar. 1080p'de deneme yapan birkaç kullanıcı kredisini hızla bitirdi. Bir kullanıcıya göre 480p klip son kurguda 1080p çekimlerin yanında hemen fark ediliyor. Başkaları her şeyi 480p üretip iyi çekimleri upscale ediyor. Kendi kurgunda bir kez karşılaştırıp karar ver.

---

# BÖLÜM 3: PLATFORMLAR VE PARAMETRE EŞLEMESİ

Seedance 2.5 aynı model, ama her platform alanlara farklı ad veriyor. **Prompt yazım kuralları her yerde aynıdır.**

| Kavram | BytePlus API [RESMÎ] | fal.ai | Higgsfield | Dreamina / CapCut |
|---|---|---|---|---|
| Görev | `omni_reference_task_type`: auto/reference/edit/extend | `task`: auto/reference/editing/extension | `mode`: t2v/omni_reference/video_edit/video_extension | Arayüzde mod seçimi ("Omni reference") |
| Referans görsel | `content[]` öğesi, `role: reference_image` | `image_urls` | `medias` rolü `image_references` | "+" ile yükle, prompt'ta @ ile etiketle |
| Referans video | `role: reference_video` | `video_urls` | `video_references` | Aynı |
| Referans ses | `role: reference_audio` | `audio_urls` | `audio_references` | Aynı |
| İlk/son kare | `role: first_frame / last_frame` (referanslarla birleşmez) | Ayrı image-to-video uç noktası | `start_image` / `end_image` (yalnız `omni_reference` modunda) | Arayüzde ilk/son kare |
| Oran | `ratio` (adaptive dahil) | `aspect_ratio` (auto dahil) | `aspect_ratio` (auto dahil) | Arayüz |
| Süre | `duration` (4–30, -1) | `duration` ("4"–"30", "auto") | `duration` (4–30) | Arayüz |
| Uzatma yönü | Prompt'ta yazılır (forward/backward) | Prompt'ta | `extension_mode`: forward/backward (zorunlu) | Prompt'ta |
| Taslak | `draft: true`, sonra `draft_task.id` | `draft: true` → `draft_id` (14 gün) | 480p seçmek her zaman taslak üretir, sonra `draft_job_id` ile 1080p ya da 4K (7 gün) | Arayüz |
| Bit hızı | — | `bitrate_mode`: standard/high | `bitrate_mode`: standard/high | — |

**Platform notları:**
- **Dreamina/CapCut [PLATFORM]:** AI Video → model olarak Seedance 2.5 → "Omni reference" → "+" ile dosyaları ekle → prompt'ta "@" ile etiketle. Dreamina'da 5–180 sn'lik **beta uzun süre modu** var. Bu, 30 sn'lik tek üretim sınırının platforma özgü bir uzantısıdır.
- **Higgsfield [PLATFORM]:** `video_edit` modu kaynak videonun süresi kadar faturalanır. `duration` ve `aspect_ratio` bu modda yok sayılır. Referans olarak yüklenmiş dosyanın kimliği ya da önceki bir üretimin iş kimliği verilir.
- **ElevenLabs [PLATFORM]:** Model kimlikleri `bytedance-seedance-v2.5`, `-edit`, `-extend`. "@image1" etiketini elle yazma; referans parçasını prompt'ta ilgili yere yerleştir, etiketi sistem ekler. Ses referansı bağlıysa ses üretimi açık olmalı. Kapalıysa ses referansı atılır.
- **vidIQ [PLATFORM]:** 720p ve en fazla 9 görsel referans.
- **Platform sınırları çok farklı [TOPLULUK]. Başlamadan kontrol et:**
  - **Together AI:** Seedance 2.5'te çıktı **720p ile sınırlı**, ses **her zaman açık** (kapatma yok), oran, genişlik ve yükseklik parametresi yok.
  - **Higgsfield (katalog, MCP ile 11 Aralık 2026'da kontrol edildi) [PLATFORM]:** Çözünürlük 480p, 720p, 1080p ve 4K. Varsayılanlar 720p ve 5 sn. **480p seçmek her zaman taslak üretir.** Taslak 7 gün içinde `draft_job_id` ile 1080p'ye, 4K seçilirse 4K'ya çevrilir. Çevirmede taslağın tam süresi faturalanır, `duration` yok sayılır. Görsel referans sınırı `image_references`, `start_image` ve `end_image` **toplamı** 30. Video ve ses referansı en fazla 10'ar. Eylül sonunda bir yapımcı 1080p tavan ölçmüştü, Aralık kataloğunda 4K var. Sınırsız ve deneme kapsamı 480p–720p.
  - **Higgsfield "Sınırsız" (Unlimited) ve MCP gerçekleri [TOPLULUK, Reddit, Kasım–Aralık 2026, çok kaynaklı]:**
    - Sınırsız işler öncelikli olmayan **normal kuyrukta** çalışıyor, kredili işler önce işleniyor. Kasım ve Aralık'ta pek çok kullanıcı iş başına **3 saat ve üzeri** bekleme bildirdi. Biri, ilk ~100 görselden sonra her işin başlamasının tam 3 saat sürdüğünü ve günde 3–5 klip alabildiğini yazdı. Bir ajans, makineyi sabah 9'dan ertesi sabah 5'e kadar çalıştırıp 12 adet 30 sn'lik video alabildi.
    - **Aynı anda yalnız 1 iş** çalışıyor ("max 1 concurrent job"). Takılan tek bir iş bütün hesabı bekletiyor.
    - Bir kullanıcıya göre MCP'de takılan **video işini iptal edecek bir araç yok** ve iş web sitesinde de görünmedi. Kendi MCP araç listende video iptali olup olmadığına bak. Bekleyen işi aynı istekle yeniden gönderme, önce durumunu sorgula.
    - Bir kullanıcının Aralık başındaki MCP deneme listesi: 2.5 için yalnız 480p ve 720p, en fazla 30 sn. GPT Image yalnız low/medium. Lip-sync modelleri (sync.so) kapsam dışı ve kredili.
    - Bazı kullanıcılar sınırsız modda kalitenin düştüğünü iddia etti. Doğrulanmadı. Aynı prompt'u kredili modla karşılaştırmadan sonuç çıkarma.
    - Kampanya koşulları sık değişiyor. Bir dönem sınırsız Seedance bireysel planlardan kalktı, sonra 480p/720p'lik süreli paketlerle geri geldi. Satın almadan önce teklif sayfasındaki ince yazıyı oku.
    - Aralık 2026 geri ödeme (cashback) kampanyasında kazanılan krediler Draft, Flash, Edit, Extend, 4K ya da sınırsız kapsamındaki videolarda harcanamıyor. MCP'de de aynı kural geçerli.
    - **Pratik sonuç:** Teslim tarihli işte sınırsızı ana hat yapma. Taslak ve deneme için kullan, kesinleşen çekimleri kredili üret. Üretim takviminde tek iş ve saatlerce bekleme olasılığını hesaba kat.
  - **Higgsfield Genjutsu:** Hareket aktarımı aracı. Bir videonun hareketini koruyup kişiyi, mekânı ya da nesneyi değiştirir. Higgsfield MCP'de ayrı model kimlikleriyle çalışıyor: hareket için `hf_mult_motion_control`, öge değiştirme için `hf_mult_replace_object`. Daha ucuz bir "Lite" sürümü var. Birkaç kullanıcıya göre Genjutsu, Seedance 2.5 düzenleme modunun hazır bir iş akışı ve orijinal ses ile ağız hareketini koruyor. Bu, doğrulanmamış bir topluluk iddiası. Yeni bir video üreteceksen normal Seedance 2.5'i kullan.
  - **Diğer platformlar:** Atlas Cloud (Seedance 2.5 API'sini ilk sunanlardan), Replicate (saniye başına ücret; bir ölçümde video girdisi olmayan 5 sn'lik 720p klip yaklaşık 224 sn sürdü) ve kie.ai (kredi sistemi) Seedance 2.5 sunuyor. Kullanıcı paylaşımlarında Runway ve Luma'da da Seedance 2.5 kullanıldığı geçiyor, bu doğrulanamadı. Parametre adları, çözünürlük tavanı, ses ve referans desteği sitelere göre değişir. Başlamadan o sitenin belgesine bak.
  - **Dreamina:** "Extend" düğmesi yalnız 30 sn ve altındaki videolarda çıkıyor. İç içe uzatma ile en fazla 60 sn'ye ulaşılıyor. Ayrı bir "Long Video" modu tek seferde 30–180 sn üretiyor. Çıkışta Dreamina'da 720p sınırı vardı.
  - **Vidney (Flash):** Yalnız görsel referans var, video ve ses referansı yok.
  - **WaveSpeed:** "Seedance 2.5 Talking Avatar" adıyla ayrı bir uç nokta var: tek portre + ses kaydı → konuşan video, 480p/720p, sesin ilk 120 sn'si. ByteDance'in resmî duyurusunda bu ad bulunamadı. Bölüm 7.10, Plan E.
  - **Xiaoyunque (ByteDance'in kendi Çince ajan uygulaması):** "3D yönetmen masası" (beyaz model ile blocking), "bölüm yeniden çekim" (kare içinde alan seçip saniye saniye not) ve hazır karakter kütüphanesi sunuyor.
- **Başka bir platform:** Kullanıcıdan alan adlarını iste ya da ekran görüntüsünü yorumla. Kavramlar yukarıdaki tabloyla aynıdır.

---

# BÖLÜM 4: GÖREV TİPİ SEÇİMİ (karar ağacı)

```
Elinde düzenlenecek ya da devam ettirilecek bir VİDEO var mı?
├─ Evet, videonun içinde bir şeyi değiştireceğim
│     → DÜZENLEME (edit). Kaynak 4–30 sn, ideal ≤20 sn, mov.
├─ Evet, videonun öncesini ya da sonrasını üreteceğim
│     → UZATMA (extend), forward/backward, mov.
├─ İki videoyu birbirine bağlayacağım
│     → UZATMA, "seamlessly connect Video 1 and Video 2".
└─ Hayır
   ├─ İlk karenin (ve son karenin) BİREBİR aynı olması şart mı?
   │     → İLK KARE / İLK-SON KARE (first_frame/last_frame). Oran görselden gelir, başka referans eklenemez.
   ├─ Karakter, ürün, mekân, stil, hareket ya da ses referansım var mı?
   │     → REFERANSTAN VİDEO (omni reference)
   │        ├─ Storyboard'a BİREBİR uyulsun   → anahtar kare (keyframe) yöntemi
   │        ├─ Storyboard kaba bir rehber      → tek görselde çok panelli storyboard
   │        ├─ Hareket ya da kamera kopyalanacak → video referansı (3D kil model dahil)
   │        └─ Müzik, ses tınısı ya da ritim yönetsin → ses referansı (yalnız ses de olur)
   └─ Hiçbiri → METİNDEN VİDEO (T2V)
```

**Uzatma mı, parça parça üretip birleştirme mi? [RESMÎ]**
- **Uzatma:** tek mekânda süren diyalog, duygusal ilerleme, tek bir yol boyunca hareket. Kesintisiz tek plan hissi verir.
- **Ayrı klipler + kurgu:** olay dönüşleri, hızlı aksiyon, kovalamaca, dövüş, montaj. Ritim ve vuruş kontrolü sağlar.
- Gerçek projelerde ikisi birlikte kullanılır.

---

# BÖLÜM 5: REFERANS STRATEJİSİ

## 5.1 Numaralandırma kuralı [RESMÎ]
- Etiket = **tür + o tür içindeki sıra.** "Image 1", istekteki görsellerin birincisidir. "Video 1", videoların birincisidir. Görsel, video ve ses **ayrı ayrı** sayılır.
- Yazım biçimi: `@Image1`, `@Image 1`, `Image 1`, `<Image 1>` ya da `[Image 1]`. **Projede tek bir biçim seç ve hep onu kullan.** Bu rehber `@Image1`, `@Video1`, `@Audio1` biçimini kullanır.
- **Yükleme sırası = prompt'taki numara.** Doğru tarif yanlış numaraya bağlanırsa sonuç yine yanlış olur. Göndermeden önce sırayı kontrol et.
- **Karakterleri sahnede ilk görünme sırasına göre yükle** ve numaraları buna göre ver. Böylece karakter–referans karışması azalır **[RESMÎ]**.
- **En kritik kimlik referansını öne koy.** Kesin uyulması gereken dosya önce gelir **[RESMÎ, 2.0 rehberi]**.

## 5.2 Her referansa tek iş ver ve neyin kopyalanmayacağını yaz
Birkaç dosya yüklemek, modele hangisinin neyi kontrol ettiğini söylemez. Kalıp:

```
@Image1 controls only [identity / product design / wardrobe / location / style].
Do not copy [background / pose / lighting / camera angle / text] from @Image1.
@Video1 controls only [camera path / motion / performance / timing / effect].
Do not copy [the person / clothing / objects / setting] from @Video1.
@Audio1 controls only [voice timbre / music rhythm / ambience].
```

- Görsel referans **görünüşü** taşır. Video referans **hareketi, kamerayı ve zamanlamayı** taşır. **Aynı işi iki referansa verme.**
- Referans yeterince açıksa sahneyi yeniden tarif etme. "Video 1'deki hareketi ve kamerayı birebir takip et" demek yeterlidir **[RESMÎ]**.
- **Görselde zaten görünen şeyi uzun uzun anlatma.** Model onu ikinci bir eleman sanabilir. Hareketi, kamerayı ve değişeni yaz.
- **Korunma derecesini yaz:** "full-preserve face, hair and coat" (tam koru), "keep the jacket, hair may change" (kısmen koru), "loose style guide only" (gevşek rehber).
- **İsimleri görselin üstüne yazma.** Eşlemeyi prompt'ta yap. Görselin üstündeki "Ali" yazısı karakter karışmasına ya da kopyalanmasına yol açar **[RESMÎ]**.

## 5.3 Özne tanımlama [RESMÎ]
- **Kalıp:** `Define the [2–3 stable features] in @Image1 as [LABEL].` Örnek: `Define the woman in the red dress and straw hat in @Image1 as ZEYNEP.`
- Aynı özne birden fazla dosyadaysa: `@Image1 and @Image2 are ZEYNEP, one subject.`
- Ses de bağlanabilir: `Images 1-2 are CHARACTER 1 and correspond to Audio 1; Images 3-4 are CHARACTER 2 and correspond to Audio 2.`
- Etiketi bir kez tanımladıktan sonra **her geçtiği yerde aynı etiketi kullan.** Basit sahnede `ZEYNEP@Image1` biçimi de olur.
- Etiketler benzersiz olsun. "the man" gibi genel ifadeler iki erkek varsa karışır.

## 5.4 Önerilen sayılar [RESMÎ]

| Durum | En iyi sonuç | Denenebilir ama daha az stabil |
|---|---|---|
| Görsel ile özne referansı | 1–8 özne | 9–12 özne |
| Ses ya da video ile özne referansı | 1–5 özne | 6–10 özne |
| Özne için ses/video referans süresi | **5–10 sn** | Daha uzun |
| Çok panelli storyboard | ≤ 15 panel | 18+ panel: donuk kare, yanlış sıra |
| Düzenlenecek video süresi | ≤ 20 sn | 20–30 sn |
| Düzenlemede referans görsel | 1–5 | 6–8 |

- **Tavanı doldurma.** 30 görsel bir sınırdır, hedef değildir. Çok referans "ortalama yüz", stil çatışması ve karışıklık üretir **[RESMÎ + TOPLULUK]**.
- **Tipik iyi set (4–5 dosya):** 1–2 karakter görseli (yüz yakın plan + tam boy), 1 mekân görseli, 1 kamera/hareket videosu, 1 ses **[RESMÎ, 2.0 rehberi]**.
- Bir çekimde **2–3 kişiden fazlası** olmasın. Kalabalık figüranlar uzun klibin sonunda şekil değiştirir **[TOPLULUK]**.

## 5.5 Karakter referansı hazırlama
- **Yüz kayıyorsa:** ayrıca yalnız başı gösteren, nötr ifadeli, sade arka planlı **yakın plan yüz görseli** ekle. Prompt'ta şöyle yaz: `facial features from @Image1 (headshot), styling from @Image2 (full body)` **[RESMÎ]**.
- **Çoklu açı (turnaround):** 2.5'te 1–5 özne için tek görünümlü ve çok görünümlü görseller desteklenir. **5'ten fazla öznede tek görünüm kullan.** Açıları tek görselde birleştirmek yerine ayrı görsellere böl **[RESMÎ]**.
  - **[TOPLULUK]** Bazı ekipler tek görselde 4 panelli karakter sayfasıyla (ön, yan, arka, yüz yakın planı) iyi sonuç bildirdi. Yüz paneli ağız ve çene şeklini, yan ve arka paneller saç ve kıyafeti sabitliyor. Bir robot reklamında karakter sayfası ile mekânın 3/4 ve karşıdan görünüşü birlikte verilince karakter tutarlılığı "en kolay kısım" oldu. İkiz çıkarsa resmî yola (ayrı görseller) dön.
  - **[TOPLULUK]** Kısa bir film yalnız 3 referansla (iki karakter portresi, bir mekân) tutarlı kaldı. 50 referans tavanı bir hedef değildir.
- **İkiz (kopya karakter) çıkıyorsa:** çok açılı görsel yerine tek kişilik görsel kullan ve global kısıt cümlesini ekle (Bölüm 7.8).
- **Diş ve ağız yapısı [TOPLULUK]:** Konuşacak karakterin setine dişleri gösteren bir ifade (geniş gülümseme) ekle. Aksi hâlde model ilk replikte ağzı kendisi uydurur.
- **Sabit poz [TOPLULUK]:** Yürürken çekilmiş gibi duran kaynak görseller daha çok kayıyor. Referansları sabit pozlu üret.

- **[TOPLULUK, Reddit] Uygulayıcılardan paket düzeni:** Karakter sayfaları önce, mekân plakaları sonra yüklendi. Çekim yapılan her mekân yönü için ayrı bir plaka hazırlandı, böylece ters açılar tuttu. Her karakterin kelimesi kelimesine aynı kilitli metin tarifi her prompt'a yapıştırıldı. Çok görünümlü sayfalar kolaj ve çift yüz üretti, "bir kişi, bir açı, bir görsel" düzeni bunu çözdü. Her görsel prompt'ta "yalnız görünüş için, kadraj ve ışık için değil" diye etiketlendi.
- **[TOPLULUK, Reddit] Kareyi animasyondan önce denetle:** eller, kim nereye bakıyor ve kare hikâyede olanı gerçekten gösteriyor mu. Bir kareyi düzeltmek ~2 kredi, animasyonlu klibi düzeltmek bunun katları.

## 5.6 Görsel kalite tuzakları [RESMÎ]
- **Parmak izi ya da ayak izi benzeri doku:** Çok yüksek çözünürlüklü AI görseli referans verilince çim ve yaprak gibi yoğun dokularda çıkabiliyor. Görseli **çıktı çözünürlüğünü aşmayacak şekilde küçült.** Sorun 1080p'de 720p'den daha az görülüyor.
- **HTTP 400 "heic decode failed":** Standart dışı alt örneklemeli JPG dosyasıdır. Şu komutla düzelt: `ffmpeg -i girdi.jpg -pix_fmt yuvj420p duzeltilmis.jpg` ya da PNG'ye çevir.
- **Referansta yazı varsa** çıktıya da yazı ya da altyazı sızabilir. Önce görselden ya da videodan yazıyı temizle.
- İlk-son kare görevinde girdi görselini hedef piksel boyutuna (Bölüm 2.4) kırpmak kare atlamalarını önler **[RESMÎ, 2.0]**.

## 5.7 Video referansı
- Hareket, kamera, oyunculuk, efekt ve kurgu ritmi için kullanılır. Örnekler: dans koreografisi, karmaşık kamera hareketi, sayaç animasyonu.
- **Pratik yöntem [TOPLULUK]:** Zor bir hareketi paragraflarca anlatmak yerine **telefonla 5–10 saniyelik kaba bir çekim** yap ve video referansı olarak ver.
- **Efekt metinle tutmuyorsa** (ör. sayı sayaç animasyonu) o efektin örnek videosunu referans ver **[RESMÎ]**.
- **Altyazılı referans video** "altyazı olmasın" talimatını ezebilir. Altyazısız video kullan **[RESMÎ]**.
- **Referans videodaki kişi de kopyalanır [TOPLULUK].** Bir trend sitesi, referans moddaki 10 sn'lik klipteki kişinin yeni videoya taşındığını gördü. Hareket referansında **AI üretimi kişiler** ya da kil model kullan, başkasının videosunu kullanma.
- **Video referansının sesini kapat [TOPLULUK]:** `ffmpeg -i ref.mp4 -an -c:v copy ref_sessiz.mp4`. Yoksa eski konuşma yeni videoya sızabilir. (Ses taşıyıcı olarak kullandığın siyah video hariç, Bölüm 6.6.)
- **Evcil hayvanlar için ayrı prompt [TOPLULUK]:** İnsan hareketi referans verilince kediye kaşık tutan insan eli eklendi. Hayvanın nasıl tutacağını ayrıca yaz.
- **Kasıtlı başarısızlık zordur [TOPLULUK].** Model işi "başarılı" bitirmeye meyilli: suyu saksıya döker, topu bardağa atar. Iskalama, devrilme ya da beceriksizlik isteniyorsa, 3D araçlarla **kaba bir kil önizleme videosu** yapıp yalnız hareket ve kamera referansı olarak ver. Daha az ayrıntı daha iyi: bloklu geometri görsel stilini sızdırmıyor.
- **[TOPLULUK]** Referans videonun kamerası tam aktarılmayabilir. Bir testte model yalnız belirgin dönüş hareketini aldı, ritmi ve mekân değişimini almadı. Kritik kamera hareketini ayrıca metinle yaz.
- **3D kil model (white/clay model) videosu [RESMÎ]:**
  - Basit geometrik şekillerle kurulmuş kaba bir 3D sahne kamera, hareket ve blocking'i taşır.
  - Prompt'ta neyin alınacağını yaz: `Refer to the camera movement and motion in @Video1` (ışık da alınacaksa ekle).
  - Model–karakter eşlemesi kur: `Map the man in @Image1 to the red model in @Video1.`
  - Kaba model genelde ince modelden daha iyi çalışır. Görüntüde yörünge çizgisi, koordinat ekseni ya da kamera konisi olmasın.
  - Dreamina'nın Maya ve Blender için resmî bir eklentisi var. Kamera yolunu orada kurup beyaz model videosunu doğrudan Dreamina'ya gönderiyor. Kollu, kanatlı modellerde hareket dizisini eksiksiz yaz, yoksa katı kalıyor **[RESMÎ, Dreamina kılavuzu]**.

- **[TOPLULUK, Reddit] Videodaki kişiyi kendi karakterinle değiştirmek:** Düzenleme modu orijinal pikselleri korur, yüz çoğu zaman eski kalır. Referans modunu kullan ve rolleri yaz: `@Video1 is only the reference for motion, camera movement, framing and timing. The person in @Video1 is fully replaced by the character from @Image1. Nothing of the original person's face remains.` Karakter görselinde yüz paneli büyük olsun. Küçük yüzlü kolajlarda model saçı ve kıyafeti alıp kimliği almıyor. Referans videodaki kişi gerçek biriyse yüz kuralları (2.7) geçerlidir.

## 5.8 Storyboard ve anahtar kare [RESMÎ]
- **Çok panelli storyboard** (tek görselde birden fazla kare): yalnız kaba olay ve kurgu rehberidir. Kareler birebir uygulanmaz. Basit çizgi ya da çöp adam çizimleri kullan, üzerine yazı ekleme, ≤15 panel.
  - Prompt düzeni: (1) varlık eşlemesi, (2) bir cümlelik özet, (3) her panelin eylemini, kamerasını ve sesini anlat.
- **Anahtar kare yöntemi:** Storyboard'a birebir uyulması gerekiyorsa her kareyi **ayrı görsel** olarak sırayla yükle. Prompt'un ilk cümlesi şu olsun: `Use Images 1 to 6 in order as keyframes.`

## 5.9 İlk/son kare için iki yol [RESMÎ]
1. **Rol ile (`first_frame` / `last_frame`):** Birebir eşleşir, oran görselden alınır, başka referans eklenemez.
2. **Prompt ile (`reference_image` + "Image 3 is the first frame, Image 5 is the last frame"):** Diğer referanslarla birleşir, oranı sen seçersin, ama birebir eşleşme garanti değildir.
- İlk-son kare prompt'u iki durum arasındaki **geçişi** anlatmalıdır, durağan sahneyi değil. Örnek: "kapalı kutudan tamamen açılmış ürüne".

---

# BÖLÜM 6: SES (eksiksiz kılavuz)

## 6.1 Seedance sesi nasıl üretir
- Seedance 2.5 **ses ve görüntüyü birlikte** üretir: konuşma, ortam sesi, efekt (foley) ve müzik. `generate_audio: true` varsayılandır. Çıktı stereo **[RESMÎ]**.
- Ses istemiyorsan `generate_audio: false` kullan ya da prompt'a "No audio." yaz.
- **Ses referansı verdiysen ses üretimini kapatma.** Kapatırsan referans yok sayılır ve video sessiz gelir **[PLATFORM, ElevenLabs]**.

## 6.2 Ses işaretleri [RESMÎ]
Seedance 2.5 parantez türlerini sesin cinsini belirten etiket olarak okur:

| Tür | İşaret | Örnek |
|---|---|---|
| Müzik | `( )` | `(soft melancholic piano plays in the background)` |
| Ses efekti | `< >` | `<a door slams in the distance>` |
| Diyalog | `{ }` | `ZEYNEP says in Turkish: {Neden geç kaldın?}` |
| Ekrandaki altyazı | `【 】` | `【Bölüm 1: Gidiş】` (2.0 rehberinde `[ ]`) |

- Zorunlu değil, düz dil de çalışır. Ama işaretler bir diyaloğun altyazıya dönüşmesini ya da bir efektin yüksek sesle okunmasını engeller.
- Diyalog için çift tırnak da resmî olarak önerilir: `says: "…"`. **Projede tek biçim seç.**
- **Uyarı [TOPLULUK]:** "(no music)" yazma. `( )` müzik kanalı olarak okunduğu için müzik komutu sanılabilir. Yasağı düz metinle yaz: `No music. No BGM.`
- **Tırnak ve süslü parantezi yalnız söylenecek sözler için kullan.** Eylem tarifinde tırnak içinde yazılan her şey seslendirilebilir. Örnek: `bakışıyla "sen de mi?" diyor` yazılırsa bu cümle söylenir. Bakışı davranışla anlat.

## 6.3 Ses referansı türleri

| Tür | Ne işe yarar | Prompt kalıbı |
|---|---|---|
| **Ses tınısı (voice timbre)** | Karakterin sesinin rengi, aksanı, tonu | `ZEYNEP says: {…} (voice timbre follows @Audio1)` |
| **Müzik ve ritim** | Kesmeler vuruşa oturur, sahnenin enerjisi müziği izler | `Cuts and motion follow the beats of @Audio1.` |
| **Ortam sesi (ambiyans)** | Mekânın ses dokusu | `Ambient sound bed follows @Audio1.` |
| **Ses efekti** | Belirli bir efektin karakteri | `The impact sound follows @Audio2 at 6s.` |
| **Ses içeriği zamanlaması** | Bir sesin ne zaman duyulacağı | `At 4s, @Audio2 is heard.` |

**Resmî kalıplar [RESMÎ, 2.0/2.5]:**
- Tını: `"Character" says: "lines", voice timbre references Audio n.`
- İçerik: `ideal appearance timing + Audio n`
- Arka plan müziği: `use Audio 1 as the background music throughout`

## 6.4 Yalnız ses ile üretim (2.5'e özgü) [RESMÎ]
- Seedance 2.5, **hiç görsel ya da video vermeden** yalnız ses referansıyla video üretebilir. Seedance 2.0'da bu yoktu.
- Kullanım alanları: önce müziği hazırlanmış klipler, ritme göre kurgulanan mood filmleri, ses kuşağından doğan sahneler.
- **Her ses katmanına ayrı görev ver.** Resmî örnekte iki ses kullanıldı: kulis ambiyansı "temel katman", müzik "duygusal vurgu" olarak tanımlandı.
- Görsel tarafı metinle anlat: karakterler, mekân, stil, çekimler.

## 6.5 Ses dosyasını hazırlama

| Konu | Kural |
|---|---|
| Biçim | **WAV** (tercihen) ya da yüksek bit hızlı MP3 **[RESMÎ: wav, mp3]** |
| Süre | Tek dosya 2–30 sn, toplam ≤ 30 sn **[RESMÎ]**. Özne sesi için **5–10 sn ideal** **[RESMÎ]**. 2 sn'ye yakın klip çok az bilgi taşır, tam 30 sn'lik klip önemli özellikleri seyreltir. |
| Boyut | ≤ 15 MB **[RESMÎ]** |
| Örnekleme | 44,1 ya da 48 kHz |
| Kanal | Tek konuşmacı için mono |
| Seviye | Tepe noktası -6 ile -3 dBFS arası. Kırpılma (clipping) olmasın. |
| Temizlik | **Kuru ses:** yankısız, müziksiz, gürültüsüz. Baştaki ve sondaki uzun sessizliği kes. |
| Katmanlar | Konuşma, müzik, ambiyans ve efekti **ayrı dosyalar** olarak ver ve her birine ayrı görev yaz. |
| Kesit | Bütün şarkı yerine **ihtiyacın olan bölümü** kes. |

## 6.6 Önemli gerçek: ses referansı bir kayıt değil, bir tariftir
- Resmî belgeler sesi **videoyu yönlendiren bir referans** olarak tanımlar. Resmî rehber ses referansından "Audio 1'deki tını" diye söz eder. Yani ses dosyası zaman çizelgesine olduğu gibi konmaz. Model onu dinleyip **yeniden üretir.**
- **Topluluk testleri [TOPLULUK]:**
  - Bir şarkı testinde kayıt 6 kez ses referansı olarak verildi. 6'sında da model **yeni bir melodi ve yeni bir zamanlama** üretti. Sözleri prompt'a yazmak ya da sesi tam 10 sn'ye kırpmak sonucu değiştirmedi.
  - Başka bir ekipte aynı ses referansı, **yakın planda ve az hareketli** bir konuşma anında 3 denemenin 3'ünde neredeyse birebir çıktı. **Geniş ve hareketli** bir sahnede (rüzgâr, motor sesi) 3 denemenin 3'ünde yeniden yazıldı.
  - Bir film ekibinin kör testinde Seedance'in ses referansı, seyircinin tanıdığı bir sesi **yeterince yakın** taşımadı. Ses daha "yumuşak, başka biri" gibi geldi.
- **Sonuç:** Ses referansı tınıyı, tempoyu ve duyguyu taşır. **Kelimeler ve zamanlama birebir garanti değildir.** Sahne ne kadar sakin ve yakın plansa ses o kadar sadık kalır.

### Birebir kayda dudak senkronu: siyah video taşıyıcı [TOPLULUK]
İki bağımsız uygulayıcı aynı sonucu bildirdi: Kayıt **ses dosyası olarak değil, siyah ekranlı bir videonun ses izi olarak** verilince senkron tutuyor. Bir testte 6 ses-yuvası denemesi başarısız oldu, siyah video ilk denemede tuttu. Sonraki projede yöntem yine ilk denemede çalıştı.

1. **Siyah videoyu hazırla.** Ses tam saniye uzunluğunda olsun (örnekte 10 sn):
   ```
   ffmpeg -f lavfi -i color=c=black:s=1280x720:r=24 -i replik.wav -t 10 -c:v libx264 -pix_fmt yuv420p -c:a aac -b:a 192k siyah_tasiyici.mp4
   ```
   Video referansı kuralları geçerlidir: 2–30 sn, toplam ≤ 30 sn, mp4 ya da mov, 24–60 fps. Siyah video yüz içermez, yüz kontrolüne takılmaz.
2. **Prompt'ta videoyu yalnız ses için bağla:**
   ```
   @Video1 is the soundtrack: a black-screen video that carries the audio. Use it for the sound only, never for its picture, and keep the original audio from @Video1 unchanged. ZEYNEP speaks in exact sync with the audio in @Video1.
   ```
3. **Kaydın zaman çizelgesini yaz, yalnız sözleri değil.** İlk kelimeden önce ne oluyor, her replik, her duraklama ve süresi, son kelimeden sonra ne oluyor:
   ```
   She looks down for a second and a half, lifts her eyes to the lens and says {first line}, a one-second pause with her mouth closed and a small nod, then {second line}, then her mouth stays closed until the end.
   ```
   Sessizlik talimatı, içinde geçtiği cümlenin tamamına uygulanır. Replikleri ve duraklamaları tek bir pasajda tut, jestleri ayrı cümlelere yaz.
4. **Süreyi tam saniyede eşitle.** Sesi tam saniyeye kırp ve üretim süresini aynı sayı yap. Arta kalan boşluğu model kendi müziğiyle doldurur.
5. **Ağız ilk kareden okunur olsun:** orta ya da yakın plan, önden ya da 3/4 açı. Kamera geniş başlayacaksa ilk replik push-in'i beklesin.
6. **Bir konuşma ya da şarkı performansını asla uzatma (extend).** Uzatma, sınırdan itibaren yeni bir şarkı ya da konuşma uydurur. Uzun kayıtları 10–12 sn'lik parçalara böl, her parçayı ayrı üret, kurguda birleştir.
7. **Kurguda orijinal kaydı alta koy.** Çıktıdaki ses yine üretilmiş sestir. Yöntem ağzı ve zamanlamayı düzeltir, miksajı değil.

**Daha basit deneme:** Sahne yakın plan ve sakinse aynı WAV'ı önce `@Audio1` olarak dene. Bu bazen yeterli oluyor. Melodi, kelime ya da zamanlama değişirse siyah video taşıyıcıya geç.

### Ses referansında sahneleme kuralı [TOPLULUK]
- **Her konuşma anını yakın plan yap.** Kaos (kovalamaca, rüzgâr, motor) konuşma anlarının **arasında** olsun, sırasında değil.
- **Önce sesi kaydet, sonra çekimleri seslere göre planla.** Bir uygulayıcı replikleri telefonla, dışarıda, her biri için üç kez kaydetti. Çekim listesini bu kayıtların süresine göre kurdu. Tek üretimde iki replik de kelimesi kelimesine tuttu. Sonda hiç dudak senkronu aracı gerekmedi.
- Konuşma anına sesin yakınlığını da yaz: `his voice close and clean, the ambience falls away`.

### Karakter sesini tutarlı tutmanın üç yolu [TOPLULUK]
| Yol | Nasıl | Ne zaman |
|---|---|---|
| **1. Sesi Seedance'e ürettir** | Seedance'te 6–10 sn'lik bir konuşma klibi üret. Sesi ayır ve sonraki tüm çekimlerde ses referansı yap. Model, kendi ses bankasından gelen bir sesi daha iyi tutuyor. | Varsayılan yol |
| **2. Gerçek ses, siyah video** | Gerçek sesi siyah video taşıyıcıyla ver. 6 sn yerine **~30 sn** materyal ver ki tonlamayı öğrensin (bu, video referansı kotasının tamamını kaplar). Sık bozulan kelimeleri ve tüm sesleri içeren bir cümleyi kayda ekle. Kayıtta hiç geçmeyen bir kelime genel bir aksanla okunur. | Belirli, gerçek bir ses gerekiyorsa (kişinin izniyle) |
| **3. Sonradan dudak senkronu** | Videoyu üret, gerçek sesi kurguda koy, ağzı bir lip-sync aracıyla yeniden eşle (sync.so, Higgsfield'da Sync Lipsync 3 vb.). Renk düzeltmesini senkrondan **önce** yap, yoksa ekleme yerleri belli olur. | Uzun anlatım, uzun diyalog, sesin birebir korunması şart |

- Hangi yolu seçersen seç, **aksanı her çekimde aynı kelimelerle yaz** (Bölüm 6.7, madde 12).
- **Duygusal doruk anlarında** (bağırma, yas, panik) Seedance'in kendi sesini koru. Bir film ekibinin karşılaştırmasında sonradan ses dönüştürme bu anları zayıflattı.

## 6.7 Diyalog ve dudak senkronu kuralları
1. **Bir klipte tek konuşmacı, kısa replik** en güvenlisidir. Birden fazla konuşmacı varsa her repliğin kime ait olduğunu açıkça yaz. Konuşmayan kişi için "his lips stay closed" ekle.
2. **Konuşan yüz görünür ve büyük olsun.** Orta yakın plan, sabit ya da çok yavaş kamera, yüz kameraya dönük, ağız önünde el yok.
3. **Repliği süreye uydur:** saniyede yaklaşık **2–2,5 kelime.** Türkçe kelimeler uzun olduğu için alt sınıra yakın kal. Sıkıştırılan replik hızlanır ve senkron bozulur.
4. **Konuşmanın öncesini ve sonrasını da blokla [fal]:** "0–3 sn konuşur, 3–6 sn susar ve kapağı çevirir, 6–9 sn…". Böylece model konuşmanın üstüne fazladan eylem yığmaz.
5. **Duyguyu bir kez yaz.** Farklı repliklere farklı duygu gerekiyorsa şu biçimi kullan **[RESMÎ]**: `ZEYNEP's line (voice trembling): {…}` Repliğin kelimelerini prompt'ta tekrarlamak ya da tek tek kelimelere tavır eklemek **altyazı üretimini tetikler.**
6. **Dili repliğin önüne yaz [RESMÎ]:** `ZEYNEP speaks Turkish, quietly: {…}`. Aksan için daha belirgin yaz: `natural Istanbul Turkish` gibi. "Authentic Los Angeles English" belirli bir tonlama verir, düz "English" nötr okuma verir.
7. **Bir klipte tek dil kullan.** Özel isimler dışında diller karışmasın **[RESMÎ]**.
8. **Sayıları ve kısaltmaları yazıyla yaz.** Noktalama ritmi belirler: virgül duraklatır, nokta bitirir.
9. **Ses tınısı tutmuyorsa** sesi kelimelerle de tarif et **[RESMÎ]**: `Use the low, thick, warm, slightly grainy middle-aged male voice of @Audio1 to say …`. Repliğin üslubunu referans sesin üslubuna yakın tut.
10. **Dudak senkronunu bozan durumlar:** uzun cümle, küçük ya da dönen yüz, ağzı kapatan el, iki kişinin aynı anda konuşması, aynı anda çok eylem ve kamera hareketi, arkada yüksek müzik.
11. **İç ses (voice-over):** `ZEYNEP (V.O.) says: {…}` ve "her lips stay closed".
12. **Aksanı her konuşmacı için, her çekimde aynı kelimelerle kilitle [TOPLULUK].** Ses referansı tınıyı sabitler, **aksanı sabitlemez.** Model kendinden emin ya da dramatik repliklerde İngiliz aksanına kayıyor. Bir ekipte üç kişilik bir çekimin iki denemesinde her seferinde farklı bir karakter İngiliz aksanına kaydı. Kilit örneği: `relaxed modern AMERICAN accent, never British`. Bir testte "American English" yazmak İngiliz tonuna itti, yalnız "American" düzeltti.
13. **Model sesi görselden tahmin eder [TOPLULUK].** Ses referansı yoksa model, karakterin görünüşüne göre bir ses ve aksan "seçer". Sesi kelimelerle tarif et ya da referans ver.
14. **Birden fazla konuşmacıda her birine ayrı ses referansı ver ve sırayla eşle [TOPLULUK]:** `his voice matching the FIRST audio reference … her voice matching the SECOND audio reference`. Resmî kalıp (`voice timbre references Audio n`) ile aynı mantık.
15. **Dinleyen kişiye tepki ver [TOPLULUK]:** ağzı kapalı, tek küçük tepki, gözleri konuşanda.
16. **İfadenin ne kadar süreceğini yaz [TOPLULUK].** Yüzler yaklaşık 4 sn içinde nötre döner: `keeps the grin from the first frame to the last`. Ruh hâli kelimeleri modelin varsayılan ciddi yüzüne yenilir, **davranışı** yaz (`both are laughing`).
17. **Oyunculuk talimatını sıfatla değil, durumla yaz [TOPLULUK]:** "sakin" yerine `(she has just noticed her department's name is missing from the report)`.
18. **Seedance'in tipik diyalog hatası EKLEMEDİR [TOPLULUK]:** uydurma giriş sözleri, iki kez söylenen cümleler, eklenmiş hitaplar. Kontrolü iki yönlü yap (Bölüm 6.12).
19. **Zor isimleri prompt'un her yerinde fonetik yaz [TOPLULUK].** Aksiyon metnindeki isim de konuşmaya sızar. Bir örnekte "Tk" kısaltması "tea cake" diye okundu.
20. **Klip başına 3–5 kelime kuralı kaynaktan kaynağa değişir.** Bir uygulayıcı 5 kelimeden uzun replikte senkronun bozulduğunu, başkaları saniyede 2–3 kelimenin çalıştığını yazdı. Önce 5–8 sn'lik, tek konuşmacılı, kesmesiz bir klipte kendi dilinle test et.

## 6.8 Müziği gerçekten kapatmak [RESMÎ]
"No BGM" yazmak bazen yetmez. Model bazı efektleri müziğe çevirebilir. Prompt'un **başına** şu politikayı koy ve **sonunda tekrarla**:

```
Audio policy (applies to all shots): The soundtrack contains only the specified spoken dialogue plus [ambience] at a low, constant level. Absolute silence otherwise. No music, BGM, score, instrumental, melody, soundtrack, synth, ambient pad, drone, swelling tone, crescendo, musical build, or stinger at any moment.
```

Yine de müzik gelirse kurguda vokal ayırma (stem separation) ile müziği temizle. Bu yöntem efektleri de götürür.

**[TOPLULUK, Reddit] "Yalnız izinli sesler" listesi.** Bir uygulayıcı sesi videoyla birlikte ürettiriyor, çünkü ayak sesi, çarpma ve ağız hareketi böylece tam karesine oturuyor. Her sesi adıyla sayıp listeyi kapatıyor. Müzik yalnız kurguda ekleniyor:

```
Allowed sounds only: [ambience of the place: room tone / street / wind]; [footsteps on the right floor: wood / wet asphalt / snow]; [fabric movement]; [one small real-world sound in the background]; [the dialogue line and the moment it is spoken]. No other sounds occur: no music, no soundtrack. Audio plays at normal real-time speed.
```
Sessiz sahnede sessizlik de bir sestir: sakin bir oda sakin duyulmalı. Ambiyans ince çıkarsa kurguda gerçek bir oda tonu ekle.

## 6.9 Ses sorunları [RESMÎ]
- **Kabarcık, yankı ya da ıslık gibi dalgalı ses bozulmaları:** Prompt'tan su, dalga ve yankı ile ilgili ifadeleri çıkar.
- **Videonun sonunda tık ya da kesilme sesi** (özellikle anlatımlı videolarda): Yeniden üret ya da kurguda son 0,3–0,5 sn'ye ses azaltma (fade-out) uygula.
- **Telaffuz hatası:** Sık bozulan bir isim için fonetik yazım dene. Ama bu cümlenin ritmini bozabilir, yalnız gerekiyorsa kullan.
- **Uzatmada ses seviyesi farkı:** Seedance 2.5 çıktısını uzatınca fark daha az oluyor. Kurguda ses seviyesini eşitle.

## 6.10 Mevcut bir videonun sesini düzenleme (edit) [RESMÎ]
- Ekle, değiştir, sil: vokal, müzik, efekt. Örnekler:
  - `Remove the background music from @Video1. Keep the dialogue and sound effects unchanged.`
  - `Keep the picture and camera work of @Video1 unchanged; replace the background music with @Audio1.`
  - `Only edit the man's dialogue in @Video1: change it to {Don't come over here}, with an American English accent. Keep everything else unchanged.`
- **Dublaj veya çeviri** (desteklenen dillere): Tüm replikleri zaman çizelgesiyle ver, "kaynak dilde hiçbir söz kalmasın, altyazı olmasın, dudaklar kelime kelime eşleşsin" kabul ölçütlerini yaz (şablon T9).
- **[TOPLULUK] Tek kelime bozuksa klibi baştan üretme:**
  1. Bozuk kelimeyi aynı sesle yeniden söylet (Higgsfield'da Seed Audio, ElevenLabs vb.) ve kurguda değiştir.
  2. Yüz görünüyorsa ağzı bir lip-sync modeliyle yeniden eşle.
  Bir yapımcıda bu, klibi yeniden üretmenin yaklaşık sekizde biri kadar tuttu.
- **[TOPLULUK] Yalnız görüntü yanlışsa iyi sesi koru:** Eski çekimin sesini yeni görüntüye taşı ya da `edit` ile yalnız görüntüyü değiştir.

## 6.11 Şarkı söyletme ve müzik klibi [TOPLULUK]
- **Tam miksi değil, yalnız vokali ver.** Davul ve bas çalarken model bunu şarkı sanıp ağız uydurur, enstrümantal arada da ağız oynar. Vokali ayır (DaVinci Resolve → Fairlight → "Voice Isolation" ya da bir stem ayırma aracı). Tam miksi kurgu için sakla.
- **Kelime kelime milisaniye zamanları yazma.** Ses dosyası zaten eksiksiz bir saattir. İkinci bir saat eklemek (`force (0.32–0.74s)` gibi) iki saati yarıştırır, model ikisinin ortasını bulur. Sözleri de tekrar yazma. Prompt'a ses, kimlik, çerçeve ve tam saniyelik vuruşlar girer.
- Bu yöntemde vokal `@Audio1` olarak verildi ve çalıştı. Senin denemende melodi yeniden yazılırsa siyah video taşıyıcıya geç (Bölüm 6.6).
- **Klibi tek üretimde yapma.** 2–3 sn'lik çekimler planla, her çekime tek iş ver:
  - **Ağzın göründüğü çekimler:** sabit orta yakın plan, baş sabit, arkada kimse yok, eller aşağıda.
  - **Enerji çekimleri** (yürüyüş, kalabalık, alçak açı): ağız görünmesin (arkadan, yandan, çene altından). Kamera serbest.
- **Vokali çekim uzunluğunda parçalara böl.** Kelime ortasından değil, vuruştan kes. Her parça o çekimin `@Audio1`'i olur ve çekimin süresini belirler.
- **Kurguda modelin seslerini sustur,** orijinal masterı alta koy. Kesmeleri ana vuruşa denk getir. Kelime ortasındaki kesme, ağız doğru olsa bile hata gibi görünür.
- **Enstrümantal arada** `her lips close and stay closed` yaz. **Uzun tutulan notada** `her mouth stays open in one wide shape instead of flapping`.
- **Şarkı için negatif satır:** `mouth moving during the instrumental break, chewing motion, flapping lips on held notes, invented lyrics, added music, background characters singing along, anyone but the lead singing`.
- **Gerçek şarkı sözü kullanma.** Telifli, model de zaten doğru söyleyemiyor. Kendi sözünü yaz.
- Bir şarkı bozuk çıkarsa yalnız o 2 sn'lik çekimi yeniden üretirsin, bütün klibi değil.

- **[TOPLULUK, Reddit] Şarkının sonuna doğru senkron kayıyorsa:** üretilen kliplerle kurgu zaman çizelgesinin kare hızını eşitle (24 ile 30 karışmasın). Tek bir dudak senkronlu çekimi uzun tutma. Vokali 3–5 sn'lik cümlelere böl, araya dudağın görünmediği çekimler (geniş plan, mekân, tepki) koy ve her vokal girişinde senkronu yeniden yakala. Bir yapımcı her çekim için vokal izinin ilgili parçasını kesip referans olarak verdi.

## 6.12 Diyalog kalite kontrolü [TOPLULUK]
1. **Her klibi Whisper ile metne dök ve senaryoyla iki yönlü karşılaştır:** eksik kelimeler **ve** senaryoda olmayan fazladan kelimeler. Tek yönlü kontrol, uydurma bir satırı %100 geçer sayabilir. Bir film bu yüzden anlamsız bir replikle yayımlandı.
2. **Önce sessiz bölümleri at** (yaklaşık −45 dBFS altı). Whisper sessizliğin üstüne kelime uydurur ("izlediğiniz için teşekkürler" gibi). `condition_on_previous_text=False` kullan. Sesin olup olmadığını transkriptle değil, ses seviyesiyle anla.
3. **İki model karşılaştırması:** Whisper `small` ve `medium` aynı yerde farklı kelime veriyorsa o noktada ses bozulmuştur. Yazar senaryoyu bildiği için kulakla bunu kaçırır.
4. **Transkriptin yakalayamadıkları:** yanlış kişinin konuşması ve bozuk özel isimler. Bunlar için izle.
5. **Dudakları kontrol et:** m, b ve p'de dudaklar kapanıyor mu? f ve v'de üst dişler alt dudağa değiyor mu? Ağız son hecede bitiyor mu? Bir kez sesli, bir kez sessiz, bir kez yarım hızda izle. İlk yarısı doğru olup sona doğru kayan klipleri ara.
6. **Belirtiye göre düzelt:**
   - Ağız geç başlıyor → sesteki baştaki sessizliği kes.
   - Ağız giderek kayıyor → cümleyi kısalt.
   - Ağız genel ve belirsiz → yüzü büyüt.
   - Yanlış kişi konuşuyor → fazla yüzleri çıkar ya da konuşmacıyı açıkça etiketle.
   - Her denemede tek değişken değiştir: ses, kaynak kare **ya da** prompt.

## 6.13 Kurguda ses [TOPLULUK]
- **Seviyeleri LUFS ile ayarla.** Müzik diyalogdan yaklaşık 15 dB, ambiyans yaklaşık 16 dB aşağıda olsun. Diyalog sırasında müzik ve ambiyans grubunu sidechain kompresörle kıs. Bu, müziğin replikleri boğmasına karşı en etkili çözüm.
- **Karakterlerin seviyelerini ayrı ölç.** TTS sesleri çok farklı seviyelerde gelir.
- **Birleştirmeden önce tüm parçaların sesini aynı biçime getir:** aynı örnekleme hızı, aynı kanal sayısı, video uzunluğuna eşit ses. Mono bir dizide tek bir stereo parça, filmin geri kalanını yarım hızda çaldırabilir. Seedance çıktısı stereodur, TTS dosyaları çoğu zaman mono. Bitmiş dosyada senkronu üç noktada kontrol et.
- **Ortam sesi sabit, sessiz ve koyu olsun.** Tıkırtı, damla ve cıvıltı en çok dikkat dağıtan sesler, üreticiler bunları istenmeden ekliyor.
- Bir test ekibine göre en kullanışlı yerel ses **ortam ve mekanik efektler** oldu. Müzik ve diyaloğu sonradan kontrol etmek daha kolaydı.
- **[TOPLULUK, Reddit] Sessiz klibe sonradan ses tasarımı:** Higgsfield'da Seed Audio 1.5 ile klibin üzerine zaman kodlu tek bir ses prompt'u yazılabiliyor. Her olayı kesmeye göre saniyesiyle yaz (`0:03 rusted door groans`, `0:07 radio crackles`). Bir kullanıcı bununla Seedance'in yerel sesinden daha dolu foley elde etti. Bazı yapımcılar yerel sesi hiç kullanmıyor, efektleri kendileri kaydedip kurguda katmanlıyor.

---

# BÖLÜM 7: PROMPT YAZIMI

## 7.1 Temel formül [RESMÎ]
**Özne + eylem/olay + sahne ve ortam + görsel stil + kamera hareketi/çekim geçişleri + ses.** Gereksiz kısımlar atlanabilir.

Gelişmiş formül [RESMÎ, 2.0]: **net özne + eylem detayı + sahne/ortam + ışık ve renk + kamera + görsel stil + görüntü kalitesi + kısıtlar.**

Seedance metni iki katmana ayırır: **uzamsal katman** (karede ne var) ve **zamansal katman** (zamanla ne değişiyor). İyi prompt bir "metin yazarlığı" değil, **mühendislik talimatıdır.**

## 7.2 Uzunluk
- Resmî öneri: **en fazla yaklaşık 1000 İngilizce kelime** (ya da 500 Çince karakter). Fazlası bilgiyi dağıtır ve model ayrıntıları atlar **[RESMÎ]**.
- Pratik ölçü: tek çekim 40–120 kelime. 15 sn ve 3–4 çekim 150–350 kelime. 30 sn ve çok çekim 300–700 kelime.
- **Senaryonun tamamını prompt diye yapıştırma.** Sadece görünür ve duyulur olanı yaz.
- **İlk 20–30 kelime en ağırlıklıdır [TOPLULUK].** Özne ve ana olayla başla.

## 7.3 ANA ŞABLON (etiketli bölümler)
Etiketli bölümler, tek paragraf hâlindeki tariften daha iyi sonuç verir **[PLATFORM, Higgsfield testleri]**. Her seferinde bütün bölümleri doldurmak gerekmez. Sorun çözen bölümleri tut, gerisini sil. **GLOBAL STYLE, zaman çizelgesi ve AUDIO her zaman kalsın.**

```
FORMAT: [duration]-second, [aspect ratio], [single continuous take / N shots with hard cuts], natural real-time speed.

GLOBAL STYLE: [genre], [look: photoreal live-action / 2D anime / 3D animation …], [film stock or camera], [color grade], [texture: unretouched skin, visible pores, fine film grain]. Natural, understated acting, no exaggerated expressions. No subtitles, no on-screen text, no logos, no watermark.

SCENE: [one-line logline: who, where, what happens, mood].

REFERENCES:
@Image1 controls only [X]. Do not copy [Y] from @Image1.
@Image2 … / @Video1 … / @Audio1 …

CHARACTERS: [LABEL]: [2–3 stable features if no reference covers it]. Only these people exist in the video.

LOCATION: [space, key props and their positions].

FIRST FRAME AND BLOCKING: [who is where, facing which way, what is in whose hand]. [LABEL A] always screen-left, [LABEL B] screen-right; they never swap sides. [Prop state lock].

TIMELINE:
0-4s: Shot 1, [shot size], [one camera move], eye level: [one action]. Hard cut.
4-9s: Shot 2, …: [action]. [LABEL] speaks [language], [delivery]: {line}. Hard cut.
9-12s: Shot 3, …: [action and settling state].

LIGHTING: [motivated source, direction, color temperature]. Same lighting in every shot.

AUDIO: [ambience], <specific sound effects tied to actions>, (music or NO music). [Dialogue rule: "That is the only spoken line."]

ENDING STATE: [exact final positions of people, objects and camera].

CONSTRAINTS: Single continuous take inside each shot, no extra cuts. No duplicate characters. Normal human eyes. [Other negatives].
```

## 7.4 Zaman çizelgesi [RESMÎ + TOPLULUK]
- Seedance 2.5 **tam saniyelik zaman damgalarını** destekler. 2.0 desteklemiyordu.
- Biçimler: `0-3s … 3-7s … 7-15s`, `[1s-4s] … [4s-8s]`, belirli an ("at the 5-second mark …"), göreli zaman ("after 3 seconds …", "the frame freezes for 1 second").
- **Boşluk bırakma.** "0–3 sn … 5–6 sn" gibi atlamalar olmasın.
- **Yoğunluğu ayarla.** Bir aralığa çok az olay yazarsan model doğaçlama yapar. Çok fazla yazarsan fazladan kesme ve atlanmış olaylar çıkar. Kabaca **her 3–5 sn'ye bir vuruş** yaz.
- **30 sn bir süre sınırıdır, olay sayısını artırmaz.** Tek bir küçük hareketi 30 sn'ye yayarsan bekleme, tekrar ya da ağır çekim çıkar **[fal]**.
- Zaman damgaları **kare hassasiyetinde değildir.** Kesin zamanlamayı kurguda yap.
- "Saniyede üç kez başını salla" gibi yüksek frekanslı hareketleri zamanla kontrol etmeye çalışma.
- **Kesmeleri açıkça yaz: `Hard cut.`** Yazılmazsa iki mekân birbirine eriyebilir.
- Geçiş efekti istiyorsan zamanını ve biçimini yaz: `At the 5-second mark, a quick left wipe combined with a natural dissolve.`

## 7.5 Kamera dili [RESMÎ]
- Standart terimleri doğrudan yaz:
  - **Plan boyu:** extreme wide, wide, medium, medium close-up, close-up
  - **Kamera hareketi:** push in, pull out, pan, track, follow, orbit, tilt up, handheld
  - **Açı:** low angle, overhead, first-person
  - **Teknik:** one-shot/long take, dolly zoom, aerial, FPV, bullet time, speed ramp
- Çok özel bir terimi **terim + açıklama** olarak yaz: `Rack focus: the focus shifts smoothly from the foreground trees to the character in the background.`
- **Çekim başına tek kamera hareketi.** Push, pan ve orbit'i aynı anda isteme. Görüntü kararsızlaşır **[RESMÎ]**.
- **Kameraya kadraj içinde bir konum ver [fal]:** "kırmızı formalı oyuncu kadrajın sol üçte birinde kalır. Kamera, pas ellerinden tamamen çıkmadan sağa dönmez."
- **Göz hizasına yakın kal [TOPLULUK].** Uç alt ve üst açılarda yüz kayar, çünkü referanslar genelde göz hizasındadır.

## 7.6 Eylem, fizik ve duygu
- **Eylemleri gövde parçasına indir ve dozunu yaz [RESMÎ]:** "slowly raises her right hand", "slightly lowers his head". Hızı, genliği ve kuvveti belirt.
- **Yavaş, yumuşak ve sürekli hareket tercih et [RESMÎ].** Koşma, büyük sıçrama ve sert dönüş bozulmaya açıktır. Hızlı hareketi kamera ve kesmeyle **ima et**. "fast" ve "quickly" bulanık ve çarpık hareket üretir **[TOPLULUK]**.
- **Hareketler arası geçişi yaz [RESMÎ]:** "using the momentum of the turn, she naturally raises her hand".
- **Neden önce, tepki sonra [fal]:** temas → ortaya çıkan hareket → ses → tepki. Örnek: "tepsinin kenarı kupanın kulpuna değer. Kupa ancak temastan sonra devrilir. Müşteri sesi duyar, aşağı bakar."
- **Fiziksel hareketi temas noktalarına böl [fal]:** yaklaşma, temas, kuvvet aktarımı, toparlanma. Hareketin nasıl **bittiğini** de yaz.
- **Akışkanlar, kumaş, saç ve duman [fal]:** kuvvetin yönünü ve hareket bittikten sonra kalan durumu yaz. "Realistic physics" yazmak bu bilgiyi vermez.
- **Gizlenen nesne sürekliliği [fal]:** Bir şey bir kolonun arkasında kaybolacaksa ne kadar süre gizli kalacağını ve döndüğünde neyin aynı kalacağını tekrar yaz.
- **El ve nesne etkileşimi zayıftır [TOPLULUK].** Uzanmayı göster, kes, sonraki çekimde nesne zaten elde olsun. Daha iyisi nesneyi baştan yerine koy.
- **Duyguyu fiziksel yaz [RESMÎ]:**

| Duygu | Yazılacak fiziksel ifade |
|---|---|
| Üzüntü | lowers her head, shoulders tremble slightly, eyes redden, fingers clutch the hem of her sleeve, tears well but do not fall |
| Sevinç | corners of the mouth rise, brows relax, steps become light |
| Gerginlik | checks the watch repeatedly, fingers tap the table, breath quickens, eyes dart away |
| Öfke | fists clenched, jaw tense, chest heaving, speaks through gritted teeth |
| Rahatlama | lets out a long breath, shoulders drop, a faint smile appears |

- **Aşırı duygu kelimelerinden kaçın:** "fanatical", "extremely shocked" gibi ifadeler gözlerin parlamasına yol açabilir. "amazed" gibi nötr kelime kullan **[RESMÎ]**.
- **Gizli yeniden tasarım kelimeleri [TOPLULUK]:** "becomes heroic", "more cinematic", "transforms", "ages" yüzü, kıyafeti ve yaşı değiştirmeye davet eder. Bilerek istemiyorsan kullanma.
- **Eylemleri genel yaz, öne çıkanları ayrıntılı [RESMÎ]:** "birkaç set diz çekme ve takla atıyor" yeterli. Yalnız akılda kalacak birkaç hareketi detaylandır, aynı hareketi tekrarlama.

## 7.7 Süreklilik kilitleri [TOPLULUK]
- **Sağ-sol kilidi:** `CHARACTER A always screen-left. They never swap sides.`
- **Prop durumu kilidi:** `The letter stays folded on the table the whole time.`
- **Işık kilidi:** Mekân başına tek bir ışık tarifi yaz ve her prompt'a aynen yapıştır. `Same lighting in every shot.`
- **Kıyafet kilidi:** Her klipte aynı kıyafet cümlesini kullan.
- **Abartılı mimiğe ve fazladan kesmeye karşı:** `Natural, understated acting, no exaggerated expressions.` ve `Single continuous take inside each shot, no extra cuts.`

- **[TOPLULUK, Reddit] Yakın planda mekân kaybolur.** Kişinin arkasında ne olduğunu adıyla yaz: `behind her, the blue kitchen shelves from @Image3`.
- **[TOPLULUK, Reddit] Ekranlar kendiliğinden değişmez.** Telefon ya da monitör ne gösteriyorsa yaz. Değişecekse bir neden ver (dokunma, bildirim) ya da ekranı kurguda insert olarak ekle. Bir testte telefon ekranı bembeyaz çıktı.
- **[TOPLULUK, Reddit] "static camera" neredeyse donmuş bir kare verir.** Canlı bir his için hedefi olan yavaş bir hareket yaz: `slow push in toward her face`, `slow slide left to the window`.
- **[TOPLULUK, Reddit] Kare zinciri kayma biriktirir.** Bir çekimin son karesini bir sonrakine başlangıç yapmak 20–30 çekimde ışık, yüz ve kıyafet kaymasını büyütür. Her yeni üretimi 2–3 kilitli ana referansa (yakın plan, bel plan, tam kıyafet) bağla.
- **[TOPLULUK, Reddit] Sahnede her repliği eylemiyle birlikte bir zaman penceresine koy:** `Maya points the pencil at Martin at 3.0s while she says, starting at 2.6s, in a quick, defensive tone, "Three clients still owe me." finishing at 4.5s; hard cut at 4.8s.` Bunu yapan bir yapımcıda Seedance bütün replikleri kelimesi kelimesine söyledi.
- **[TOPLULUK, Reddit] Deneme defteri tut.** Her denemede tek değişken değiştir, neyin işe yarayıp neyin yaramadığını kaydet. Bir yapımcı altı ay boyunca bu kaydı Claude'a tutturdu.

## 7.8 Negatif kontrol [RESMÎ]
Genelde olumlu tarif tercih edilir. Şu durumlarda olumsuz kısıt **işe yarar**:
- **Altyazı:** `No subtitles.` / `Keep it subtitle-free; avoid generating any text or subtitles.`
- **Ses:** `No BGM; only ambient and action sounds.` / `No audio.`
- **Logo ve filigran:** `Do not generate logos. Do not generate watermarks.`
- **İkiz ve kopya karakter:**
  ```
  Throughout the video, characters with identical appearance, clothing and accessories are prohibited. Do not generate duplicate avatars or a twin effect. Keep only a single instance of each character in the same frame.
  ```
- **Parlayan göz:** `Normal human eyes; no glowing eyes.` (En yüksek öncelikli kısıt olarak yaz.)
- **Plastik ya da CGI görünüm:** `unretouched skin, visible pores, natural sheen, film grain, NOT CGI sheen, no beauty retouch.`
- **Stil kayması** (anime isterken gerçekçi gelmesi): Stili açıkça yaz (`2D Japanese anime style`). Gerekirse referans görseli önce hedef stile çevir **[RESMÎ]**.

## 7.9 Ekranda yazı [RESMÎ]
- Seedance yaygın yazıları üretebilir. Ama harf hataları olur (E harfinin A ya da I'ya dönmesi gibi).
- Çözüm 1: Kelimeyi harflere böl: `the letters "D", "I", "H", "E", "T", "A", "O" appear one by one in sequence.`
- Çözüm 2: Doğru yazıyı **görsel olarak hazırla** ve referans ver: `Bold black text appears at the bottom center: 【…】, referring to @Image2.`
- Yaygın karakterler kullan, nadir sembollerden kaçın.
- **Dikey (9:16) videolarda istenmeyen altyazı daha sık çıkar.** Mümkünse yatay üretip sonra kırp **[RESMÎ, 2.0]**.

## 7.10 TÜRKÇE KONUŞMA STRATEJİSİ (önemli)
**Durum:**
- Türkçe resmî desteklenen diller arasında **yok** **[RESMÎ]**.
- Bir Türkçe karşılaştırma testinde Seedance 2.5 ve 2.0, **sıfırdan Türkçe sesi tam başaramadı.** Kelimeler yuvarlandı **[TOPLULUK]**.
- Japonca gibi desteklenen dillerde bile ilk kelimenin değiştiği görüldü **[TOPLULUK]**.

**Seçenekler (önerilen sırayla):**

| Plan | Yöntem | Ne zaman |
|---|---|---|
| **A: Ses önce, siyah video taşıyıcı** | Türkçe repliği önce bir seslendirme aracında (ElevenLabs vb.) üret, kuru WAV olarak indir, **tam saniyeye kırp** → siyah video taşıyıcıya koy (Bölüm 6.6) → `@Video1`'i "yalnız ses için, orijinal ses değişmeden" bağla → yakın plan, az hareket, replik ve duraklamaların zaman çizelgesi → **kurguda orijinal WAV'ı videonun altına koy.** Daha basit deneme: aynı WAV'ı `@Audio1` olarak ver (yakın planda bazen yeterli). | Replik birebir doğru olmalıysa (dizi, reklam). **En güvenli yol.** |
| **B: Doğrudan dene** | `speaks Turkish, natural Istanbul accent: {kısa replik}` + Bölüm 6.7 kuralları. Kısa bir klipte (480p taslak) test et, kelimesi kelimesine dinle. | Kısa ve basit repliklerde |
| **C: Sonradan dublaj** | Videoyu diyalogsuz ya da İngilizce üret → kurguda Türkçe seslendirme ekle → gerekirse ayrı bir dudak senkronu aracı kullan. | Konuşan yüz küçükse ya da uzaktaysa |
| **D: Hikâyeyi görselle anlat** | Diyalogu en aza indir, duyguyu oyunculuk ve sesle ver. | Her zaman iyi bir önlem |
| **E: Konuşan avatar [PLATFORM]** | Uydurma bir karakterin tek portresi + Türkçe ses kaydı → konuşan video (WaveSpeed'de "Seedance 2.5 Talking Avatar", 480p/720p, sesin ilk 120 sn'si). Çıktıdaki ses orijinalden farklı olabilir, kurguda orijinali bindir. Kamera ve arka plan sade kalır, geniş çekimlerle araya kes. | Uzun, sabit kameralı monolog |

- Her Türkçe repliği **kelimesi kelimesine** kontrol et. Ses ile dudakları m, b ve p seslerinde ayrıca kontrol et.
- **Prompt'un geri kalanı İngilizce kalır.** Sadece replik Türkçe yazılır.
- Türkçe karakterleri (ç, ğ, ı, İ, ö, ş, ü) olduğu gibi yaz. Çeviriyi parantez içinde ekleme. Ekleme, iki dilin karışmasına ve altyazıya yol açabilir.
- **Dil kilidi [TOPLULUK, Japonca'dan uyarlama]:** Bir film ekibi Japonca diyaloğu ilk denemede şu iki adımla tutturdu: (1) ses referanslarını ana dili Japonca olan seslendirmen seslerinden üretilmiş Japonca TTS'ten kesti, (2) prompt'a `speaks his lines in natural fluent native JAPANESE, every word in the Japanese language, never English` yazdı. Türkçe için uyarlaması: Türkçe ana dilli bir TTS sesi seç ve `speaks in natural fluent native TURKISH, every word in the Turkish language, never English` yaz. Japonca resmî olarak destekleniyor, Türkçe desteklenmiyor. Bu kilit Türkçede test edilmedi.

### Türkçe replik bozulma tipleri (Japonca dizi deneyiminden) [TOPLULUK]
Bir Japon yapımcı, 15 kliplik bir dizide 3 klibi replik bozulduğu için yeniden üretti. Bozulmaları dört tipe ayırdı. Aynı mantık Türkçede de işe yarayabilir. Türkçe örnekler öneridir, test edilmedi.

| Tip | Japonca deneyim | Çözüm | Türkçe için öneri |
|---|---|---|---|
| 1. Kısa kelime yanındakine yapışır | Tek heceli isim, sayı birimi ya da eksiz yan yana isimler başka kelime gibi duyuldu | Kelime ya da ek ekleyerek sesi uzat | "Su ver." yerine "Bana biraz su ver." Tek heceli kelimeleri yalnız bırakma. |
| 2. Nadir kelime yanlış okunur | Az kullanılan bir terim üç farklı şekilde okundu | Günlük bir kelimeyle değiştir | Teknik, resmî ya da yabancı kökenli kelime yerine gündelik karşılığı |
| 3. Replik başına "ee", "o" ya da nefes eklenir | Repliğin başına ünlem ve nefes geldi | Ses talimatına bir cümle ekle | `No interjection or breath before the line.` |
| 4. Çok kısa replik bozulur | Kısa bir tehdit cümlesi tek bir sese dönüştü | Repliği kısaltma, oyunculuk talimatını durumla yaz | "Sıra sende." yerine "Şimdi sıra sende, anladın mı?" |

- **Bozulmayı ölç:** Whisper `small` ve `medium` farklı kelime veriyorsa ses bozuktur (Bölüm 6.12).
- **Önce kısa test:** 480p, 5–10 sn, bir iki Türkçe replik. Transkripti senaryoyla karşılaştır. Böylece hem replik başarısını hem kredi tüketimini öğrenirsin.
- 2.0'da 4 heceli bir Japonca replik üç denemenin üçünde bozuldu, 2.5'te aynı tür replikler tuttu. Türkçe 2.0 testi bozuksa 2.5'i ayrıca dene.
- **[TOPLULUK, Reddit] Telaffuz cümlesi.** Bir yapımcı uydurma bir marka adını her prompt'a `Paidly is pronounced PAYD-lee` cümlesini ekleyerek her seferinde doğru söyletti. Türkçe isimler için aynı kalıbı dene: `Ece is pronounced EH-jeh.`, `Çağrı is pronounced CHAH-ruh.` Türkçede test edilmedi. Önce 480p kısa testle dene.

---

# BÖLÜM 8: DÜZENLEME, UZATMA, TASLAK VE İLERİ TEKNİKLER

## 8.1 Video düzenleme (edit) [RESMÎ]
- **Ayarlar:** `ratio: adaptive`, `duration: -1`, kaynak 4–30 sn (ideal ≤ 20 sn), çıktı `mov` önerilir.
- **Kapsamı net yaz ve değişimi A'dan B'ye anlat.** Gerekirse zaman aralığı ver:
  - `Change the man's action from drinking coffee to mopping the floor from 4-6 seconds in @Video1, and leave the rest unchanged.`
  - `Editing task: Replace the woman on the right in @Video1 with the woman from @Image1.`
  - `Video edit: remove everyone in @Video1 except the protagonist.`
- **Değişmeyecekleri vurgula.** Silme işlemlerinde özellikle önemli: `Keep the composition, camera position, lighting and performance rhythm of @Video1 unchanged.`
- **Düzenleme ve uzatma görevlerinde videoyu doğrudan "@Video1" diye an.** "reference @Video1" yazma. Model bunu referans görevi sanabilir **[RESMÎ]**.
- **Süre farkı:** Çıktı girdiden 0,3–0,4 sn kısa olabilir. Çözümler:
  - Girdinin kare sayısını **8n+1** yap (ör. 385 kare). O zaman süre birebir korunur.
  - Girdi zaten Seedance 2.5 çıktısıysa fark olmaz.
  - Süre kesin olmalıysa referans moduna geç ve süreyi belirt (içerik biraz değişebilir).
- **Oran değiştirme** (16:9'u 9:16'ya çevirme gibi): Düzenleme modu yeni alan uydurabilir. **Referans modunu** kullan ve çekim çekim, kare kare zaman eşleşmesini ve içeriğin eksiksizliğini ayrıntılı yaz.
- **[TOPLULUK] Kaynak video ile referans video aynı şey değildir.** Kıyafet değişikliği isteyip yeni bir karakter, oda ve kamera hareketi geldiyse görev referans olarak kurulmuştur. Görev tipini `edit`'e sabitle. Gevşek yazılmış bir düzenleme `auto`'da yepyeni bir klip olarak dönebiliyor.
- **[TOPLULUK] Uzatma ve düzenleme fiilleri aynı prompt'taysa uzatma kazanır.** İki işi ayrı çağrılara böl.
- **[TOPLULUK] Düzenleme çıktısı sabit bir gecikme yerine kayabilir.** Bir örnekte 328 karelik girdiden 321 kare döndü, ses-görüntü 7 kareye kadar öne geçti. Orijinalle kare kare yeniden hizala, tek bir baş boşluğu ekleyerek değil.
- **[TOPLULUK] Düzenleme kadrajı korur.** Bir şeyin yerini değiştirmek istiyorsan düzenleme değil, ana çekimden yeni bir açı üret.
- **[RESMÎ, Dreamina kılavuzu] Düzenleme formülü:** [değişecek nesne] + [eylem ve değişim] + [hangi saniyelerde]. Örnek: `Modify everything from 0 to 8 seconds of the video. Change the whale to a white dragon. Remove the BGM.` Yeşil perde için: `Change the white background in all frames from 0–5 s to a green screen. Remove the sound.`

## 8.2 Video uzatma (extend) [RESMÎ]
- **Ayarlar:** `ratio: adaptive`, süre 4–30 ya da -1, girdi ve çıktı `mov`.
- **Kalıplar:**
  - `Extend @Video1 by 5 seconds. [what happens next]`
  - `Extend @Video1 backward: the character from @Image1 descends from the sky …`
  - `Continue the 5 seconds before @Video1, with the woman in @Video2 entering the frame and speaking.`
- **Yalnız yeni olanı yaz [fal].** İlk klibi yeniden anlatma. Neyin bittiğini, neyin sabit kaldığını ve ilk yeni eylemi yaz.
- **Birleşim noktasındaki atlama [RESMÎ, 2.0]:** Kurguda önceki klibin sonundan **6 kare**, sonrakinin başından **1 kare** kırp.
- **Ardı ardına uzatma kaliteyi düşürür [RESMÎ, 2.0]:**
  - Uzatma sayısını sınırla.
  - Yüksek çözünürlüklü girdiler kullan.
  - Gerekirse önce videoyu beyaz 3D modele dönüştür, sonra uzat.
- **Her uzatma turunu ayrı bir süreklilik kontrolü say.** Yüz, yön, renk sıcaklığı, ses seviyesi ve ortam sesi geçişlerini kontrol et.
- **[PLATFORM] Higgsfield:** `extension_mode: forward/backward` zorunlu.
- **Uzatma prompt'unun sırası [TOPLULUK]:** (1) bunun @Video1'den bir uzatma olduğunu söyle, (2) bitiş durumuna uyan tek cümle, (3) yalnız yeni eylem, (4) değişmeyecekleri tekrar et.
  ```
  Extend the video. Continue from @Video1 for another 10 seconds, keeping subjects, scene, look and sound consistent.
  Pick up from the last two seconds of @Video1: she still faces camera-right, mic in her left hand, top light from upper left, camera held on a waist-up medium shot.
  New action: [only the new action]. End state: [the pose or place the clip lands on].
  No wardrobe changes, face changes, teleports, new subtitles or new BGM. Same location sound.
  ```
- **Görünüşü yeniden tarif etme [TOPLULUK].** "Kısa siyah saç, kırmızı ceket" yazmak kostüm değişikliği gibi okunabilir.
- **Bitiş durumunu yaz [TOPLULUK].** Modelin varacağı bir hedef olsun.
- **Ses kilidi koy [TOPLULUK].** Yoksa görüntü devam ederken müzik baştan başlar.
- **Yalnız kullanılabilir bir sondan uzat [TOPLULUK].** Okunur poz, sabit kamera, bozuk uzuv ve yüz kayması yok. Bozuk sonu uzatmak hatayı ana kayda yazar. Aksiyon, dans ve kovalamaca uzatmayı sever. Duygusal yakın plan ve ürün çekiminde yeniden üretim daha temiz.
- **Mekânı uzatma içinde değiştirme.** Kamera oraya yürümüyorsa ya da bir kapıda durmuyorsa yeni mekân için yeni tur başlat.
- **Konuşma ya da şarkı performansını uzatma** (Bölüm 6.6).
- **Beğenilen bir çekime yeni bir vuruş eklemek için en iyi araç uzatmadır [TOPLULUK].** Tek bir şeyi değiştirmek için düzenleme kullan.
- **[PLATFORM] Dreamina:** "Extend" düğmesi yalnız 30 sn ve altındaki videolarda var. İç içe uzatmayla en fazla 60 sn.

## 8.3 İki videoyu bağlama (seamless transition) [RESMÎ]
```
Seamlessly connect @Video1 and @Video2. At the end of @Video1, the camera flies upward, turns back and dives down, creating a natural seamless transition into @Video2. During the transition, [transformation]. Do not alter the two uploaded videos themselves.
```
Üç video da zincirlenebilir: `@Video1 + [geçiş] + @Video2 + [geçiş] + @Video3`.

## 8.4 Son kare ile zincirleme
- `return_last_frame: true` ile son kareyi al. Sonraki klipte bunu ilk kare ya da `@Image1` olarak kullan **[RESMÎ]**.
- Prompt kalıbı [fal]:
  ```
  Use @Image1 as the exact first frame and continue forward from that moment. Preserve [fixed elements]. Do not replay [what already happened]. 0-4s: …
  ```
- Aynı hesaptaki Seedance çıktılarının son kareleri 30 gün boyunca "güvenilir girdi" sayılır. Yüz içerse bile reddedilmez **[RESMÎ]**.

## 8.5 Taslak (Draft) modu (yalnız Seedance 2.5) [RESMÎ]
1. `draft: true` ve `resolution: 480p` ile taslak üret (480p fiyatı). Sahne yapısını, çekim sırasını, hareketi ve niyeti kontrol et.
2. Beğenirsen yalnız taslak kimliğini (`draft_task.id`) ve **1080p ya da 4K** çözünürlüğü vererek son hâli üret.
- Prompt, referanslar, süre, oran, seed, ses ve görev tipi **otomatik yeniden kullanılır.** Bunları tekrar gönderirsen **hata alırsın.**
- Yeniden belirtilebilenler: çözünürlük (zorunlu), son kare, çıktı biçimi, filigran, öncelik, callback.
- Taslak kimliği 14 gün geçerlidir (Higgsfield'da 7 gün yazıyor).
- **Ne zaman kullanılır:** 1080p/4K, 30 sn ya da karmaşık sahne gibi pahalı işlerde her zaman.

## 8.6 Seed ve tekrar üretim
- Beğendiğin bir sonucun seed'ini not al. Küçük değişikliklerde aynı seed ile dene. Benzer sonuç verir ama birebir aynısını garanti etmez.
- **Tek seferde tek değişken değiştir [fal].** 30 sn'nin 24 sn'si iyiyse bütün prompt'u yeniden yazma. Hatalı eylemin başladığı ve bitmesi gereken durumu yeniden yaz. Kamera doğruysa kamera satırına dokunma.

## 8.7 Karmaşık işi böl [RESMÎ]
Tek görevde çok sayıda referans ve düzenleme isteği sonucu kararsızlaştırır. Örnek:
1. Referans görevi: işaretli yörüngede uçan şapka animasyonu üret (sessiz).
2. Düzenleme görevi: bu çıktıyı referans vererek asıl videoda şapkayı adamın başına uçur. Gerisini değiştirme.

Aksiyon ile diyaloğu ve fizik ile performansı **ayrı üretimlerde** yapmak da işe yarar. Higgsfield örneğinde 30 sn'lik bir sahne "vuruşlar aceleye geldi" diye 3 × 15 sn'ye bölündü **[TOPLULUK]**.

## 8.8 2.0 görünümünü 2.5'te korumak [RESMÎ]
Seedance 2.0 çıktısını uzatma görevine girdi ver ve çıktıyı `mov` seç. Stil daha iyi korunur.

## 8.9 Tek tıkla video (one-click) [RESMÎ]
Bir dizi görselden kısa video üretmek için:
```
Turn all images into a one-click video. The image order can be freely arranged. [style, theme, audio]. The images may move slightly like a live photo, but do not alter the original images.
```

---

# BÖLÜM 9: ÇOK KLİPLİ PROJE (dizi, reklam serisi) İŞ AKIŞI

1. **Hikâyeyi netleştir.** Video üretmeden önce senaryoyu ve çekim listesini bitir. Bütçeyi en hızlı yakan şey, hikâye netleşmeden video üretmektir **[TOPLULUK]**.
2. **Referans setini üret:**
   - Karakter başına yüz yakın plan, tam boy ve gerekirse diş gösteren bir ifade.
   - Mekân görselleri (insansız).
   - Ürün görselleri.
   - Tüm görseller aynı stil, ışık ve çözünürlükte (≤ çıktı çözünürlüğü).
3. **SÜREKLİLİK KARTI yaz:** etiketler, kıyafet cümleleri, mekân ve ışık cümleleri, prop durumları. **İlk bölümden sonra referans setini kilitle.** Ortada yeni referans eklemek karakteri fark edilmeden kaydırır **[TOPLULUK]**.
4. **Ses planı yap:** Her karakter için bir ses tınısı dosyası (5–10 sn, kuru WAV). Türkçe repliklerin seslendirmesini önce hazırla (Bölüm 7.10, Plan A).
5. **Klip başına 10–15 sn hedefle.** 30 sn'yi tek mekânda geçen, az olaylı uzun planlara sakla.
6. **Her klibi taslakla test et** (Seedance 2.5'te 480p). Onaylananı 720p ya da 1080p'ye çıkar.
7. **Zincirle:** son kare ile, uzatma ile ya da yeni bir storyboard karesiyle.
8. **Kurgu:**
   - Klip sonlarında bozulma varsa son 1–2 sn'yi kırp.
   - Uzatma birleşimlerinde 6+1 kare kuralını uygula.
   - Sesi eşitle, sona fade-out koy.
   - Gerekirse orijinal seslendirme dosyalarını bindir.
9. **Kayıt tut:** prompt, seed, referans sırası ve sonuç notu. Başarılı ayarları yeniden kullan.
10. **Önce animatik [TOPLULUK]:** Bütün filmi sabit kareler ve TTS ile (neredeyse ücretsiz) kur. Notları orada al, pahalı video üretimini onaydan sonra yap. Sesleri çekimden **önce** seç ve senaryonun tamamını seslendir. Sesleri sonradan uydurmak bir film ekibinin en çok zaman kaybettiği iş oldu.

**Revizyon yasaları [TOPLULUK, 10 filmlik bir yapım oyun kitabından]:**
- **Yeniden üretim geriler.** Bir hatayı düzeltir, başka bir şeyi bozar: ses, yüz, kamera. %95'i iyi olan bir çekimi kırp, dublaj yap ya da kabul et. Eski çekimleri sürümlü klasörlerde sakla, geri dönmek tek satırlık iş olsun.
- **İyileştirmelerin çoğu geri dönüş ve silmedir.** Bir filmde iyileştirmelerin yaklaşık %80'i daha eski bir çekime dönmek ya da çekim silmekti.
- **En ucuz çözümü seç:** kırpma ücretsiz, dublaj ucuz, yeni kare birkaç kredi, yeni çekim en pahalı. Önce notun gerçekten kırpma, dublaj ya da miks sorunu olup olmadığına bak.
- **İki başarısız yeniden yazımdan sonra olayı değiştir.** Yeniden sahnele ya da olayı kadraj dışına al.
- **Aynı hata iki kez çıkıyorsa başlangıç karesine bak. Kare prompt'u yener.** Karedeki yanlış prop, eksik konuşmacı ya da imkânsız yerleşim her yeniden üretimde kalır.
- **Ayrı üretimleri tek sürekli sahnede birleştirme.** Bir çekimin içinde kesmek sorun değil. Aynı sahnenin farklı üretimlerini birleştirmek ise set, ışık ve yerleşim kaydığı için kırık görünür.
- **Yeni kare adaylarını tek prompt'un farklı seed'lerinden değil, farklı prompt'lardan üret.** Aynı prompt'un seed'leri neredeyse aynı çıkıyor.
- **30 sn'lik kusurlu bir çekimi hemen atma.** İçinden kullanılabilir parçalar çıkabilir.

**2.0'dan 2.5'e geçiş [TOPLULUK]:**
- 2.0 prompt'ları 2.5'e birebir taşınmıyor. Bir 2.0 prompt'u 2.5'te bozuk, titrek sonuç verdi.
- 2.5 saniyelik hızlı kesme isteklerine direniyor. Sahnelere nefes alacak süre ver. Başlangıç için 15 sn'ye 3–4 anlamlı vuruş.
- Bir dizi ilk kare omni referansla birlikte verilince çekimler yanlış sırada geldi. Sırayı prompt metninde açıkça yaz.

**Toplu izlemede dizi hissini bozan dört tip [TOPLULUK]:** Bunlar tek tek klipte hata gibi görünmez, ama arka arkaya izleyince göze batar.
- Konuşulan kişiyle göz hizası tutmuyor.
- Karakter kameraya doğru reklam gibi yürüyor.
- Kesmesiz akan uzun plan.
- Reklam gibi büyük, açık oyunculuk.

**Prompt kelime tuzakları [TOPLULUK]:**
- **Yalnız görünmesi gereken kişileri an.** Stil satırındaki "real child actors" gibi bir ifade boş çekimlere çocuk koydu. Boş mekân için: `completely alone, no other people anywhere in frame`.
- **"Painting"** duvarda çerçeveli tablo üretir. Tam kare için: `filling the entire frame edge to edge, no frame`.
- **İngiliz İngilizcesi kelimeler nesneye dönüşebilir.** "Torch" yanan meşale olur, `flashlight` yaz.
- **Ayırt edici özellik yaz, tip yazma.** "Distinguished villain" tarifi gerçek bir oyuncuya benzeyen bir yüz üretti.

---

# BÖLÜM 10: HAZIR ŞABLONLAR (köşeli parantezleri doldur)

### T1: Metinden video, tek çekim
```
[8]-second, [16:9], single continuous take, natural real-time speed. [Subject with 2–3 concrete features] [one clear action] in [specific location], [time of day]. [Camera: one move, e.g. slow push-in at eye level]. [Lighting: motivated source and direction]. [Style: photoreal live-action, fine film grain, natural colors]. Audio: [ambience], <[one specific sound effect]>. No music. No subtitles, no text, no logos.
```

### T2: Karakter + mekân referanslı diyalog sahnesi (Türkçe replik)
**Yükleme:** @Image1 = A yüz, @Image2 = A tam boy, @Image3 = B yüz+tam boy, @Image4 = mekân, @Audio1 = A'nın Türkçe repliği (TTS, kuru WAV, Plan A).
```
FORMAT: 12-second, 16:9, three shots with hard cuts, natural real-time speed.
GLOBAL STYLE: Photoreal live-action drama, natural 35mm film grain, neutral white balance, unretouched skin with visible pores. Natural, understated acting, no exaggerated expressions. No subtitles, no on-screen text, no logos, no watermark.
SCENE: In a quiet kitchen at night, ZEYNEP confronts her father about a hidden letter.
REFERENCES:
@Image1 and @Image2 are ZEYNEP, one subject: facial features from @Image1 (headshot), hair and green wool coat from @Image2. Ignore the grey studio backgrounds.
@Image3 is the FATHER: keep his face, grey beard and brown cardigan exactly. Ignore the background.
@Image4 is the kitchen: keep the layout, the window on screen-right and the wooden table. Do not copy any person from @Image4.
@Audio1 is ZEYNEP's spoken line: her voice timbre, pace and timing follow @Audio1.
FIRST FRAME AND BLOCKING: ZEYNEP sits at the table screen-left, facing right. The FATHER stands by the window screen-right, facing left. A folded letter lies on the table between them and stays folded the whole time. They never swap sides.
TIMELINE:
0-4s: Shot 1, medium-wide two-shot, static camera, eye level. The FATHER slowly turns from the window and looks at the letter. Hard cut.
4-9s: Shot 2, medium close-up on ZEYNEP, locked camera, eye level. She lifts her eyes to him; her jaw tightens. ZEYNEP speaks Turkish, quiet and shaking: {Bunu neden benden sakladın?} Hard cut.
9-12s: Shot 3, medium close-up on the FATHER, very slow push-in, eye level. He does not speak; his lips stay closed. He swallows and lowers his gaze.
LIGHTING: Cold blue moonlight from the window on screen-right, one warm pendant lamp above the table. Same lighting in every shot.
AUDIO: Quiet kitchen room tone, <a wall clock ticking>, <a chair creaks once at 1s>. ZEYNEP's Turkish line in Shot 2 is the only spoken line. No music, no BGM, no score, no narration.
CONSTRAINTS: Single continuous take inside each shot, no extra cuts. Only these two people exist in the video; no duplicate characters. Normal human eyes.
```
**Ayarlar:** referans görevi, 12 sn, 16:9, 720p, ses açık. **Kurguda:** @Audio1'in orijinal WAV'ını Shot 2'nin altına koy.
**Senkron tutmazsa:** @Audio1 yerine siyah video taşıyıcı kullan (şablon T15). Aksan kilidi ekle: `ZEYNEP speaks in natural fluent native Turkish, every word in Turkish, never English.`

### T3: Ürün reklamı (ürün görseli + mekân + hareket videosu + müzik)
```
FORMAT: 15-second, 9:16, product commercial, cuts on the beat.
REFERENCES:
@Image1 controls only the exact product: preserve its shape, matte cobalt-blue shell, copper button and proportions. Do not copy @Image1's studio background.
@Image2 controls only the kitchen location, oak countertop and warm window daylight. Do not add any product from @Image2.
@Video1 controls only the camera movement and editing rhythm. Do not copy the subject, objects or setting of @Video1.
@Audio1 is the background music throughout; cut points land on the beats of @Audio1.
TIMELINE:
0-3s: Extreme close-up of the copper button, slow push-in. Cut on the beat.
3-8s: The product stands on the counter from @Image2; the camera orbits slowly 30 degrees. <a soft click> as the button is pressed by a single finger entering from frame right.
8-12s: Macro shot of steam rising from the cup beside the product.
12-15s: Wide hero shot, the product centered, the camera settles and holds still.
STYLE: Clean, premium, bright natural light, shallow depth of field.
CONSTRAINTS: The product shape and color never change. No text, no logos other than the product's own, no watermark, no people's faces.
```

### T4: Müzik klibi (ses referansı ritmi yönetir)
```
@Audio1 is the song: the performance energy, cut points and camera moves follow the beats and dynamics of @Audio1.
@Image1 is the SINGER: keep face, hair and red tracksuit exactly.
@Image2 is the rooftop location at sunset.
The SINGER performs toward the camera; lip shapes and jaw movement match the vocals of @Audio1 precisely. Hard cuts on the downbeats; each cut changes both the shot size and the camera move.
Shot 1 [0-4s]: low-angle wide, slow Steadicam push-in. Hard cut.
Shot 2 [4-7s]: close-up, handheld, the SINGER sings to the lens. Hard cut.
… 
Warm golden-hour light, light film grain. No subtitles, no lyrics on screen, no extra people.
```
**Not:** Şarkının birebir aynısı gerekiyorsa kurguda orijinal parçayı üstüne koy. Video zaten ritme göre kesildi (Bölüm 6.6).
**Karakter şarkıyı söyleyecekse** bu şablon yerine T16'yı kullan: tam miks değil yalnız vokal, kısa çekimler (Bölüm 6.11).

### T5: Yalnız ses referansı (2.5'e özgü)
**Yükleme:** @Audio1 = ambiyans kaydı, @Audio2 = müzik (toplam ≤ 30 sn).
```
[3D animation | circus backstage | about 20 seconds]
One-line synopsis: An establishing shot makes clear this is a circus backstage; then two geckos, one chubby and one tiny, plot their escape, briefly argue and finally agree.
Audio roles: @Audio1 is the backstage ambience and the base sound layer throughout. @Audio2 is the background music; it underpins the whole video and swells at the emotional beats.
0-5s: … 5-10s: … 10-15s: … 15-20s: …
Pixar-like 3D animation, warm tungsten light, rich textures. No subtitles.
```

### T6: Ses tınısı referanslı konuşan karakter (birden fazla karakter)
```
Images 1-2 are CHARACTER 1 (the woman in the yellow raincoat) and correspond to Audio 1. Image 3 is CHARACTER 2 (the old fisherman) and corresponds to Audio 2.
CHARACTER 1 says in English, warm and curious: {Did you see that light?} (voice timbre follows @Audio1)
CHARACTER 2 answers in English, low and slow: {Every night, for forty years.} (voice timbre follows @Audio2) CHARACTER 1's lips stay closed while he speaks.
```

### T7: Düzenleme ile nesne veya karakter değiştirme
```
Video edit: in @Video1, replace the man in the dark jacket with the man from @Image1. Keep his actions, timing, camera, lighting, background and all audio unchanged. Keep everything else in @Video1 unchanged.
```
**Ayarlar:** edit görevi, `ratio: adaptive`, `duration: -1`, `output_format: mov`. Kaynak 4–30 sn (ideal ≤ 20 sn).

### T8: Düzenleme ile ses değiştirme
```
Edit @Video1: remove the background music. Keep the dialogue, ambience and sound effects exactly as they are. Keep the picture unchanged.
```
ya da
```
Edit @Video1: keep the picture and camera work unchanged; replace the background music with @Audio1.
```

### T9: Dublaj ve çeviri (desteklenen dillere; Türkçe deneyseldir)
```
Translate every spoken line in @Video1 into [English], including all male and female dialogue, whispers and interjections. Do not add subtitles. Re-dub the video in [English] and adjust each character's lip movements word by word to match. Keep the original speaker-to-voice mapping; do not swap speakers. Except for the spoken language and lip movements, keep everything unchanged: identity, expressions, actions, clothing, setting, camera, duration, ambience, music and sound effects.
Dialogue and timeline:
00:02-00:05 Woman: {…}
00:06-00:09 Man: {…}
Acceptance criteria: no source-language speech remains, no subtitles anywhere, lip movements precisely synchronized.
```

### T10: Uzatma (forward)
```
Extend @Video1 by [6] seconds. [The bee lands on the flower, its legs covered with golden pollen; it takes off and the camera follows it to the next flower]. Keep the same subject, lighting, color, camera style and ambience. Do not replay anything that already happened in @Video1.
```
**Ayarlar:** extend görevi, `ratio: adaptive`, girdi ve çıktı `mov`.

### T11: İlk ve son kare
```
[The sealed cardboard box on the table slowly opens by itself; the flaps fold back and the product rises into view]. The camera makes a slow 20-degree orbit and keeps the box centered. Soft studio light. <cardboard rustle>. No music.
```
**Ayarlar:** @Image1 rolü `first_frame`, @Image2 rolü `last_frame`, iki görselin oranı aynı, `ratio: adaptive`.

### T12: Anahtar kare (storyboard'a birebir uyum)
```
Use Images 1 to 6 in order as keyframes. [One-sentence story]. [Describe the motion and camera between each pair of keyframes]. Consistent [style] throughout; smooth continuous camera; no stuttering, no flickering.
```

### T13: 30 sn tek plan (one-take)
```
30-second continuous single take, all action at natural real-time speed, no cuts. [LABEL] wears [outfit] and carries [object] in the left hand throughout.
0-5s: [enters …]
5-10s: [state carried over from the previous block …]
10-16s: …
16-22s: …
22-27s: …
27-30s: [settling action; final positions of people, objects and camera].
Camera: [height, path, where the subject stays in the frame, when each move starts and stops].
Audio: [room tone, contact sounds]. No music, no subtitles.
```

### T14: Dikey UGC reklam
```
Vertical 9:16 UGC video, [15] seconds, authentic phone-camera look, handheld selfie framing at arm's length, tiny wobble and refocus moments, natural vlog pacing. The woman from @Image1, face matching exactly in every shot. Her acting is understated and real: natural blinks, reactions arrive a half-beat late, small smiles, no exaggerated faces.
0-4s: … she says in English: {…}
4-8s: … no speech.
8-12s: … she says: {…}
12-15s: no more words; she [quiet outro action]; the frame holds calm.
Audio: no music; on-camera voice with accurate lip-sync; [room sounds]. All speech ends by 12s. No captions, no on-screen text.
```

---

### T15: Birebir kayda dudak senkronu (siyah video taşıyıcı) [TOPLULUK]
**Hazırlık:** Repliği kuru WAV olarak hazırla, tam saniyeye kırp (örnek 8 sn). Bölüm 6.6'daki ffmpeg komutuyla siyah videoya koy. **Yükleme:** @Image1 = karakter yüz, @Image2 = kıyafet, @Image3 = mekân, @Video1 = siyah taşıyıcı.
```
A cinematic live-action shot: ZEYNEP sits at a kitchen table at night and speaks calmly to camera.
@Image1 is ZEYNEP: refer to it for her face and hair only. Her clothes come from @Image2 and her pose from this text.
@Image2 is ZEYNEP's outfit: a green wool coat over a white shirt. She wears exactly this.
@Image3 is the kitchen: refer to it for the environment, the light and the color grade only.
@Video1 is the soundtrack: a black-screen video that carries the audio. Use it for the sound only, never for its picture, and keep the original audio from @Video1 unchanged. ZEYNEP speaks in exact sync with the audio in @Video1.
One continuous shot, no cuts. Locked medium close-up at eye level, face toward camera, mouth clearly visible from the first frame.
For the first second she looks down at the letter in her hands. She lifts her eyes to the lens and says {first line}, then a one-second pause with her mouth closed and a small nod, then {second line}. After the last word her mouth stays closed until the end; she keeps looking at the lens.
She speaks in natural fluent native Turkish, every word in Turkish, never English. No interjection or breath before the first line.
Sound: the audio of @Video1 exactly as it is, with quiet room tone underneath. No BGM, no voiceover, no added music. No subtitles, no on-screen text, no logo, no watermark. Her face stays stable without deformation.
```
**Ayarlar:** referans görevi, süre = sesin tam saniyesi (8), 720p, ses açık. **Kurguda:** orijinal WAV'ı alta koy, model sesini kapat. **Uzatma yapma.** Daha uzun konuşmayı 10–12 sn'lik parçalara böl.

### T16: Şarkı söyleyen karakter (yalnız vokal, kısa çekim) [TOPLULUK]
**Hazırlık:** Vokali şarkıdan ayır. Vuruştan keserek 2–3 sn'lik parçalara böl. Her çekim kendi parçasıyla ayrı üretilir. **Yükleme:** @Image1 = 4 panelli karakter sayfası (ön, yan, arka, yüz yakın planı), @Audio1 = bu çekimin vokal parçası.
```
A 3-second music-video performance shot, 9:16 vertical, one continuous take, no cuts.
The singer is locked to @Image1 in every frame: [look]. Her face, jaw and lip shape must not change.
@Audio1 is the only clock in this video. Her mouth follows @Audio1 and nothing else in the frame follows it.
Locked medium close-up at eye level, mouth unobstructed. She sings straight into the lens from the first frame, chin level, head steady; her shoulders and hands carry the beat, her head does not. On a long held note her mouth stays open in one wide shape instead of flapping. If the vocal drops out, her lips close and stay closed.
[light, location]. No one else in frame.
Avoid: mouth moving during the instrumental break, chewing motion, flapping lips on held notes, invented lyrics, added music, voiceover, anyone but the lead singing, face morphing, wardrobe swap, cutaway.
```
**Enerji çekimleri** (yürüyüş, kalabalık) için ağzın görünmediği açılar seç (arkadan, yandan). **Kurguda:** model seslerini kapat, orijinal masterı alta koy, kesmeleri ana vuruşa denk getir.

# BÖLÜM 11: KONTROL LİSTELERİ

**Üretmeden önce:**
- [ ] Görev tipi doğru (Bölüm 4). Düzenleme ve uzatmada tetik kelimesi prompt'ta var.
- [ ] Düzenleme ve uzatmada `ratio: adaptive`. Düzenlemede `duration: -1`. Kaynak video 4–30 sn.
- [ ] Referans sayıları ve süreleri sınırda (görsel ≤ 30, video ve ses toplamı ayrı ayrı ≤ 30 sn).
- [ ] Yükleme sırası prompt'taki @ numaralarıyla birebir aynı. En kritik referans önde. Karakterler ilk görünme sırasına göre.
- [ ] Her referansın tek işi var ve neyin kopyalanmayacağı yazılmış.
- [ ] Görseller çıktı çözünürlüğünü aşmıyor, üzerlerinde yazı ya da isim yok.
- [ ] Her çekimde tek eylem, tek kamera hareketi, zaman aralığı ve `Hard cut.` var. Zaman çizelgesinde boşluk yok.
- [ ] Sağ-sol, prop ve ışık kilitleri yazılmış.
- [ ] Diyalog yalnız tırnak ya da süslü parantez içinde. Prompt'un başka bir yerinde tırnak yok. Dil belirtilmiş, replik süreye sığıyor.
- [ ] "No subtitles", müzik kararı ve logo/filigran yasağı yazılmış.
- [ ] Prompt yaklaşık 1000 kelimenin altında. Gizli yeniden tasarım ve aşırı duygu kelimeleri yok.
- [ ] Ses referansı varsa ses üretimi açık.
- [ ] Her konuşmacının aksanı ve dili yazılmış. Ses referansı aksanı sabitlemez.
- [ ] Birebir ses gerekiyorsa siyah video taşıyıcı hazır ve süre tam saniye (6.6).
- [ ] Hareket ve kamera için verilen video referanslarının sesi kapalı.
- [ ] Pahalı işse önce taslak.

**İzlerken** (bir kez sesli, bir kez sessiz, bir kez yarım hızda):
- [ ] Yüzler, vücut oranları ve kıyafetler bütün çekimlerde aynı mı?
- [ ] Taraf değişti mi? Prop durumu değişti mi? Kopya karakter var mı?
- [ ] Kesmeler planlanan yerde mi, fazladan kesme var mı?
- [ ] Replikler kelimesi kelimesine doğru mu? Ağız m, b ve p seslerinde kapanıyor mu? Doğru kişi mi konuşuyor?
- [ ] Senaryoda olmayan fazladan kelime ya da cümle var mı? (Whisper ile iki yönlü kontrol, 6.12)
- [ ] Aksan her çekimde aynı mı?
- [ ] İstenmeyen müzik, altyazı, yazı ya da logo çıktı mı?
- [ ] Abartılı mimik ya da parlayan göz var mı?
- [ ] Arka plandaki figüranlar şekil değiştirdi mi?
- [ ] Son 1–2 saniyede görüntü ya da ses bozulması var mı? (Kurguda kırpılabilir.)
- [ ] Klipleri arka arkaya izle: göz hizaları, oyunculuk tonu ve kesme ritmi dizi gibi mi? (Bölüm 9)

---

# BÖLÜM 12: HATA → NEDEN → ÇÖZÜM TABLOSU

| Belirti | Olası neden | İlk çözüm |
|---|---|---|
| Referans tamamen yok sayıldı | Mod T2V kalmış, rol yanlış ya da prompt'ta @ etiketi yok | Görev/mod, rol ve etiketleri kontrol et. Bazı API'ler bilinmeyen alanları sessizce yok sayar. |
| Yanlış referans kullanıldı (mekân karakter oldu) | Numara–sıra uyuşmazlığı | Sıra = tür içindeki sıra. Yükleme sırasını ve etiketleri düzelt. |
| Karakter yanlış referansla eşleşti | Yükleme sırası ilk görünme sırasıyla uyuşmuyor | Karakterleri ilk görünme sırasına göre yeniden sırala **[RESMÎ]** |
| Yüz kayıyor ya da ünlüye benziyor | Karma referans görseli, küçük yüz oranı | Ayrı yakın plan yüz görseli ekle ve öne koy. Göz hizasında kamera. **[RESMÎ]** |
| Kopya karakter (ikiz) | Çok açılı görseller, belirsiz etiketler | Tek kişilik görsel, net etiket ve global "no twins" cümlesi **[RESMÎ]** |
| Kişi sayısı yanlış | Çok fazla karakter (4+) | Karakterleri gruplara böl, önce grup görselleri üret, sonra videoyu **[RESMÎ, 2.0]** |
| İstenmeyen altyazı | Replik kelimelerinin tekrarı, dikey format, altyazılı referans | `Character's line (emotion): {…}` biçimi, altyazısız referans, mümkünse yatay **[RESMÎ]** |
| "No BGM" yazmama rağmen müzik geldi | Efektlerin müziğe dönüşmesi | Başta ve sonda "Audio policy" bloğu. Kurguda vokal ayırma **[RESMÎ]** |
| İstenmeyen replik seslendirildi | Prompt'un başka bir yerinde tırnak var | Tırnakları kaldır, davranışı tarif et **[TOPLULUK]** |
| Ağız geç başlıyor ya da kayıyor | Uzun replik, küçük yüz, iki konuşmacı, baştaki sessizlik | Orta yakın plan, kısa replik, sabit kamera, sesteki sessizliği kırp |
| Ses tınısı referansa benzemiyor | Tarif eksik, üslup farkı | Sesi kelimelerle de tarif et. Repliğin tonunu referansa yaklaştır. **[RESMÎ]** |
| Türkçe kelimeler bozuk | Desteklenmeyen dil | Bölüm 7.10, Plan A (ses önce, kurguda bindir) |
| Çeviride kaynak dil kaldı | Eksik transkript | Tam diyalog, zaman çizelgesi ve kabul ölçütleri **[RESMÎ]** |
| Dalgalı, kabarcıklı ya da yankılı ses | Su, dalga ve yankı ifadeleri | Bu ifadeleri çıkar **[RESMÎ]** |
| Sonda tık sesi | Anlatımın kesilmesi | Kurguda ses azaltma (fade-out) **[RESMÎ]** |
| Mekânlar birbirine eriyor | Geçiş belirsiz | `Hard cut.` ve yeni mekânın adını yaz |
| Fazladan hızlı kesmeler ("flash cut salad") | Aralığa çok olay sığdırılmış | Olay sayısını azalt. `Single continuous take inside each shot, no extra cuts.` |
| Bulanık ya da çarpık hareket | Hızlı eylem, "fast" kelimesi | Yavaş eylem yaz, hızı kamera ve kesmeyle ima et |
| Nesne tutma ya da dokunma bozuk | El–nesne etkileşimi | Uzan, kes, sonraki çekimde nesne zaten elde |
| Tepki nedenden önce geliyor | Neden–sonuç zinciri yazılmamış | Temas → hareket → ses → tepki sırasıyla yaz **[fal]** |
| Kolon arkasından çıkan kişi değişti | Gizlenme sürekliliği yazılmamış | Gizli kalma süresini ve korunacak detayları tekrar yaz **[fal]** |
| Parlayan gözler | Aşırı duygu kelimeleri | "Normal human eyes; no glowing eyes" en başa. Nötr duygu kelimeleri. **[RESMÎ]** |
| Yazıda harf hatası | Anlamsal sadeleştirme | Harf harf yaz ya da yazıyı görsel referans olarak ver **[RESMÎ]** |
| İstenmeyen logo ya da filigran | Kısıt yok | "Do not generate logos / watermarks" **[RESMÎ]** |
| Anime yerine gerçekçi görüntü geldi (stil kayması) | Stil yazılmamış, referans gerçekçi | Stil kelimeleri ekle, referansı önce hedef stile çevir **[RESMÎ]** |
| Çim ve yaprakta parmak izi dokusu | Referans görsel çok büyük | Görseli çıktı çözünürlüğüne küçült **[RESMÎ]** |
| HTTP 400 "heic decode failed" | Standart dışı JPG | `ffmpeg -i in.jpg -pix_fmt yuvj420p out.jpg` ya da PNG **[RESMÎ]** |
| Düzenleme çıktısı 0,3–0,4 sn kısa | Kare işleme | Girdiyi 8n+1 kareye ayarla ya da referans moduna geç **[RESMÎ]** |
| `InvalidParameter.TaskTypeConstraint` | Görevle ayar uyumsuz (ör. düzenlemede süre verilmiş) | Düzenlemede `adaptive` ve `-1`. Uzatma ve ilk karede `adaptive`. **[RESMÎ]** |
| `InvalidParameter.TaskTypeMismatch` | Seçilen tip ile prompt niyeti farklı | Tetik kelimeleri ekle ya da tipi `auto` yap **[RESMÎ]** |
| Taslaktan son hâl hatası | Yeniden kullanılan parametreler tekrar gönderilmiş | Yalnız taslak kimliği ve çözünürlük gönder **[RESMÎ]** |
| `429 Too Many Requests` | Hız ya da eşzamanlılık sınırı | Bekle. 4K'da aynı anda yalnız 1 iş. **[RESMÎ]** |
| Aynı "Internal Error" 3 kez | Gizli moderasyon reddi | Aynı isteği tekrarlama. Girdiyi ya da anlatımı değiştir. **[TOPLULUK]** |
| Uzatma birleşiminde atlama | Kare çakışması | Önceki klibin sonundan 6, sonrakinin başından 1 kare kırp **[RESMÎ, 2.0]** |
| Uzatmalar biriktikçe görüntü bozuluyor | Kalite düşüşü birikiyor | Uzatma sayısını azalt, yüksek çözünürlüklü girdi kullan **[RESMÎ, 2.0]** |
| Oran değiştirince içerik bozuldu | Düzenleme modu tuvali dolduruyor | Referans modu ve çekim çekim ayrıntılı tarif **[RESMÎ]** |
| Karmaşık görev kararsız | Çok iş tek görevde | Görevleri adımlara böl (Bölüm 8.7) **[RESMÎ]** |
| 1080p/4K dosya açılmıyor | 10-bit H.265 | VLC, mpv ya da QuickTime kullan, gerekirse H.264'e dönüştür **[RESMÎ]** |
| Arka plandaki kişiler şekil değiştiriyor | Uzun klip, kalabalık | Figüranları azalt, klibi kısalt, son saniyeleri kırp **[TOPLULUK]** |
| Abartılı "YouTuber" mimikleri | Varsayılan oyunculuk tonu | "Natural, understated acting, no exaggerated expressions" |
| Plastik ya da CGI cilt | Doku tarifi yok | "unretouched skin, visible pores, film grain, NOT CGI sheen" |
| Ses referansı verdim ama melodi ya da zamanlama değişti | Ses referansı tını olarak okunur, zaman çizelgesine konmaz | Siyah video taşıyıcı, yakın plan, tam saniye süre, kurguda orijinali bindir (6.6) **[TOPLULUK]** |
| Ses referansı geniş ve hareketli sahnede tutmadı | Sahnedeki kaos sesi yeniden yazdırıyor | Konuşmayı yakın plana al, kaosu konuşmaların arasına koy (6.6) **[TOPLULUK]** |
| Enstrümantal arada ya da uzun notada ağız oynuyor | Tam miks verilmiş | Yalnız vokal stem ver. Arada "lips close and stay closed" (6.11) **[TOPLULUK]** |
| Karakter İngiliz aksanına kaydı | Ses referansı aksanı sabitlemez | Her çekimde aksan kilidi: `AMERICAN accent, never British` (6.7) **[TOPLULUK]** |
| Fazladan cümle, hitap ya da giriş sözü eklendi | Seedance'in tipik diyalog hatası | İki yönlü Whisper kontrolü, kurguda kes ya da yeniden üret (6.12) **[TOPLULUK]** |
| Replik başında "ee", "o" ya da nefes | Model ünlem ekliyor | `No interjection or breath before the line.` (7.10) **[TOPLULUK]** |
| Çok kısa replik tek sese dönüştü | Kısa replik | Repliği uzat, oyunculuk talimatını durumla yaz (7.10) **[TOPLULUK]** |
| Referans videodaki kişinin kimliği geldi | Referans modu videodaki kişiyi de kopyalar | Hareket referansında AI üretimi kişi ya da kil model kullan (5.7) **[TOPLULUK]** |
| Eski konuşma yeni videoya sızdı | Referans videonun sesi açık | `ffmpeg -an` ile sesi kaldır (5.7) **[TOPLULUK]** |
| `E005` "flagged as sensitive" | Çoğunlukla referanstaki yakın plan yüz | Referansları tek tek dene. Uydurma karakterde daha geniş kadraj. Gerçek kişi için resmî yol (2.7) **[TOPLULUK]** |
| "may be related to copyright restrictions" | Çıktı korunan bir esere benziyor | Marka, karakter ve film adlarını, filmden alınmış kareleri çıkar (2.7) **[TOPLULUK]** |
| Tekrarlayan çıplak "failed" | Ünlüye kaymış referans yüz ya da defalarca gönderilmiş aynı dosya | Referansları tek tek test et, yüzü ayırt edici özelliklerle yeniden üret, aynı dosyayı tekrar gönderme (2.7) **[TOPLULUK]** |
| Düzenleme sonrası ses-görüntü kayıyor | Düzenleme çıktısı kare kare kayabiliyor | Orijinalle kare kare yeniden hizala (8.1) **[TOPLULUK]** |
| Uzatmada müzik baştan başladı | Ses kilidi yok | `Same location sound, no new BGM.` (8.2) **[TOPLULUK]** |
| Uzatmada kostüm değişti | Görünüş yeniden tarif edilmiş | Görünüşü tekrar yazma, son iki saniyeyi tarif et (8.2) **[TOPLULUK]** |
| Kasıtlı ıskalama ya da beceriksizlik olmuyor | Model işi başarıyla bitirmeye meyilli | Kaba bir 3D kil önizleme videosunu hareket ve kamera referansı yap (5.7) **[TOPLULUK]** |
| UI, harita ya da etiketteki küçük yazı bozuk | Küçük yazı hâlâ zayıf | Küçük yazıyı kurguda ekle **[TOPLULUK]** |
| "Soğuk bakış" isteğine gülümseme geldi | Duygu kelimesi yanlış okundu | Duyguyu fiziksel davranış ve durumla yaz (6.7) **[TOPLULUK]** |
| Havada süzülen kişiler donuk kaldı | Fizik ve çoklu özne zayıf | Kişi sayısını azalt, hareketi tek tek tarif et ya da hareket referansı ver **[TOPLULUK]** |
| Boş mekâna istenmeyen insan geldi | Prompt'taki kişi kelimeleri birini çağırıyor | `completely alone, no other people anywhere in frame` (Bölüm 9) **[TOPLULUK]** |
| Birleştirilmiş filmin bir kısmı yarım hızda | Mono ve stereo parçalar karışık | Birleştirmeden önce tüm sesleri aynı biçime getir (6.13) **[TOPLULUK]** |
| Hızlı aksiyonda vücut ve yüz eriyor ("morphing") | 2.5'te hızlı aksiyon hâlâ zayıf | Aksiyonu yavaşlat ya da kesmelerle ima et. Upscale bunu düzeltmez. **[TOPLULUK]** |
| Sahne ses referansıyla "NSFW" reddi aldı, sessiz hâli geçti | Ses referansı filtreyi tetikliyor | Sesi yalnız lip-sync referansı olarak ver, ses üretimini kapat, sesi kurguda koy (2.7) **[TOPLULUK]** |
| Uydurma ad ya da marka yanlış okunuyor | Model adı tahmin ediyor | Her prompt'a `X is pronounced ...` cümlesi ekle (7.10) **[TOPLULUK]** |
| Yakın planda arka plan başka bir yere dönüştü | Arka plan adlandırılmamış | Kişinin arkasında ne olduğunu yaz (7.7) **[TOPLULUK]** |
| Kalabalık donup tek tipleşti | Yoğun, bağımsız hareketli kalabalık 2.5'te zayıf | Kişi sayısını azalt, kalabalığı arka planda ve kesmelerle ima et **[TOPLULUK]** |
| Tek plan istendi, iki plan geldi | Model kesme ekledi | `one continuous take, no cuts` yaz, süreyi kısalt **[TOPLULUK]** |
| Sınırsız modda iş saatlerdir bekliyor | Normal kuyruk, tek eşzamanlı iş | Aynı isteği yeniden gönderme, durumu sorgula. Teslim tarihli çekimi kredili üret (Bölüm 3) **[TOPLULUK]** |

**Beklenti [TOPLULUK]:** 10 bölümlük bir AI dizisinde üretimlerin yaklaşık %26'sı kullanılamadı. Başlıca nedenler: hızlı hareket, el–nesne etkileşimi, uç kamera açısı ve rastgele hatalar.

---

# BÖLÜM 13: API ÖRNEKLERİ

## 13.1 BytePlus: referanslı üretim (görsel + video + ses) [RESMÎ]
```bash
curl https://ark.ap-southeast.bytepluses.com/api/v3/contents/generations/tasks \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $ARK_API_KEY" \
  -d '{
    "model": "dreamina-seedance-2-5-260628",
    "content": [
      {"type": "text", "text": "…prompt; @Image1 … @Video1 … @Audio1 …"},
      {"type": "image_url", "role": "reference_image", "image_url": {"url": "https://…/karakter.png"}},
      {"type": "image_url", "role": "reference_image", "image_url": {"url": "https://…/mekan.png"}},
      {"type": "video_url", "role": "reference_video", "video_url": {"url": "https://…/hareket.mp4"}},
      {"type": "audio_url", "role": "reference_audio", "audio_url": {"url": "https://…/ses.wav"}}
    ],
    "omni_reference_task_type": "reference",
    "resolution": "720p",
    "ratio": "16:9",
    "duration": 12,
    "generate_audio": true,
    "output_format": "mp4",
    "return_last_frame": true
  }'
```
- Sonucu almak için: `GET …/contents/generations/tasks/<TASK_ID>`. Durumlar: queued, running, succeeded, failed, expired.
- Video `content.video_url` alanındadır. **24 saat içinde indir.**
- Görsel ve ses Base64 olarak da verilebilir: `data:image/png;base64,…`, `data:audio/wav;base64,…`. Video yalnız URL ya da asset ID ile verilir.

## 13.2 BytePlus: düzenleme ve uzatma [RESMÎ]
```json
{ "model": "dreamina-seedance-2-5-260628",
  "content": [
    {"type": "text", "text": "Video edit: remove everyone in @Video1 except the protagonist."},
    {"type": "video_url", "role": "reference_video", "video_url": {"url": "https://…/kaynak.mov"}}
  ],
  "omni_reference_task_type": "edit", "ratio": "adaptive", "duration": -1,
  "generate_audio": true, "output_format": "mov" }
```
Uzatma için: `"omni_reference_task_type": "extend"`, `"ratio": "adaptive"`, `"duration": 4–30` ya da `-1`, prompt'ta "Extend @Video1 …".

## 13.3 BytePlus: ilk-son kare [RESMÎ]
```json
{ "model": "dreamina-seedance-2-5-260628",
  "content": [
    {"type": "text", "text": "…geçişi anlatan prompt…"},
    {"type": "image_url", "role": "first_frame", "image_url": {"url": "https://…/ilk.png"}},
    {"type": "image_url", "role": "last_frame", "image_url": {"url": "https://…/son.png"}}
  ],
  "ratio": "adaptive", "duration": 5, "generate_audio": true }
```

## 13.4 BytePlus: taslak → son hâl [RESMÎ]
1. Taslak: normal istek + `"draft": true, "resolution": "480p"`.
2. Son hâl:
```json
{ "model": "dreamina-seedance-2-5-260628",
  "content": [ {"type": "draft_task", "draft_task": {"id": "<DRAFT_TASK_ID>"}} ],
  "resolution": "1080p", "output_format": "mp4" }
```

## 13.5 fal.ai [PLATFORM]
```javascript
import { fal } from "@fal-ai/client";
const result = await fal.subscribe("bytedance/seedance-2.5/reference-to-video", {
  input: {
    prompt,                              // @Image1, @Video1, @Audio1 etiketleriyle
    task: "reference",                   // auto | reference | editing | extension
    image_urls: [karakterUrl, mekanUrl],
    video_urls: [hareketUrl],
    audio_urls: [sesUrl],
    duration: "12",                      // "4"–"30" ya da "auto"
    aspect_ratio: "16:9",
    resolution: "720p",
    generate_audio: true,
    output_format: "mp4",
    return_last_frame: true
  }
});
console.log(result.data.video.url);
```
Metinden video için: `bytedance/seedance-2.5/text-to-video`. Flash için: `bytedance/seedance-2.5/flash/reference-to-video`.

---

# BÖLÜM 14: 35 ALTIN KURAL (özet)

1. Prompt İngilizce, kullanıcıyla Türkçe. Replik istenen dilde ve önünde dil etiketi.
2. Görev tipini bilerek seç. Düzenleme ve uzatmada tetik kelimesi, `adaptive` ve (düzenlemede) `-1`.
3. Etiket = tür + o türdeki sıra. Yükleme sırası ile prompt numaraları birebir aynı.
4. Her referansa tek iş ver ve neyin kopyalanmayacağını yaz.
5. Az ama doğru referans. Tavanı doldurma. Özne başına yüz yakın plan + tam boy.
6. Karakterleri ilk görünme sırasına göre yükle, en kritik dosyayı öne koy.
7. Görsellerin üzerine isim ya da yazı koyma. Görselleri çıktı çözünürlüğüne küçült.
8. Etiketli bölümler: GLOBAL STYLE en başta, AUDIO en sonda, arada zaman çizelgesi.
9. Tam saniyelik zaman aralıkları, boşluksuz. Her 3–5 sn'ye bir vuruş.
10. Her çekimde tek eylem ve tek kamera hareketi. Kesmelerde `Hard cut.`
11. Hızlı hareketi gösterme, ima et. "fast" yazma.
12. Duyguyu fiziksel davranışla yaz. Aşırı duygu kelimesi kullanma.
13. Sağ-sol, prop, ışık ve kıyafet kilitlerini her prompt'a aynen yaz.
14. Neden önce, tepki sonra. Fiziksel hareketi temas noktalarına böl, bitiş durumunu yaz.
15. Diyalog yalnız `{ }` ya da `" "` içinde. Başka yerde tırnak kullanma.
16. Klip başına tek konuşmacı ve kısa replik. Yüz orta yakın planda, kamera sabit.
17. Müzik istemiyorsan "Audio policy" bloğunu başta ve sonda kullan. "(no music)" yazma.
18. "No subtitles, no text, no logos, no watermark" satırı her zaman bulunsun.
19. Ses referansı: kuru WAV, 5–10 sn, mono, katmanlar ayrı dosyada, her dosyaya ayrı görev.
20. Ses referansı bir tariftir, kayıt değildir. Birebir zamanlama gerekiyorsa siyah video taşıyıcı kullan ve kurguda orijinal dosyayı bindir.
21. Türkçe konuşma resmî değil: sesi önce üret, siyah video taşıyıcıyla ver, kurguda bindir.
22. Pahalı işi önce 480p taslakla dene (yalnız Seedance 2.5, Flash'ta yok).
23. Düzenleme ve uzatmada girdi ve çıktı `mov`. Birleşimde önceki klipten 6, sonrakinden 1 kare kırp.
24. Karmaşık isteği adımlara böl. Bir seferde tek değişken değiştir.
25. Çıktıyı 24 saat içinde indir. Prompt, seed ve referans sırasını kaydet.

**Topluluk taramasından eklenenler:**

26. Konuşmayı yakın plana, kaosu konuşmaların arasına koy.
27. Aksanı her konuşmacı için, her çekimde aynı kelimelerle kilitle.
28. Şarkıda yalnız vokal ver, milisaniye zamanı yazma, 2–3 sn'lik çekimlerle çalış.
29. Her diyalog klibini iki yönlü Whisper kontrolünden geçir. Seedance kelime ekler.
30. Yeniden üretim geriler: önce kırp, dublaj yap ya da eski çekime dön.
31. İki başarısız yeniden yazımdan sonra sahneyi değiştir. Aynı hata iki kez çıkıyorsa başlangıç karesini düzelt.
32. Uzatmada görünüşü yeniden tarif etme. Son iki saniyeyi tarif et, bitiş durumunu ve ses kilidini yaz.
33. Video referanslarının sesini kapat. Referans videodaki kişi de kopyalanır.
34. Reddedilince aynı dosyayı tekrar gönderme. Referansları tek tek test et.
35. Platformun çözünürlük ve özellik sınırlarını başlamadan kontrol et (720p tavanı, ses kapatılamaması, referans türleri).

---

# BÖLÜM 15: KAYNAKLAR

**Resmî (ByteDance / BytePlus ModelArk):**
- [Dreamina-Seedance-2.5 serisi eğitimi](https://docs.byteplus.com/en/docs/ModelArk/2607688) ([alternatif adres](https://ai.byteplus.com/ark/region:ap-southeast-1/docs/seedance-2-5)): görev tipleri, kısıtlar, sınırlar, taslak modu, çıktı ayarları
- [Dreamina-Seedance-2.5 prompt rehberi](https://docs.byteplus.com/en/docs/modelark/seedance-2-5-prompt-guide): prompt teknikleri, SSS ve hata çözümleri, örnekler
- [Video üretim görevi oluşturma API'si](https://docs.byteplus.com/en/docs/modelark/create-video-generation-task-api): tüm parametreler
- [Seedance portre (gerçek yüz) varlık rehberi](https://ai.byteplus.com/ark/region:ap-southeast-1/docs/seedance-portrait-asset-guide)
- [Dreamina-Seedance-2.0 prompt rehberi](https://ai.byteplus.com/ark/region:ap-southeast-1/docs/seedance-2-0-prompt-guide): ses, özne ve hareket referansı kalıpları ile 2.0 SSS
- [Dreamina-Seedance-2.0 eğitimi](https://ai.byteplus.com/ark/region:ap-southeast-1/docs/seedance-2-0)
- Resmî prompt optimizasyon skill'i: `npx --yes skills@latest add "https://arkdocs-en.tos-ap-southeast-1.volces.com/skills/" --skill sd25-pe --yes`. Kullanımı: sohbete `/sd25-pe + prompt`. (Bu rehberin hazırlanmasında içeriği incelenmedi.)

**Platform belgeleri:**
- [fal.ai: Seedance 2.5 reference-to-video API](https://fal.ai/models/bytedance/seedance-2.5/reference-to-video/api) ve [fal prompt rehberi, 10 test edilmiş örnek](https://fal.ai/learn/devs/seedance-2-5-prompting-guide)
- [Higgsfield: Seedance 2.5 Complete Prompting Guide](https://higgsfield.ai/blog/seedance-2-5-prompting-guide)
- [Dreamina: How to Use Seedance 2.5](https://dreamina.capcut.com/seedance/how-to-use-seedance-2-5) ve [Dreamina fiyatlandırma](https://dreamina.capcut.com/seedance/seedance-2-5-pricing-2026)
- [Morphic: Seedance 2.5 Türkçe rehber](https://morphic.com/tr/resources/how-to/seedance-2-5-guide)

**Ses, dudak senkronu ve topluluk testleri:**
- [Vogoo: Seedance 2.5 yalnız ses modu (resmî kurumsal rehber örnekleri)](https://vogoo.ai/blog/seedance-2-5-audio-to-video)
- [Seedance.tv: Lip sync sorunları ve çözümleri](https://www.seedance.tv/blog/seedance-2-5-lip-sync-issues)
- [Voicefinder: Seedance videolarında sesi iyileştirmenin iki yolu](https://voicefinder.io/en/blog/how-to-improve-voices-in-seedance-videos)
- [Bilhaber: Seedance 2.5 ile Kling 4.0 karşılaştırması (Türkçe diyalog testi)](https://bilhaber.com/seedance-2-5-vs-kling-4-0-hangi-yapay-zeka-daha-iyi)
- [The Next Web: Seedance 2.5 duyurusu](https://thenextweb.com/news/bytedance-seedance-2-5-ai-video-4k-30-seconds)
- Bu depodaki önceki araştırmalar: `docs/01`, `docs/02`, `docs/03` (Reddit, Hacker News, 10 bölümlük AI dizisinin hata kaydı, Vidney ve CreativeEdge testleri)

**Topluluk taraması, 11 Aralık 2026 (tam liste: `docs/05-seedance-2.5-topluluk-taramasi.md`):**
- [Tonpit: Ses referansı bir iz değildir, siyah video taşıyıcı testi (7 deneme)](https://www.tonpit.com/blog/seedance-2-5-lip-sync-real-recording)
- [GenHQ: Seedance 2.5'te karakter sesini tutarlı tutmak](https://join.genhq.io/post/consistent-ai-voices-seedance-25)
- [Wireflow: Gerçek sesi Seedance 2.5 videosuna koymak (yakın plan kuralı)](https://www.wireflow.ai/blog/real-voice-seedance-2-5)
- [Zoya Anywhere: Karaktere şarkı söyletmek (vokal stem, kısa çekim)](https://zoyanywhere.com/guides/lip-sync-music-video-seedance.html)
- [movie-gen: Higgsfield ile 10 film yapan ekibin açık oyun kitabı](https://github.com/dawndrain/movie-gen) (MOVIE_LESSONS.md ve playbook_detail)
- Reddit (Arctic Shift arşivi üzerinden): [Higgsfield MCP denemesi: tek iş, 3 saatlik kuyruk, ses referansıyla ret](https://www.reddit.com/r/HiggsfieldAI/comments/1ybvvjn/) · [Seedance 2.5 ile elle kurulmuş çizgi film reklam](https://www.reddit.com/r/HiggsfieldAI/comments/1yd0uom/) · [Higgsfield'da bir ayın dersleri](https://www.reddit.com/r/HiggsfieldAI/comments/1ydwsy7/) · [Sınırsız modda her iş 3 saat](https://www.reddit.com/r/HiggsfieldAI/comments/1yglzi3/) · [Higgsfield MCP + Claude ile aile tutarlılığı](https://www.reddit.com/r/HiggsfieldAI/comments/1yc7t2h/) · [Sınırsız plan şikâyetleri](https://www.reddit.com/r/HiggsfieldAI/comments/1xwq1rz/)
- [Suggesco: Japonca repliğin bozulduğu 4 tip ve çözümleri (15 kliplik dizi)](https://suggesco.com/seedance-2-5/)
- [MindStudio: 30 sn'lik çekimler, ses seçimi ve morphing hataları](https://www.mindstudio.ai/blog/seedance-2-5-review-guide)
- [Vidney: Seedance 2.5 Flash ile 7 ilk deneme](https://vidney.ai/blog/seedance-2-5-flash-review)
- [HumanSignal: Su dökme testi, karakter sayfası ve kil önizleme](https://humansignal.com/blog/how-to-teach-a-robot-to-water-the-table/)
- [8frame: E005 hatası ve referans kadrajı](https://www.8frame.co/blog/seedance-flagged-as-sensitive-e005)
- [XiaoHu.AI: Dreamina Seedance 2.5 resmî kullanıcı kılavuzu özeti (Çince)](https://xiaohu.ai/article/dreamina-seedance-25-guide/)
- [302.AI: Seedance 2.5 kıyaslama testi ve zayıf yönler (Çince)](https://302.ai/blog/302-ai-benchmark-lab-review-on-seedance-2-5/)
- [Together AI: Seedance 2.5 hızlı başlangıç (720p ve ses sınırları)](https://docs.together.ai/docs/seedance2.5-quickstart)
- [Hacker News: Seedance 2.5 tartışması](https://news.ycombinator.com/item?id=49138302)
