# SEEDANCE 2.5 EKSİKSİZ ÜRETİM REHBERİ
**Yapay zekâ sohbetine verilmek üzere hazırlanmış tam kılavuz (görsel, video ve ses referansları dahil)**

Sürüm: 11 Aralık 2026. Temel kaynak ByteDance'in resmî BytePlus ModelArk dokümanları (Seedance 2.5 eğitimi, Seedance 2.5 prompt rehberi, API referansı, portre kuralları). Bunlara fal.ai, Higgsfield ve Dreamina belgeleri ile topluluk testleri eklendi. Kaynak listesi en sonda.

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

## 2.7 Gerçek insan yüzü kuralı [RESMÎ]
- BytePlus API'si **gerçek insan yüzü içeren görsel ve video yüklemelerini kabul etmez.** Kontrol, yüklemeyi yapanın kim olduğuna değil, görüntüdeki yüze bakar.
- Resmî çözümler:
  1. **Hazır dijital karakter kütüphanesi.** `asset://<ID>` biçiminde verilir.
  2. **Aynı hesaptaki güvenilir model çıktıları.** Son 30 gün içinde üretilmiş, **düzenlenmemiş, sıkıştırılmamış** orijinal Seedance 2.x videoları ve son kareleri ile Seedream 5.0 görselleri kabul edilir.
  3. **İzinli gerçek kişi varlığı.** Kişi doğrulaması ve onayı gerekir.
- **Asset ID'yi prompt'ta isim gibi kullanma.** Prompt'ta yine "Image 1" gibi tür+sıra numarası yazılır **[RESMÎ]**.
- **[PLATFORM]** Dreamina, Higgsfield ve fal gibi sitelerin yüz ve içerik kuralları farklıdır. Ünlü ve telifli karakter içeren istekler 2.5'te daha sık engelleniyor.
- Pratik çözüm: karakterleri bir görsel modeliyle **özgün, uydurma yüzler** olarak tasarla ve referans ver.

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
| Taslak | `draft: true`, sonra `draft_task.id` | `draft: true` → `draft_id` (14 gün) | 480p seçmek taslak üretir, sonra `draft_job_id` (7 gün) | Arayüz |
| Bit hızı | — | `bitrate_mode`: standard/high | `bitrate_mode`: standard/high | — |

**Platform notları:**
- **Dreamina/CapCut [PLATFORM]:** AI Video → model olarak Seedance 2.5 → "Omni reference" → "+" ile dosyaları ekle → prompt'ta "@" ile etiketle. Dreamina'da 5–180 sn'lik **beta uzun süre modu** var. Bu, 30 sn'lik tek üretim sınırının platforma özgü bir uzantısıdır.
- **Higgsfield [PLATFORM]:** `video_edit` modu kaynak videonun süresi kadar faturalanır. `duration` ve `aspect_ratio` bu modda yok sayılır. Referans olarak yüklenmiş dosyanın kimliği ya da önceki bir üretimin iş kimliği verilir.
- **ElevenLabs [PLATFORM]:** Model kimlikleri `bytedance-seedance-v2.5`, `-edit`, `-extend`. "@image1" etiketini elle yazma; referans parçasını prompt'ta ilgili yere yerleştir, etiketi sistem ekler. Ses referansı bağlıysa ses üretimi açık olmalı. Kapalıysa ses referansı atılır.
- **vidIQ [PLATFORM]:** 720p ve en fazla 9 görsel referans.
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
- **İkiz (kopya karakter) çıkıyorsa:** çok açılı görsel yerine tek kişilik görsel kullan ve global kısıt cümlesini ekle (Bölüm 7.8).
- **Diş ve ağız yapısı [TOPLULUK]:** Konuşacak karakterin setine dişleri gösteren bir ifade (geniş gülümseme) ekle. Aksi hâlde model ilk replikte ağzı kendisi uydurur.
- **Sabit poz [TOPLULUK]:** Yürürken çekilmiş gibi duran kaynak görseller daha çok kayıyor. Referansları sabit pozlu üret.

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
- **3D kil model (white/clay model) videosu [RESMÎ]:**
  - Basit geometrik şekillerle kurulmuş kaba bir 3D sahne kamera, hareket ve blocking'i taşır.
  - Prompt'ta neyin alınacağını yaz: `Refer to the camera movement and motion in @Video1` (ışık da alınacaksa ekle).
  - Model–karakter eşlemesi kur: `Map the man in @Image1 to the red model in @Video1.`
  - Kaba model genelde ince modelden daha iyi çalışır. Görüntüde yörünge çizgisi, koordinat ekseni ya da kamera konisi olmasın.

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

