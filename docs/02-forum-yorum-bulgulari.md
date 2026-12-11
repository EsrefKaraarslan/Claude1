# Forum ve Kullanıcı Yorumu Bulguları

*Tarama tarihi: 29 Kasım 2026. Bu dosya `01-arastirma-uretim-rehberi.md`'yi tamamlar. İlk rehber resmî kaynaklara dayanıyordu. Bu dosya gerçek kullanıcıların ne yaşadığını derliyor.*

## Taranan yerler ve erişim durumu
| Kaynak | Durum |
|---|---|
| **OpenAI Developer Community** (forum) | ✅ Okundu. GPT Images 2.6 şikâyet başlığı, 26–27 Kasım 2026. |
| **Hacker News** | ✅ Okundu. Seedance 2.5 başlığında 248 yorum, ayrıca fiyat başlığı. |
| **Reddit** | ❌ Doğrudan erişimi ve Anthropic'in arama aracını engelliyor. Bu yüzden Reddit yorumlarını derleyen iki inceleme okundu (Virse, Leadde). |
| **X (Twitter)** | ⚠️ Giriş istiyor. Arama özetlerinden içerik üretici dizileri okundu. |
| **Trustpilot** (Higgsfield) | ⚠️ Doğrudan erişim 403 verdi. Arama özetlerinden yorumlar okundu. |
| **Ekşi Sözlük, Technopat, DonanımHaber, r10, wmaraci** | ❌ Ekşi 403 verdi. Diğerlerinde bu konuda sonuç çıkmadı. Türkçe tartışma neredeyse tamamen YouTube'da. |
| **YouTube (Türkçe)** | ⚠️ Video başlıkları ve arama özetlerindeki yorumlar okundu. |
| **GitHub / Higgsfield topluluk dosyaları** | ✅ Okundu. OSideMedia'nın Seedance 2.5 skill dosyası (Eylül 2026). |
| **Bağımsız test blogları** | ✅ Okundu. Vidney ilk deneme testleri (26 Kasım 2026), Flixly GPT Image karşılaştırması, getstarrd hata sınıflandırması. |

---

## 🔴 1. GPT Image 2.6'da kullanıcıların bildirdiği gerileme (çok güncel)
**OpenAI forumu, 26–27 Kasım 2026.** Başlığın adı: "Severe decline in image quality and character consistency after Images 2.6". Kullanıcı yorumları:

> "Loss of facial identity consistency: The system no longer reliably preserves the same person's facial features when using reference images or making edits."

> "Requests to change one specific element can alter unrelated details that were already correct."

> "Repeated corrections often make the images progressively worse rather than better."

> "Photorealistic images of people … frequently have eyes of different sizes, crossed eyes, and problems with body proportions."

- Bunu 4 farklı kullanıcı doğruluyor ve hepsi **2.5'in daha iyi olduğunu** söylüyor.
- MindStudio incelemesine göre 2.6, aynı prompt'u araya giren bir dil modeliyle "yorumluyor". Bu da şablon kullananlar için **tekrarlanabilirliği bozuyor**.
- Karşı görüş: Flixly'nin bağımsız testinde **2.6 Sunburst** altı çekimlik bir kısa filmde yüzü, çilleri ve kaş yarasını en iyi koruyan model oldu. 2.5 Sunburst ona çok yakın kaldı, 2.0 yüzü kaydırdı.

**➜ Ne yapmalı:**
- İlk testte **aynı anchor ve aynı prompt ile 2.6 Sunburst ve 2.5 Sunburst'ü yan yana dene.** Argo'da 2.5 varsa onu yedek olarak tut.
- **Düzelte düzelte gitme.** Kullanıcılar ardışık düzeltmelerin görseli kötüleştirdiğini söylüyor. Her düzeltmeyi **orijinal anchor'dan** başlat.
- Gözleri ve vücut oranlarını kontrol listesine ekle (farklı boyutta göz, şaşılık).
- Bir GitHub kaydına göre OpenRouter'ın 2.6 yolu referans görsel desteklemiyor, OpenAI'nin doğrudan edits uç noktası ise çalışıyor. Argo hangi yoldan bağlanıyorsa **referansın gerçekten gönderildiği** test edilmeli.

---

## 🔴 2. Higgsfield Unlimited: kullanıcıların gerçek deneyimi
**Trustpilot yorumları (arama özetleri):**
- Unlimited üretimleri saatlerce "In queue" durumunda bekliyor. Bir kullanıcı **tek videonun yaklaşık 2 saat sürdüğünü**, bir gün hiçbir üretimin bitmediğini yazıyor.
- Higgsfield'ın yardım merkezi Unlimited'ın daha yavaş, paylaşımlı bir kuyrukta çalıştığını kabul ediyor. Kullanıcılar bunun kayıt sırasında açıkça söylenmediğinden şikâyetçi.
- **Tamamlanmış ama kötü çıkan üretim için kredi iadesi yok.** Krediler yalnızca iş "Failed" durumunda biterse geri veriliyor. Bazı kullanıcılar başarısız üretimlerde bile iade alamadığını yazıyor.
- Olumsuz yorumlar özellikle Seedance 2.5 Unlimited kampanyaları etrafında yoğunlaşıyor. Genel puan yaklaşık 4/5.
- Başka bir platformda (Artlist) Unlimited yalnızca T2V ve I2V için geçerli, **R2V (referanslı mod) yine kredi harcıyor**. Higgsfield'da da hangi modların sınırsız olduğu kontrol edilmeli.

**Türkçe YouTube yorumları:**
- Dikey dizi eğitim videosunun altındaki bir yorum, "para kazanmadan önce Higgsfield kredisine para yatırmak gerekiyor ve krediler çoğu zaman boşa gidiyor" diyor.
- Türk bir içerik üreticisi "kredi şu an çok pahalı" diyor.

**➜ Ne yapmalı:**
- Unlimited'ı **toplu ve gece kuyruğu** gibi düşün: bir üretim yaklaşık 2 saat sürebilir ve aynı anda sadece 1 iş çalışır. Günlük üretim kapasitesi buna göre planlanmalı.
- Unlimited'da başarısızlığın para maliyeti yok, ama **zaman maliyeti** var. Bu yüzden "tek seferde doğru" yine kritik.

---

## 🟠 3. Seedance 2.5: Reddit derlemeleri ve Hacker News yorumları

### Güçlü yanlar (topluluğun genel görüşü)
- **Diyalog, oyunculuk ve sakin süreklilik** en güçlü alanlar. 30 saniyelik konuşma sahneleri iyi tutuyor.
- **Video referansı en değerli özellik.** Bir yaratıcı kendi çektiği oyunculuk ve konum videosunu referans verip pozisyon, derinlik ve performansı aktarmış. Zor bir hareketi paragraf yazarak anlatmak yerine **telefonla 5–10 saniyelik bir kaba çekim** yapıp video referansı olarak vermek mümkün.
- 2.5 **yönetilmek istiyor.** 2.0 eksik detayları kendisi dolduruyordu, 2.5 açık talimat bekliyor. "İki kişi kavga ediyor" yazmak yetmez. Her karakterin ne yaptığı tek tek yazılmalı.

### Zayıf yanlar ve şikâyetler
- **Hızlı aksiyon ve dövüş** sahnelerinde 2.5, 2.0'dan daha yumuşak ve okunaksız. Yüz, kıyafet ve hareket kenarlarında detay kayboluyor.
- **Arka plandaki kişiler** 30 saniyelik bir klibin sonunda şekil değiştiriyor ve kopyalanmış figüranlar çıkıyor. Ana karakter sabit kalsa bile bu oluyor.
- **Vücut oranları** çekimler arasında değişebiliyor. Yalnızca yüz değil boy, siluet ve aksesuarlar da kontrol edilmeli.
- **Fiziksel etkileşim** zayıf: bir nesneyi kavramak, birine dokunmak, bir şeyi uzatmak. Kimlik tutsa bile etkileşim bozulabiliyor.
- **Moderasyon** öngörülemiyor. 2.0'ın kabul ettiği gerilim ve aksiyon prompt'ları 2.5'te reddedilebiliyor.
- HN yorumcularının gördüğü genel kusurlar:
  - "flash cut salad", yani istenmeden yapılan hızlı kesmeler
  - "unprompted YouTube-face acting", yani istenmemiş abartılı YouTuber mimikleri
  - bir çekimde kutulu, sonraki çekimde açık duran hediye gibi **prop sürekliliği** hataları
  - arka planda yanlış yönde giden trafik