## 6.6 Önemli gerçek: ses referansı birebir kopyalanmaz
- Resmî belgeler sesi **videoyu yönlendiren bir referans** olarak tanımlar. Sesin aynen korunacağı söz verilmez.
- Testlerde model, referans sesin **zamanlamasını ve duygusunu yakından takip ediyor**, ama sesi örnek örnek kopyalamak yerine **yeniden sentezliyor** **[TOPLULUK]**.
- Sonuç: Birebir aynı ses (tam marka adı, belirli bir şarkı, belirli bir replik) gerekiyorsa:
  1. Referansla üret. Görüntü sese göre zamanlanır.
  2. **Kurguda orijinal ses dosyasını videonun altına yerleştir.** Ağız hareketleri referansın zamanlamasına göre üretildiği için büyük ölçüde oturur.
- **[TOPLULUK] püf noktası:** Bazı kullanıcılar sesi, sabit bir görselden oluşan bir videonun ses izi olarak hazırlayıp `@Video1` olarak verdi. Seedance 2.5 sesi doğrudan da kabul ettiği için bu genelde gerekmez.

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

## 6.8 Müziği gerçekten kapatmak [RESMÎ]
"No BGM" yazmak bazen yetmez. Model bazı efektleri müziğe çevirebilir. Prompt'un **başına** şu politikayı koy ve **sonunda tekrarla**:

```
Audio policy (applies to all shots): The soundtrack contains only the specified spoken dialogue plus [ambience] at a low, constant level. Absolute silence otherwise. No music, BGM, score, instrumental, melody, soundtrack, synth, ambient pad, drone, swelling tone, crescendo, musical build, or stinger at any moment.
```

Yine de müzik gelirse kurguda vokal ayırma (stem separation) ile müziği temizle. Bu yöntem efektleri de götürür.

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
| **A: Ses önce** | Türkçe repliği önce bir seslendirme aracında (ElevenLabs vb.) üret ve kuru WAV olarak indir → `@Audio1` olarak ver → prompt'a repliği ve `voice timbre and timing follow @Audio1` yaz → **kurguda orijinal WAV'ı videonun altına koy.** | Replik birebir doğru olmalıysa (dizi, reklam). **En güvenli yol.** |
| **B: Doğrudan dene** | `speaks Turkish, natural Istanbul accent: {kısa replik}` + Bölüm 6.7 kuralları. Kısa bir klipte (480p taslak) test et, kelimesi kelimesine dinle. | Kısa ve basit repliklerde |
| **C: Sonradan dublaj** | Videoyu diyalogsuz ya da İngilizce üret → kurguda Türkçe seslendirme ekle → gerekirse ayrı bir dudak senkronu aracı kullan. | Konuşan yüz küçükse ya da uzaktaysa |
| **D: Hikâyeyi görselle anlat** | Diyalogu en aza indir, duyguyu oyunculuk ve sesle ver. | Her zaman iyi bir önlem |

- Her Türkçe repliği **kelimesi kelimesine** kontrol et. Ses ile dudakları m, b ve p seslerinde ayrıca kontrol et.
- **Prompt'un geri kalanı İngilizce kalır.** Sadece replik Türkçe yazılır.
- Türkçe karakterleri (ç, ğ, ı, İ, ö, ş, ü) olduğu gibi yaz. Çeviriyi parantez içinde ekleme. Ekleme, iki dilin karışmasına ve altyazıya yol açabilir.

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
- [ ] Pahalı işse önce taslak.

**İzlerken** (bir kez sesli, bir kez sessiz, bir kez yarım hızda):
- [ ] Yüzler, vücut oranları ve kıyafetler bütün çekimlerde aynı mı?
- [ ] Taraf değişti mi? Prop durumu değişti mi? Kopya karakter var mı?
- [ ] Kesmeler planlanan yerde mi, fazladan kesme var mı?
- [ ] Replikler kelimesi kelimesine doğru mu? Ağız m, b ve p seslerinde kapanıyor mu? Doğru kişi mi konuşuyor?
- [ ] İstenmeyen müzik, altyazı, yazı ya da logo çıktı mı?
- [ ] Abartılı mimik ya da parlayan göz var mı?
- [ ] Arka plandaki figüranlar şekil değiştirdi mi?
- [ ] Son 1–2 saniyede görüntü ya da ses bozulması var mı? (Kurguda kırpılabilir.)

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

# BÖLÜM 14: 25 ALTIN KURAL (özet)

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
20. Ses referansı birebir kopyalanmaz. Birebir ses gerekiyorsa kurguda orijinal dosyayı bindir.
21. Türkçe konuşma resmî değil: sesi önce üret, referans ver, kurguda bindir.
22. Pahalı işi önce 480p taslakla dene (yalnız Seedance 2.5, Flash'ta yok).
23. Düzenleme ve uzatmada girdi ve çıktı `mov`. Birleşimde önceki klipten 6, sonrakinden 1 kare kırp.
24. Karmaşık isteği adımlara böl. Bir seferde tek değişken değiştir.
25. Çıktıyı 24 saat içinde indir. Prompt, seed ve referans sırasını kaydet.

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