- HN'de bir yorum dikkat çekiyor: "Aksiyon affedicidir, hızlı kesmeler hataları gizler. Dram ise zordur, izleyici her detayı takip eder." **Mini dizinin dram ağırlıklı olması daha fazla özen gerektiriyor.**

### Tek seferde doğru almak için topluluğun önerileri
1. **İşe göre böl, sadece uzunluğa göre değil** (Higgsfield "AI Love Stories" eğitimi). Aksiyon ile diyaloğu, fizik ile performansı **ayrı üretimlerde** yap.
   - 30 saniyelik bir sahne tek prompt'ta tutsa bile "vuruşlar aceleye geldi" denip **3 × 15 saniyeye** bölünmüş.
2. **Diyalog yalnızca ses bölümünde yer almalı.** Eylem tarifinde tırnak içinde bir şey yazılırsa model onu **seslendirir**.
   - Örneğin `bakışıyla "sen de mi?" diyor` yazılırsa bu cümle sesli söylenir.
   - Bunun yerine görünen davranışı yaz: "çenesi sertleşiyor, gözlerini ayırmıyor".
3. **Parantezin içine "no music" yazma.** `()` müzik kanalı olarak okunuyor ve `(no music)` bir müzik komutu sanılabiliyor. Yasağı düz metinle yaz: `NO BGM. No music.`
4. **Türkçe diyalogdan önce dil satırı ekle:** `CHARACTER 1 speaks Turkish: "..."`. Bu yazılmazsa model Çince ya da İngilizce konuşturabiliyor.
5. **Diyaloğun uzunluğunu klip süresine uydur.** 21 saniyelik bir içerik 15 saniyeye sıkıştırılınca konuşma hızlanıyor ve senkron bozuluyor. 4 saniyelik bir klipte ikinci replik zaten sığmıyor (Vidney testi).
6. **Zaman damgaları kare hassasiyetinde değildir.** Süreyi kabaca paylaştırırlar. Kesin zamanlama kurguda yapılır.
7. **Karakter sheet'ine güçlü bir ifade ekle:** kızgın ya da geniş gülümseyen bir yüz. Model ancak böyle karakterin **diş yapısını ve yüz dinamiğini** öğrenir. Bu yapılmazsa ilk replikte ağzı kendisi uydurur.
8. **Referans görsele karakter adı yazdırma.** Etiketle çağırma ve numara kullan. Aynı öznenin birden fazla görünümünü "tek özne" olarak tanıt, yoksa model karakteri kopyalar (OSideMedia).
9. **Her referans için korunma derecesini yaz:**
   - **tam koru:** yüz, yapı, kıyafet
   - **kısmen koru:** "ceket ve yara kalsın, saç değişebilir"
   - **özellik aktar:** "bu kumaşın dokusunu Mira'nın paltosuna uygula"
   - **gevşek rehber**
10. **Referansın neyi getirmemesi gerektiğini de yaz:** "Image 1'in arka planını ve ışığını yok say". Bir fotoğraf arka planını ve ışığını da beraberinde getirir (Higgsfield topluluk blogu).
11. **Arayüz ayarıyla çelişen şeyi prompt'a yazma.** Örneğin ışığı bir seçici belirliyorsa prompt'ta ayrıca tarif etme.
12. **"Yürürken çekilmiş" kaynak fotoğraf kötü kayıyor**, sabit poz verilmiş fotoğraf çok iyi tutuyor. Storyboard karelerini **sabit pozlu** üret.
13. **Gizli yeniden tasarım kelimelerinden kaçın:** "becomes heroic", "more cinematic", "ages", "transforms". Bunlar yüzü, kıyafeti ve yaşı değiştirmeye davet ediyor (Elser).

### Hata sınıflandırması: hangi durumda tekrar denemeli, hangisinde denememeli? (getstarrd)
| Belirti | Sınıf | Doğru tepki |
|---|---|---|
| Çıktı referansı tamamen görmezden geldi | **Bağlantı hatası** (parametre adı yanlış ya da referans prompt'ta etiketlenmemiş) | Prompt'u değil API alanlarını kontrol et. Bazı API'ler bilinmeyen alanları sessizce yok sayar ve istek T2V'ye düşer. |
| Yanlış referans kullanıldı (mekân karakter oldu) | **Numaralama hatası** | Referanslar **her tür içinde yükleme sırasına** göre numaralanır, görsel, video ve ses ayrı sayılır (`docs/04`, Bölüm 5.1). *(11 Aralık 2026'da düzeltildi.)* Sırayı ve etiketleri yeniden kontrol et. |
| Aynı "Internal Error" 3 kez hızlıca geldi | **Gizli moderasyon reddi** | **Tekrar deneme.** Girdiyi değiştir ya da başka model kullan. |
| Hareket bulanık ya da çarpık | "fast" gibi kelimeler | Hız kelimesini çıkar, yavaş ve net bir eylem yaz. |
| Ortası aceleye gelmiş | Vuruş yapısı yok | Zaman aralıklarıyla vuruşları yaz. |

### Türkçe ve yabancı dil diyaloğu (ilk denemeden ölçülmüş)
- **Vidney, 26 Kasım 2026, Seedance 2.5 Flash, 7 test, her biri tek deneme:**
  - 7 testten 6'sı bitti, 1'i içerik kontrolünde reddedildi (ücret alınmadı).
  - Japonca "へい、お待ち！" repliği "はい、お待ち" olarak çıktı, yani **ilk kelime değişti.**
  - Ekrandaki "OPEN" tabelası doğru yazıldı.
  - Son kare hedef kareye çok yakın çıktı (SSIM 0.972).
  - Ortalama süre yaklaşık 102 saniye (kredili kuyruk).
  - Vardıkları sonuç: "**Sahne birebir bir replik okumasına bağlıysa o repliği ayrı kaydetmeyi planlayın.**"
- Bu bulgu Japon CreativeEdge raporuyla örtüşüyor: düşük başarı oranı, değişen diyalog.
- Türkçe için yayımlanmış bir kullanıcı testi **bulunamadı.**

---

## 🟢 4. YouTube para kazanma kuralları (AI mini dizi için)
- YouTube Temmuz 2026'da kurallarını netleştirdi (TechCrunch). Aşağıdaki **inauthentic content (özgün olmayan içerik)** türleri para kazanamıyor:
  - genel ya da tekrarlayan içerik
  - rahatsız edici içerik
  - hassas konularda konuşan yapay zekâ karakterleri
- **Yapay zekâ kullanmak tek başına sorun değil.** YouTube "kendi icat ettiğin bir karakteri ve hikâyeyi görselleştirmek" için yapay zekâ kullanmayı açıkça kabul edilebilir sayıyor.
- **Risk:** "Net bir anlatı yayı ya da mantıklı ilerleyişi olmayan, birbiriyle tutarsız AI kliplerini art arda dizen" videolar "rahatsız edici içerik" sayılabiliyor. Bu da **tutarlılığın sadece kalite değil, gelir meselesi** olduğunu gösteriyor.
- Şablonla seri üretilmiş, birbirinin aynısı bölümlerden kaçınılmalı. Her bölümde gerçek bir hikâye ilerlemesi olmalı.

---

## Özet: ilk rehbere eklenen yeni kurallar
1. GPT Image 2.6 ile 2.5 Sunburst'ü ilk testte karşılaştır. Düzeltmeleri hep orijinal anchor'dan başlat.
2. Karakter sheet'ine dişleri gösteren güçlü bir ifade ekle.
3. Diyalog yalnızca AUDIO bölümünde ve tırnak içinde olsun. Eylem tarifinde tırnak kullanma.
4. Müzik yasağını düz metinle yaz (`NO BGM`). Parantez içine yazma.
5. Aksiyon ile diyaloğu ayrı üret. Dram sahnelerini 15 saniyede tut.
6. Storyboard karelerini sabit pozla üret. Yürüme anı yakalanmış fotoğraf kullanma.
7. Bir sahnede en fazla 2–3 kişi olsun ve arka plan kalabalığı az olsun (figüranlar şekil değiştiriyor).
8. Kontrol listesine prop sürekliliği, vücut oranları ve göz simetrisi eklendi.
9. Aynı hata 3 kez geldiyse tekrar deneme, girdiyi değiştir.
10. Unlimited kuyruğunda bir üretim yaklaşık 2 saat sürebilir. Üretim takvimi buna göre planlanmalı.

---

## Kaynaklar
**Forumlar ve kullanıcı yorumları**
- [OpenAI Developer Community: Severe decline in image quality and character consistency after Images 2.6](https://community.openai.com/t/severe-decline-in-image-quality-and-character-consistency-after-images-2-6/1421287)
- [Hacker News: Seedance 2.5 (248 yorum)](https://news.ycombinator.com/item?id=49138302)
- [Hacker News: Tell HN: Seedance 2.5 API Pricing](https://news.ycombinator.com/item?id=49170050)
- [Hacker News: Seven first-attempt tests of Seedance 2.5 Flash](https://news.ycombinator.com/item?id=50663060)
- [Trustpilot: Higgsfield AI Reviews](https://www.trustpilot.com/review/higgsfield.ai?page=6)
- [X: beechinour, how to prompt seedance 2.5](https://x.com/beechinour/article/2085364884154560549)
- [X: HaniaAi12, Seedance 2.5 zaman damgalı prompt örneği](https://twitter.com/HaniaAi12/status/2104897685212086725)
- [Higgsfield topluluk blogu (FR): Prompt engineering Seedance 2.5](https://higgsfield.ai/@kev_loirpel/blogs/prompt-engineering-seedance-2-5-arr-tez-de-d-crire-commencez-r-aliser?from=%2Fcommunity%2Fblogs)
- [GitHub: OSideMedia higgsfield-seedance-2-5 SKILL.md](https://github.com/OSideMedia/higgsfield-ai-prompt-skill/blob/main/skills/higgsfield-seedance-2-5/SKILL.md)
- [GitHub issue: OpenRouter'da GPT Image 2.6 referans desteği](https://github.com/marcusquinn/aidevops/issues/40135)

**Reddit derlemeleri ve bağımsız testler**
- [Virse: Seedance 2.5 Reddit Review](https://www.virse.ai/blog/seedance-2-5-reddit-review)
- [Leadde: Seedance 2.5 Reddit Review](https://leadde.ai/blog/seedance-2-5-reddit-review)
- [Vidney: Seedance 2.5 Flash, 7 ilk deneme testi](https://vidney.ai/blog/seedance-2-5-flash-review)
- [Flixly (DEV): GPT Image 2.6 vs 2.5 vs 2.0 karakter tutarlılığı](https://dev.to/flixly/gpt-image-26-vs-25-vs-20-character-consistency-and-real-results-mbn)
- [MindStudio: ChatGPT Images 2.6 vs 2.5](https://www.mindstudio.ai/blog/chatgpt-images-2-6-review)
- [Getstarrd: Seedance not following prompt, nedenler](https://www.getstarrd.app/blog/seedance-not-following-prompt)
- [AI Captain: Seedance 2.5, henüz kanıtlanmış bir üretim standardı değil](https://aiaicaptain.nl/en/learn/seedance-2-0-en-de-vraag-naar-2-5)
- [Elser: Why Seedance 2.5 character keeps changing](https://www.elser.ai/news/why-seedance-2-5-character-keeps-changing)

**Türkçe kaynaklar**
- [YouTube: Tek Başıma Dizi Çektim! Yapay Zeka ile Dikey Dizi](https://www.youtube.com/watch?v=sVPI1wd1vc0)
- [YouTube: SINIRSIZ Yapay Zeka Video Üretimi (Seedance 2.5)](https://www.youtube.com/watch?v=OjtRw-A1HLY)
- [YouTube: Claude ve Higgsfield Entegrasyonu](https://www.youtube.com/watch?v=ABea_LumI8M)
- [Teknoblog: Higgsfield yapay zekâ dizileri platformu](https://www.teknoblog.com/higgsfield-yapay-zeka-dizileri-platformu-izleyici-oylari/)

**YouTube politikası**
- [TechCrunch: YouTube clarifies policies around AI slop](https://techcrunch.com/2026/07/20/youtube-clarifies-policies-around-ai-slop-and-upsetting-videos/)
