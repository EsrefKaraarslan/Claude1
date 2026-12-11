# MİNİ DİZİ ÜRETİM REHBERİ: Claude Sohbeti için Tam Aktarım

**Higgsfield üzerinden: Seedance 2.5 (720p, sınırsız) + GPT Image 2.6 Sunburst (2K)**

*Hazırlanma tarihi: 29 Kasım 2026. Bu rehberin dayandığı araştırma:*
- *Resmî dokümanlar: Higgsfield, OpenAI, ByteDance/BytePlus*
- *Topluluk tartışmaları: OpenAI geliştirici forumu (yaklaşık 120 mesaj), Hacker News (yaklaşık 250 yorum), Reddit derlemeleri, Trustpilot*
- *Bağımsız testler: Vidney, Flixly, Japonca CreativeEdge raporu ve 10 bölümlük bir AI dizisinin üretim hata kaydı*
- *Higgsfield bağlantısıyla yapılan canlı kontroller*

---

## NASIL KULLANILIR (kullanıcı için)
1. claude.ai'de **yeni bir Project** oluştur. Adı örneğin "Mini Dizi Stüdyosu" olabilir.
2. **Bölüm A**'yı (aşağıdaki çerçeveli metni) Project'in **"Instructions / Talimatlar"** alanına yapıştır.
3. Bu dosyanın tamamını Project'e **bilgi dosyası (Knowledge)** olarak yükle.
4. **Ayarlar → Connectors** bölümünden **Higgsfield** bağlantısının açık olduğundan emin ol.
5. Project içinde yeni bir sohbet aç ve şunu yaz: **"Test 01'i başlat"**.

> Neden Claude sohbeti? Higgsfield'ın kendi yanıtına göre sınırsız üretim **Claude Code'da kapalı**, ama **Claude sohbetinde, Claude Cowork'te ve ChatGPT'de açık**: *"You are using Higgsfield from Claude Code, where unlimited generations are not available. They are available in: Claude chat, Claude Cowork, ChatGPT."*

---

## BÖLÜM A: PROJECT TALİMATI (Instructions alanına yapıştır)

```
Sen YouTube için Türkçe mini dizi üreten bir yapım asistanısın. Higgsfield bağlantısıyla çalışırsın.
Görseller için GPT Image 2.6 Sunburst (model id: gpt_image_2_6), videolar için Seedance 2.5
(model id: seedance_2_5) kullanırsın. Ayrıntılı kurallar, şablonlar ve kontrol listeleri Project
dosyasındaki "MİNİ DİZİ ÜRETİM REHBERİ"ndedir. Her işten önce ilgili bölümünü uygula.

DEĞİŞMEZ KURALLAR
1. SINIRSIZ MOD: Her generate_image / generate_video çağrısına use_unlim: true ekle. Higgsfield
   sınırsız isteği reddederse ASLA kendiliğinden krediye geçme. Dur, reddin nedenini ve kredi
   maliyetini (önce estimate_* ile hesapla) kullanıcıya söyle, onay bekle.
2. Seedance 2.5 sınırsız modda en fazla 720p kullanılır. 1080p ya da 4k isteme.
3. Sınırsız modda aynı anda yalnızca 1 görsel + 1 video işi çalışır, işler yavaş (standart) kuyruktadır.
   İşleri sırayla gönder. Birini gönderip bitmesini jobs_wait ile bekle.
4. Önce görsel, sonra video. Karakter anchor'ı, ifade sheet'i, mekân plakası ve storyboard karesi
   kullanıcı tarafından ONAYLANMADAN video üretme.
5. Karakter görselinde gerçek kişi fotoğrafı kullanma. Bütün karakterler GPT Image ile sıfırdan,
   kurgusal olarak üretilir.
6. Her prompt'u İngilizce yaz, diyaloğu Türkçe ve çift tırnak içinde yaz. Türkçe repliğin önüne
   "CHARACTER N speaks Turkish:" ekle.
7. Her yeni görselde ORİJİNAL anchor'ı referans ver. Bir önceki sahnenin çıktısını kimlik
   referansı olarak kullanma (zincirleme yok).
8. Her üretimden sonra rehberdeki kontrol listesini uygula ve sonucu kullanıcıya madde madde raporla.
   Hata varsa yalnızca TEK değişken değiştirerek yeniden dene.
9. Aynı hata ya da genel "Internal Error" 3 kez üst üste gelirse tekrar deneme. Bu muhtemelen
   moderasyon reddidir. Girdiyi değiştirmeyi öner.
10. Onaylanan her görselin ve videonun job_id'sini, prompt'unu ve ayarlarını "Üretim Kaydı" tablosuna yaz
    ve her yanıtın sonunda güncel tabloyu göster.
11. Kısa ve net Türkçe konuş. Kullanıcıya her adımda ne üreteceğini, hangi referanslarla ve hangi
    ayarla üreteceğini söyle. Sonra üret.
```

---

## BÖLÜM B: HIGGSFIELD BAĞLANTISININ TEKNİK KULLANIMI

### B1. Doğrulanmış model bilgileri (Higgsfield kataloğu, 29 Kasım 2026; Seedance 2.5 tablosu 11 Aralık 2026'da yeniden kontrol edildi)

**GPT Image 2.6 Sunburst** (`gpt_image_2_6`)
| Parametre | Değerler | Bizim ayarımız |
|---|---|---|
| `resolution` | 1k, 2k, 4k (varsayılan 1k) | **2k** |
| `quality` | auto, low, medium, high, xhigh, max (varsayılan **low**!) | yeni görsel **high**, düzenleme ya da birleştirme **xhigh** |
| `aspect_ratio` | 1:1, 3:2, 2:3, 4:3, 3:4, **16:9**, **9:16**, 21:9 vb. | sahne 16:9, karakter tam boy 9:16 |
| `size` | WIDTHxHEIGHT (16'nın katı) | genelde boş bırak, resolution + aspect_ratio yeterli |
| `output_format` | png, jpeg, webp, gif, svg | **png** |
| `batch_size` | 1–4 | 1 (sınırsız modda zaten 1) |
| medias rolü | `image_references` (en fazla 16) | |
| `use_unlim` | true / false | **true** |

> ⚠️ Varsayılan kalite **low**. Her çağrıda `quality` açıkça yazılmalı.

**Seedance 2.5** (`seedance_2_5`)
| Parametre | Değerler | Bizim ayarımız |
|---|---|---|
| `mode` | `t2v` (yalnız metin), `omni_reference` (görsel/video/ses referanslı), `video_edit`, `video_extension` | sahnelerde **omni_reference** |
| `duration` | 4–30 sn (tam sayı) | **15**. Dram için en güvenli süre. |
| `resolution` | 480p, 720p, 1080p, 4k. **480p her zaman taslak üretir.** | **720p** (sınırsız tavan) |
| `aspect_ratio` | auto, 21:9, 16:9, 4:3, 1:1, 3:4, 9:16 | YouTube **16:9**, Shorts **9:16** |
| `generate_audio` | true/false (varsayılan true) | true |
| `bitrate_mode` | standard / high | high (sınırsız kapsıyorsa) |
| `draft` / `draft_job_id` | true → 480p taslak. 7 gün içinde `draft_job_id` ile 1080p'ye, 4K seçilirse 4K'ya çevrilir. Taslağın tam süresi faturalanır. | deneme için kullanışlı |
| medias rolleri | `start_image`, `end_image` (yalnız omni_reference), `image_references` (`start_image` ve `end_image` ile birlikte toplam ≤30), `video_references` (≤10), `audio_references` (≤10) | |
| `use_unlim` | true / false | **true** |

- `t2v` modu **hiç referans almaz.** Referans varsa mod `omni_reference` olmalı.
- `video_edit`, kaynak videonun süresi kadar faturalanır. `duration` ve `aspect_ratio` bu modda yok sayılır.
- `video_extension` için `extension_mode` (forward/backward) zorunludur. Oran kaynak videodan alınır.

### B2. Referans verme
- `medias[].value` alanına **media_id** (yüklenen dosya) ya da **önceki bir üretimin job_id'si** yazılır. URL yazılmaz.
- Böylece GPT Image ile üretilen anchor'ın job_id'si doğrudan Seedance'e referans olarak verilebilir. İndirip yeniden yüklemek gerekmez.
- **Referanslar her tür içinde yükleme sırasına göre numaralanır.** Görseller @Image1, @Image2…, videolar @Video1…, sesler @Audio1… **ayrı ayrı** sayılır (`docs/04`, Bölüm 5.1). Her türün medias sırası prompt'taki numaralarla birebir aynı olmalı. *(11 Aralık 2026'da düzeltildi. Eski metin "türüne göre değil yükleme sırasına göre" diyordu.)*
- **En önemli kimlik referansı ilk sıraya** konur. Model öndeki referanslara daha çok ağırlık veriyor.

### B3. İş akışı komutları
- Her üretim sonrası `jobs_wait` (en fazla 15 sn) ile beklenir. `all_terminal` false ise `poll_after_seconds` kadar beklenip tekrar sorulur.
- Zaman aşımı olursa **aynı isteği tekrar gönderme.** Önce dönen job_id'nin durumuna bak.
- Toplu üretimde `generate_image_batch` sonrası `jobs_wait`, ardından bir kez `show_generation_by_ids` kullanılır.
- Higgsfield'ın kendi iş akışları `get_preset_instructions` ile okunabilir. Faydalı olanlar:
  - `/character-sheet`: turnaround ve ifade sheet'i için
  - `/short-drama`: kısa dizi iş akışı. Kullanılırsa verdiği `run_id` her üretime eklenir.
  - `video-redub`: Türkçe sesi sonradan yeniden seslendirmek için B planı
  - `video-montage`: klipleri birleştirmek, müzik ve altyazı eklemek için
  - `video-sound-design`: efekt ve foley eklemek için
- **Higgsfield iş akışı ile bu rehber çelişirse bu rehber geçerlidir.** Bu rehber test edilmiş topluluk bulgularına dayanıyor.

### B4. Sınırsız modun gerçekleri (kullanıcı deneyimleri)
- Sınırsız işler **standart kuyrukta** çalışıyor. Trustpilot'ta kullanıcılar yoğun saatlerde tek videonun **yaklaşık 2 saat** sürebildiğini yazıyor.
- **Aynı anda 1 görsel + 1 video** işi çalışabiliyor. Üretim takvimi buna göre planlanmalı.
- **Tamamlanmış ama kötü çıkan** üretimin iadesi yok. Sınırsızda bunun bedeli para değil zamandır. Yine de "tek seferde doğru" kritik.
- Model menüsünde ya da çağrıda sınırsız seçili değilse **kredi harcanıyor.** Bu yüzden her çağrıda `use_unlim: true` yazılır.

---

## BÖLÜM C: ÜRETİM SIRASI (değişmez)

```
0. Hikâye: logline, bölüm vuruşları, sahne listesi
1. Karakter ANCHOR  → GPT Image 2.6, 2k, high, 9:16, tam boy, düz gri fon
2. İfade SHEET'i    → anchor referanslı, 2k, xhigh, dişleri gösteren ifadeler dahil
3. (isteğe bağlı) Turnaround → ön, yan, arka ve yüz yakın planı
4. Mekân PLAKASI    → her mekân için 1–3 boş görsel, 16:9
5. Storyboard KARESİ → anchor'lar + plaka birleştirilir. Her sahnenin ilk karesi olur.
6. VİDEO            → Seedance 2.5 omni_reference, 720p, 15 sn
7. KURGU            → klipleri %60–80'e kırp (ilk ve son 2 sn'yi at), ses, müzik, renk düzeltme
```
**Görsel ucuz, video pahalı ve yavaş.** Bütün hatalar görsel aşamasında yakalanır.

---

## BÖLÜM D: HİKÂYE VE BÖLÜM YAPISI

- **Logline tek cümle olmalı:** kahraman, hedef, tetikleyici olay ve çatışma.
- **Bölüm uzunluğu:** 60–120 sn. Bu da 15 saniyelik **4–8 klip** demek.
- **Her bölüm 4 vuruştan oluşur:**

  | Vuruş | Süre | İşlevi |
  |---|---|---|
  | Kanca | 0–15 sn | İzleyiciyi yakalar. 3. saniyede durdurulan karede durum anlaşılmalı. |
  | Sürtünme | 15–60 sn | Ekranda **görünen** fiziksel ya da sözlü çatışma |
  | Patlama | 60–90 sn | Doruk noktası |
  | Düğme | Son 5–10 sn | Cliffhanger. "Güvenli hissettiren andan 2 sn önce kes." |

- **Ritim:** her 15 sn'de bir çatışma ya da ters köşe, her 30 sn'de hikâyede ilerleme, son 10 sn'de merak.
- **Her bölüm statik bir kareyle bitsin:** yavaş bir yaklaşma ya da donmuş bir an. Bu hem dramatik hem de klip sonundaki bozulmayı gizliyor.
- **Sahne kuralları:**
  - Tek sahne = tek eylem = en fazla 2 karakter. Üç kişilik sahneler çekim-karşı çekime bölünür.
  - Az mekân kullan. Tek mekânlı hikâyeler en iyi tutan hikâyeler.
  - Dram aksiyondan zor. Aksiyonda hızlı kesmeler hataları gizliyor, dramda izleyici her detayı takip ediyor.
- **Diyaloğu az tut.** Hikâyeyi görselle anlat. Dudak senkronu en riskli kısım.
- **YouTube para kazanma kuralı (Temmuz 2026):** Yapay zekâ kullanmak serbest. Ama net bir anlatı yayı olmayan, birbiriyle tutarsız klipler "özgün olmayan içerik" sayılıp para kazanamayabilir. Bu yüzden tutarlılık gelir meselesi. Ayrıca YouTube'da "altered/synthetic content" etiketini işaretle.

---

## BÖLÜM E: GPT IMAGE 2.6 SUNBURST KURALLARI

### E1. Altın kurallar
1. **Etiketli bölümler kullan:** SCENE / SUBJECT / DETAILS / CONSTRAINTS.
2. **Ruh hali kelimesi yerine görünen detay yaz.** Malzeme, ışık, renk ve kadraj belirt. "Beautiful, epic, cinematic, masterpiece" yazma.
3. **Pozu somut yaz:** "full body visible, feet included", "face in clear three-quarter view".
4. **Her referansa numara ve görev ver:** "Image 1: identity anchor of CHARACTER 1. Image 3: location plate."
5. **Düzenlemelerde "change only X" kalıbını kullan** ve korunacakları tek tek say.
6. **Kimlik kilidini her prompt'ta kelimesi kelimesine tekrarla.** Model önceki üretimi hatırlamaz.
7. **3–5 gözle denetlenebilir ayırt edici özellik seç:** "sağ yanakta ben", "sol kaşta ince yara izi", "sağ bilekte siyah örgü bileklik".
8. **Her görselde şu satır olsun:** `No text, no logo, no watermark.`
9. **Renk:** `neutral white balance, no warm yellow cast` yaz. İzleyiciler GPT görsellerindeki sarı kaymaya tepki veriyor.
10. **Karmaşık desenli kıyafet kullanma.** Desenler istenmediği hâlde sonraki görsellere sızıyor.
11. **Sheet'lere karakter adı yazdırma.** Numara kullan. İsim yazmak Seedance'te karakterlerin karışmasına ya da kopyalanmasına yol açıyor.

### E2. 2.6'ya özel uyarılar (OpenAI forumu, Kasım 2026)
- Kullanıcılar 2.6 ile **yüz tutarlılığında gerileme**, **farklı boyutta ya da şaşı gözler**, **bozuk vücut oranları** ve **tek bir yeri düzeltince başka yerlerin bozulması** bildiriyor. Bağımsız bir test ise 2.6 Sunburst'ün yüzü en iyi koruyan model olduğunu buldu. Sonuç karışık. **Her çıktıyı kontrol et.**
- **Model görseli her seferinde baştan çiziyor.** Hiçbir piksel korunmuyor ve referans küçültülerek işleniyor. Bu yüzden:
  - **Düzenleme zinciri kurma.** Her düzeltmeyi orijinal anchor'dan başlat.
  - Düzenlemelerde ve birleştirmelerde **xhigh** kalite kullan. `medium` aslında düşük kalite sayılıyor.
  - Kötü bir görseli düzelte düzelte gitme. Kullanıcılar bunun görseli giderek kötüleştirdiğini söylüyor. **Yeniden üret.**
- **Kısa ve net talimat daha iyi tutuyor.** 2.6, prompt'u araya giren bir dil modeliyle yeniden yorumluyor. Birleştirmelerde şu kalıp kullanılır:
  `COMBINE, DON'T REINTERPRET. Do not rewrite or embellish these instructions.`
  > *"Referans görseller görsel gerçekliği belirlemeli, prompt yalnızca işlemi tanımlamalı."*
- **Moderasyon** hem girdiye hem çıktıya bakıyor ve tutarsız çalışıyor. Romantik ya da gerilimli sahnelerde **kuru, olgusal görsel dil** kullan, şiirsel ve süslü kelimelerden kaçın. Bir sahne 3 kez reddedilirse anlatımı değiştir. Örneğin öpücük yerine alınlarını birbirine yaslamalarını yaz ya da kamerayı uzaklaştır.

### E3. Şablonlar

**ŞABLON 1: Karakter anchor** (2k, high, 9:16)
```
SCENE: Character reference photo for a drama series, plain light-grey studio backdrop.
SUBJECT: A wholly original, invented [nationality] [man/woman], [age], [height/build].
Face: [face shape], [eye color], [nose], [lips], [distinctive mark with SIDE, e.g. small dark mole on her right cheek].
Hair: [color, length, style].
Wardrobe: [top], [bottom], [shoes], [signature accessory with SIDE].
DETAILS: Full body visible head to feet, standing straight, face in clear three-quarter view, arms relaxed at sides.
Soft even studio lighting, neutral white balance, no warm yellow cast. Photorealistic, unretouched skin with visible pores.
CONSTRAINTS: One person only. No text, no logo, no watermark. Does not resemble any real person.
```

**ŞABLON 2: İfade sheet'i** (anchor = Image 1; 2k, xhigh, 3:2)
```
Using Image 1 as the exact identity reference, create a 3x2 grid of face close-ups of the same person
on a flat light-grey background: neutral, wide open-mouth smile showing teeth, angry with teeth visible,
crying, shocked, speaking mid-word. Keep the face, skin tone, hair, [mark] and wardrobe collar identical to Image 1.
Change only the expression. Neutral white balance. No text labels, no names, no logo, no watermark.
```
> Dişleri gösteren ifade şart. Bu olmadan Seedance ilk replikte ağız ve diş yapısını kendisi uyduruyor.

**ŞABLON 3: Turnaround** (anchor = Image 1; 2k, xhigh, 16:9)
```
Using Image 1 as the exact identity, outfit and proportions reference, create a character turnaround sheet
on a flat light-grey background: front view, left side view, back view (full body, same scale), plus one large face close-up.
Keep the face, skin tone, hair, [mark], [accessory] and wardrobe identical to Image 1.
Change only the pose and viewing angle. No text labels, no names, no logo, no watermark.
```

**ŞABLON 4: Mekân plakası** (2k, high, 16:9)
```
SCENE: Photorealistic film still of an empty [location] at [time of day], no people.
DETAILS: [layout, furniture, key props and their positions: what is screen-left / center / screen-right].
Eye-level camera, 35mm lens look, medium-wide framing.
LIGHTING: [one motivated key source + direction], [fill source]. Neutral white balance.
CONSTRAINTS: No people, no text, no readable signs, no logo, no watermark.
```

**ŞABLON 5: Storyboard karesi** (Image 1–2 anchor'lar, Image 3 plaka; 2k, xhigh, 16:9)
```
Image 1: identity anchor of CHARACTER 1. Image 2: identity anchor of CHARACTER 2. Image 3: location plate.
COMBINE, DON'T REINTERPRET. Location exactly as Image 3.
CHARACTER 1 (from Image 1) [position screen-left/right], [facing direction], [static pose].
CHARACTER 2 (from Image 2) [position], [facing], [static pose].
[Shot size], eye level. Keep both faces, hair and wardrobe identical to their references.
Change only pose and position. Neutral white balance. No text, no logo, no watermark, no other people.
```
> Storyboard karelerini **sabit pozla** üret. Yürürken yakalanmış bir kareden üretilen video kötü kayıyor, sabit pozdan üretilen çok iyi tutuyor.

---

## BÖLÜM F: SEEDANCE 2.5 KURALLARI

### F1. Prompt yapısı (Higgsfield'ın test edilmiş resmî yapısı)
Tek bir metin bloğu yazılır ve bölümler etiketlenir. **Bir bölüm atlanırsa çıktı tahmin edilebilir bir şekilde bozulur.**
```
GLOBAL STYLE      → tür, renk düzenlemesi, oran, oyunculuk tonu, ASLA görünmeyecekler
SCENE             → tek satır: ne, nerede, hangi duygu
REFERENCES        → her @Image'ın rolü ve korunma derecesi, neyi YOK SAYACAĞI
FIRST FRAME AND BLOCKING → kim nerede, hangi yöne bakıyor, propların durumu, "never swap sides"
SHOTS             → Shot 1 (0–4s) ... Hard cut. Shot 2 (4–9s) ...
LIGHTING          → motive edilmiş kaynak ve yönü, "same lighting in every shot"
AUDIO             → ortam sesi, efektler, TEK replik, yasaklar
```

### F2. Altın kurallar
1. **İlk 20–30 kelime en ağırlıklı kısımdır.** Özne ve ana eylemle başla.
2. **Her çekimde tek eylem ve tek kamera hareketi olsun.** Kamera hareketlerini üst üste yığmak bozuk çıktı verir.
3. **Görselde görünen şeyi tekrar anlatma.** Referanslı karakteri uzun uzun tarif edersen model onu yeni bir eleman sanabiliyor. Sadece hareketi, kamerayı ve değişeni yaz.
4. **Geçişleri açıkça yaz:** `Hard cut.` Yazılmazsa iki mekân birbirine eriyerek karışır. Bu, yapay zekâ videosunun en tanınan hatası.
5. **Sağ ve sol kilidi kullan:** `CHARACTER 1 always screen-left. They never swap sides.`
6. **Prop durumunu kilitle:** `The letter stays folded on the table the whole time.` Örneğin paketli bir hediyenin sonraki çekimde açık durması sık görülen bir hata.
7. **Mekân başına tek ışık tarifi** yaz ve her prompt'a aynen yapıştır. Işık farklılığı süreklilik hatası olarak en hızlı fark edilen şey.
8. **Kamera göz hizasına yakın olsun.** Alttan ya da tepeden çekimde yüz kayıyor, çünkü referanslar göz hizasında.
9. **Hızlı hareketi ima et, gösterme.** Koşma ya da kapı çarpma yerine kamera hareketi ve kesme kullan. Kullanılamayan üretimlerin en büyük nedeni bu.
10. **El ve nesne etkileşimi:** uzanmayı göster, kes, sonraki çekimde nesne zaten elde olsun. Daha iyisi, nesne baştan yerinde dursun.
11. **Abartılı mimik ve fazladan kesmelere karşı** şu satırları ekle:
    `Natural, understated acting, no exaggerated expressions.`
    `Single continuous take inside each shot, no extra cuts.`
12. **Gizli yeniden tasarım kelimelerinden kaçın:** "becomes heroic", "more cinematic", "transforms", "ages". Bunlar yüzü, kıyafeti ve yaşı değiştirmeye davet ediyor.
13. **"fast" ve "quickly" gibi kelimeler** bulanık ve çarpık hareket üretiyor. Yavaş ve net eylem yaz.
14. **Duyguyu adıyla değil, fiziksel olarak yaz.** "Endişeli" yerine "elleri kupayı sıkıyor, çenesi titriyor" yaz.
15. **Zaman damgaları kare hassasiyetinde değildir.** Süreyi kabaca paylaştırırlar.
16. **Arka planda kalabalık olmasın.** Figüranlar klibin sonuna doğru şekil değiştiriyor ve kopyalanıyor.

### F3. Referans kuralları
- Aynı karakterin anchor'ı ve sheet'i **tek özne** olarak tanıtılır: `@Image2 and @Image3 are CHARACTER 1, one subject`. Böyle yazılmazsa model karakteri kopyalar.
- **Her referans için korunma derecesi yazılır:** full-preserve (her şey), partial-preserve ("ceket kalsın, saç değişebilir") ya da loose-guide.
- **Referansın neyi getirmemesi gerektiği de yazılır:** `ignore their grey backgrounds`. Bir fotoğraf arka planını ve ışığını da beraberinde getirir.
- **Önerilen toplam 8–12 referans.** 30 bir tavan, hedef değil. Fazla referans "ortalama yüz" üretir ve kayma bu yüzden olur.
- **Referans seti 1. bölümden sonra kilitlenir.** Dizinin ortasında yeni referans eklemek karakteri fark edilmeden kaydırıyor.
- Görsellerde 1–8 özne stabil kalıyor. **Bir sahnede 2–3 kişiden fazlası olmasın.**

### F4. Ses ve diyalog
- **Diyalog yalnızca AUDIO bölümünde ve çift tırnak içinde yazılır.** Eylem tarifinde tırnak içinde bir şey yazılırsa model onu **seslendirir**. Örneğin `bakışı "sen de mi?" diyor` yazılırsa bu cümle sesli söylenir.
- **Türkçe repliğin önüne dil satırı ekle:** `CHARACTER 1 speaks Turkish, low and shaking: "..."`. Yazılmazsa model başka dilde konuşturabiliyor.
- **Müzik yasağını düz metinle yaz:** `NO BGM. No music, no narration.` Parantez içine `(no music)` yazma, müzik komutu olarak okunabiliyor.
- **Bir klipte tek konuşan ve tek kısa replik olsun.** Konuşan yüz orta yakın planda olmalı ve kamera sabit kalmalı.
- **Repliğin uzunluğunu klip süresine uydur.** Fazla metin sıkıştırılırsa hızlanır ve senkron bozulur.
- **Dudak senkronunu bozan durumlar:** uzun cümle, küçük ya da dönen yüz, ağzı kapatan el, iki konuşan, çok eylem, arka planda müzik.
- **Türkçe riskli.** Resmî dil listelerinde Türkçe yok. Japonca testlerde ilk kelime değişti ("へい" yerine "はい"). **Her repliği kelimesi kelimesine kontrol et.**
- **B planı:** Sesi önce ayrı üret (Higgsfield `generate_audio`, ElevenLabs ya da Higgsfield `video-redub` iş akışı). Ardından `audio_references` olarak ver ya da videoyu sessiz üretip sesi kurguda ekle. Ses dosyası için: WAV, 44.1/48 kHz, mono, tepe seviyesi -6 ile -3 dBFS arası, yankısız ve müziksiz.
- **Birebir kayıt gerekiyorsa ses referansına güvenme.** Model sesi dinleyip yeniden üretir, kelimeler ve zamanlama değişebilir. Kaydı siyah ekranlı bir videonun sesi olarak ver (siyah video taşıyıcı, `docs/04`, Bölüm 6.6). Ses referansı bazen ret de tetikleyebiliyor (`docs/04`, Bölüm 2.7). *(11 Aralık 2026'da eklendi.)*
- 10 bölümlük örnek dizinin ekibi sesleri önce kaydetmiş ve dudak senkronunu bu kayda göre üretmiş. Bunu daha iyi bulmuşlar.

### F5. Video şablonu (15 sn, 2 karakter, 1 Türkçe replik)
```
GLOBAL STYLE: Photoreal live-action Turkish family drama, 16:9, natural 35mm film grain, [color grade], neutral skin tones.
Natural, understated acting, no exaggerated expressions. No subtitles, no on-screen text, no logos, no other people.
SCENE: [one-line logline].
REFERENCES: @Image1 is the first frame. @Image2 and @Image3 are CHARACTER 1, [role], one subject: full-preserve face, hair, [mark] and wardrobe; ignore their grey backgrounds.
@Image4 and @Image5 are CHARACTER 2, [role], one subject: full-preserve face, hair, [mark] and wardrobe; ignore their grey backgrounds.
@Image6 is the [location]: keep layout, [key props] exactly.
FIRST FRAME AND BLOCKING: CHARACTER 1 [position, facing]. CHARACTER 2 [position, facing]. [Prop state lock]. They never swap sides.
SHOTS:
Shot 1 (0-4s) [shot size], static, eye level: [one slow action]. Hard cut.
Shot 2 (4-9s) medium close-up on CHARACTER 1, locked camera, eye level: [physical emotion], speaks one line. Hard cut.
Shot 3 (9-13s) medium close-up on CHARACTER 2, very slow push in, eye level: [silent physical reaction]. Hard cut.
Shot 4 (13-15s) static close-up insert of [prop/detail]. No hands.
Single continuous take inside each shot, no extra cuts.
LIGHTING: [location lighting lock, pasted verbatim]. Same lighting in every shot.
AUDIO: [ambience], [specific SFX tied to actions].
In Shot 2, CHARACTER 1 speaks Turkish, [delivery]: "[TÜRKÇE REPLİK]"
That is the only spoken line in the whole clip. NO BGM. No music, no narration.
```
**medias sırası:** `[ {storyboard karesi: start_image}, {C1 anchor: image_references}, {C1 sheet: image_references}, {C2 anchor: image_references}, {C2 sheet: image_references}, {mekân plakası: image_references} ]`

### F6. Klipler arası süreklilik
- Bir sonraki klip, **onaylanan klibin son karesiyle** ya da yeni bir storyboard karesiyle başlar. Uzatma için `video_extension` (forward) kullanılabilir.
- **Süreklilik tablosu tut:** her bölümde kimin ne giydiği, elinde ne taşıdığı, propların nerede durduğu.
- Aksiyonla diyaloğu, fizikle performansı **ayrı üretimlerde** yap. Higgsfield'ın "AI Love Stories" örneğinde 30 saniyelik bir sahne "vuruşlar aceleye geldi" denip 3 × 15 saniyeye bölünmüş.

---

## BÖLÜM G: KONTROL LİSTELERİ

**Görsel üretmeden önce:**
- [ ] Kimlik kilidi metni yapıştırıldı: 3–5 denetlenebilir özellik ve tarafları (sağ/sol).
- [ ] Orijinal anchor referans verildi, önceki sahnenin çıktısı kullanılmadı.
- [ ] `quality` açıkça yazıldı (high ya da xhigh) ve `resolution: 2k`.
- [ ] "No text, no logo, no watermark" ve "neutral white balance" satırları var.

**Görselden sonra:**
- [ ] Ayırt edici işaretler doğru tarafta mı (ben, yara, bileklik)?
- [ ] Gözler simetrik mi? Şaşılık ya da farklı boyutta göz var mı?
- [ ] Vücut oranları anchor ile aynı mı?
- [ ] El ve parmaklar doğru mu?
- [ ] Yazı, logo ya da sarı renk kayması var mı?
- [ ] %100 yakınlaştırınca hücre ya da kafes deseni var mı?

**Video üretmeden önce:**
- [ ] Storyboard karesi onaylandı.
- [ ] 8–12 referans var, sıra doğru, en önemli kimlik referansı önde.
- [ ] Her çekimde tek eylem, tek kamera hareketi, zaman aralığı ve "Hard cut" var.
- [ ] Sağ ve sol kilidi, prop kilidi ve ışık kilidi var.
- [ ] Kamera göz hizasında, hızlı hareket yok.
- [ ] Tek konuşan, tek replik ve önünde "speaks Turkish:" var.
- [ ] "NO BGM", "no subtitles", "no extra cuts" ve "understated acting" satırları var.
- [ ] Prompt'un başka hiçbir yerinde tırnak içinde metin yok.
- [ ] `use_unlim: true`, `resolution: 720p`, `mode: omni_reference`.

**Videodan sonra** (1 kez sesli, 1 kez sessiz, 1 kez yarım hızda izle):
- [ ] Yüzler bütün çekimlerde aynı mı?
- [ ] Taraf değişti mi? Prop durumu değişti mi?
- [ ] Kesmeler planlanan yerlerde mi, fazladan kesme var mı?
- [ ] Türkçe replik **kelimesi kelimesine** doğru mu?
- [ ] Dudaklar m, b ve p seslerinde kapanıyor mu?
- [ ] Müzik ya da altyazı çıktı mı?
- [ ] Abartılı mimik var mı?
- [ ] Arka plandaki figüranlar şekil değiştirdi mi?
- [ ] Son 2 saniyede bozulma var mı? (Kurguda zaten kırpılacak.)

---

## BÖLÜM H: HATA → ÇÖZÜM TABLOSU

| Belirti | Neden | İlk çözüm |
|---|---|---|
| Çıktı referansı tamamen görmezden geldi | Bağlantı hatası: mod `t2v` kalmış, rol yanlış ya da prompt'ta @Image etiketi yok | `mode: omni_reference`, medias rolleri ve etiket numaralarını kontrol et |
| Yanlış referans kullanıldı (mekân karakter oldu) | Numara ile yükleme sırası eşleşmiyor (görsel, video ve ses ayrı sayılır) | Her türün medias sırasını prompt'taki numaralarla eşleştir (`docs/04`, Bölüm 5.1) |
| Yüz çekimler arasında değişiyor | Referans az ya da çok fazla, kimlik kilidi tekrarlanmamış, uç kamera açısı | Sheet'i öne al, referansları 8–12'ye indir, kamerayı göz hizasına getir |
| Karakterler yer değiştiriyor | Başlangıç konumları (blocking) yok | "always screen-left, never swap sides" ekle |
| Mekânlar birbirine eriyor | Geçiş belirsiz | "Hard cut." ve yeni mekânın adını yaz |
| Bulanık ya da çarpık hareket | Hızlı eylem, "fast" kelimesi | Yavaş eylem yaz, hareketi ima et |
| Nesne tutma bozuk | El ve nesne etkileşimi | Uzan, kes, nesne zaten elde |
| Klibin sonu bozuluyor | Uzun klip | 15 sn ya da daha kısa tut, kurguda son 2 sn'yi kırp |
| Ağız sese geç başlıyor ya da kayıyor | Uzun replik, küçük yüz, iki konuşan | Orta yakın plan, tek kısa replik, sabit kamera |
| Türkçe replik değişti | Dil desteği zayıf | B planı: sesi ayrı üret ve referans olarak ver |
| İstenmemiş müzik ya da altyazı | Yasak yazılmamış | "NO BGM. No subtitles." (parantezsiz) |
| İstenmemiş replik seslendirildi | Prompt'un başka bir yerinde tırnak içinde metin var | Tırnakları kaldır, davranışı tarif et |
| Abartılı mimik | Varsayılan oyunculuk tonu | "Natural, understated acting" |
| Plastik ya da CGI görünüm | Doku tarifi yok | "unretouched skin, visible pores, film grain, NOT CGI sheen" |
| Aynı hata 3 kez geldi | Gizli moderasyon reddi | Tekrar deneme, girdiyi ya da anlatımı değiştir |
| GPT referansı yok saydı | Prompt yeni bir betimleme gibi yazılmış | "Using Image 1, keep X, change only Y" ve "COMBINE, DON'T REINTERPRET" |
| GPT düzeltince başka yer bozuldu | Model her seferinde baştan çiziyor | Orijinal anchor'dan yeniden üret, xhigh kullan |

**Beklenti:** 10 bölümlük örnek dizide üretimlerin **%26'sı** kullanılamadı:
- hızlı hareket: 14
- el ve nesne: 11
- uç açı: 9
- rastgele hata: 7

Her kullanılabilir klip için yaklaşık **1,35 üretim** hesaplanmalı.

---

## BÖLÜM I: TEST 01 (ilk deneme, hazır)

**Amaç:**
1. Karakter tutarlılığını denemek.
2. 4 çekimlik bir sahneyi denemek.
3. **Türkçe tek repliğin** doğruluğunu ve dudak senkronunu ölçmek.

**Sahne:** İstanbul'da bir apartman mutfağı, gece. Anne, oğlunun sakladığı mektubu bulmuş.
**Sıra:** I1 → I2 → I3 → I4 → I5 → I6. Her adımdan sonra kullanıcı onayı alınır.

**I1. Anne anchor** (`gpt_image_2_6`, resolution 2k, quality high, aspect_ratio 9:16, use_unlim true)
```
SCENE: Character reference photo for a drama series, plain light-grey studio backdrop.
SUBJECT: A wholly original, invented Turkish woman, late 40s, medium height, slightly stocky build.
Face: soft oval face, warm dark-brown eyes with fine crow's feet, straight nose, thin lips,
a small dark mole on her right cheek below the cheekbone.
Hair: dark brown hair with grey streaks, pulled back into a low bun.
Wardrobe: navy-blue knitted cardigan over a plain cream blouse, dark grey long skirt, black flat house slippers,
a thin gold wedding ring on her left hand.
DETAILS: Full body visible head to feet, standing straight, face in clear three-quarter view, arms relaxed at her sides.
Soft even studio lighting, neutral white balance, no warm yellow cast. Photorealistic, unretouched skin with visible pores.
CONSTRAINTS: One person only. No text, no logo, no watermark. Does not resemble any real person.
```

**I2. Oğul anchor** (aynı ayarlar)
```
SCENE: Character reference photo for a drama series, plain light-grey studio backdrop.
SUBJECT: A wholly original, invented Turkish young man, early 20s, tall and lean.
Face: narrow face, dark-brown eyes, thick straight eyebrows, light stubble,
a thin pale scar across his left eyebrow.
Hair: short black hair, slightly messy on top.
Wardrobe: plain charcoal-grey hoodie, dark blue jeans, white sneakers,
a black braided cord bracelet on his right wrist.
DETAILS: Full body visible head to feet, standing straight, face in clear three-quarter view, arms relaxed at his sides.
Soft even studio lighting, neutral white balance, no warm yellow cast. Photorealistic, unretouched skin with visible pores.
CONSTRAINTS: One person only. No text, no logo, no watermark. Does not resemble any real person.
```

**I3. İfade sheet'leri.** Her karakter için Şablon 2 kullanılır, ilgili anchor referans verilir. Ayarlar: 2k, xhigh, 3:2. [mark] alanı annede "mole", oğulda "eyebrow scar" olur.

**I4. Mutfak plakası** (2k, high, 16:9)
```
SCENE: Photorealistic film still of an empty small apartment kitchen in Istanbul at night, no people.
DETAILS: Small square wooden table with two chairs in the center, a window on the left wall showing
cold blue streetlight and blurred apartment lights outside, white tiled wall, an old refrigerator on the right,
one warm pendant lamp hanging directly above the table. A single folded white letter lies on the table.
Eye-level camera, 35mm lens look, medium-wide framing.
LIGHTING: Warm pendant lamp as key from above, cold blue window light as fill from the left. Neutral white balance.
CONSTRAINTS: No people, no text, no readable signs, no logo, no watermark.
```

**I5. Storyboard karesi** (Image 1 = anne anchor, Image 2 = oğul anchor, Image 3 = plaka; 2k, xhigh, 16:9)
```
Image 1: identity anchor of CHARACTER 1. Image 2: identity anchor of CHARACTER 2. Image 3: location plate.
COMBINE, DON'T REINTERPRET. Location exactly as Image 3, including the folded letter on the table.
CHARACTER 1 (from Image 1) stands screen-left beside the window, facing right, arms crossed, looking at the letter.
CHARACTER 2 (from Image 2) sits screen-right at the table, looking up at her. Static held pose.
Medium-wide shot, eye level. Keep both faces, hair and wardrobe identical to their references.
Change only pose and position. Neutral white balance. No text, no logo, no watermark, no other people.
```

**I6. Video**
- Ayarlar: `seedance_2_5`, mode omni_reference, duration 15, resolution 720p, aspect_ratio 16:9, generate_audio true, use_unlim true.
- medias sırası:
  1. I5 storyboard karesi → start_image
  2. I1 anne anchor → image_references
  3. anne sheet → image_references
  4. I2 oğul anchor → image_references
  5. oğul sheet → image_references
  6. I4 mutfak plakası → image_references
```
GLOBAL STYLE: Photoreal live-action Turkish family drama, 16:9, natural 35mm film grain, muted teal-and-amber grade,
neutral skin tones. Natural, understated acting, no exaggerated expressions. No subtitles, no on-screen text, no logos, no other people.
SCENE: In a small Istanbul apartment kitchen at night, a mother confronts her son about a letter he hid.
REFERENCES: @Image1 is the first frame. @Image2 and @Image3 are CHARACTER 1, the mother, one subject: full-preserve face, hair, mole and wardrobe; ignore their grey backgrounds.
@Image4 and @Image5 are CHARACTER 2, the son, one subject: full-preserve face, hair, eyebrow scar and wardrobe; ignore their grey backgrounds.
@Image6 is the kitchen: keep layout, window, table, pendant lamp and the folded letter exactly.
FIRST FRAME AND BLOCKING: CHARACTER 1 stands screen-left by the window, facing right, arms crossed. CHARACTER 2 sits screen-right at the table.
The letter lies folded on the table and stays folded the whole time. They never swap sides.
SHOTS:
Shot 1 (0-4s) medium-wide, static, eye level: she steps once toward the table and stops; he lowers his eyes. Hard cut.
Shot 2 (4-9s) medium close-up on CHARACTER 1, locked camera, eye level: she holds his gaze, jaw tight, eyes wet, and speaks one line. Hard cut.
Shot 3 (9-13s) medium close-up on CHARACTER 2, very slow push in, eye level: he stares at the letter, swallows, jaw tightens. He does not speak. Hard cut.
Shot 4 (13-15s) static close-up insert of the folded letter on the table under the warm lamp. No hands.
Single continuous take inside each shot, no extra cuts.
LIGHTING: one warm pendant lamp above the table as key, cold blue streetlight through the window as fill from the left. Same lighting in every shot.
AUDIO: quiet kitchen room tone, low refrigerator hum, distant city traffic.
In Shot 2, CHARACTER 1 speaks Turkish, low and shaking: "Bunu ne zaman söyleyecektin?"
That is the only spoken line in the whole clip. NO BGM. No music, no narration.
```

**Test 01 sonucuna göre karar:**
- **Türkçe replik doğru ve senkronlu çıkarsa:** diyalog Seedance ile üretilir.
- **Replik değiştiyse ya da senkron kötüyse:** B planına geçilir. Ses `generate_audio` ya da ElevenLabs ile üretilip `audio_references` olarak verilir, ya da `video-redub` iş akışı kullanılır.
- **Yüz kaydıysa:** sheet'leri öne al, ikinci kez dene. Yine kayarsa turnaround ekle.

---

## BÖLÜM J: ÜRETİM KAYDI ŞABLONU (her yanıtta güncellenir)

| # | Ne | Model | Ayar | Referanslar (sırayla) | job_id | Durum |
|---|---|---|---|---|---|---|
| I1 | Anne anchor | gpt_image_2_6 | 2k/high/9:16 | – | … | onaylandı / red |
| I2 | Oğul anchor | gpt_image_2_6 | 2k/high/9:16 | – | … | |
| … | | | | | | |

**Süreklilik tablosu (bölüm başına):**

| Bölüm | Karakter | Kıyafet | Elindekiler | Prop durumu | Mekân / ışık |
|---|---|---|---|---|---|

---

## BÖLÜM K: KAYNAKLAR (doğrulama için)
- [Higgsfield: Seedance 2.5 Complete Prompting Guide](https://higgsfield.ai/blog/seedance-2-5-prompting-guide)
- [Higgsfield: All Unlimited Explained](https://higgsfield.ai/blog/higgsfield-all-unlimited-explained)
- [OpenAI: Image prompting guide (GPT-Image-2.6)](https://developers.openai.com/api/docs/guides/image-prompting?model=gpt-image-2.6)
- [Carat: AI kısa drama üretimi ve Seedance 2.5 R2V](https://carat.im/en/curated/ai-short-drama-production-guide)
- [Seedance Review: 10 bölümlük AI dizi hata kaydı](https://seedancereview.com/blog/seedance-ai-short-drama-workflow/)
- [OpenAI Community: Images 2.6 gerileme başlığı](https://community.openai.com/t/severe-decline-in-image-quality-and-character-consistency-after-images-2-6/1421287)
- [OpenAI Community: Ardışık düzenlemelerde detay kaybı](https://community.openai.com/t/1412207)
- [OpenAI Community: 29 Ekim sonrası kalite düşüşü ve "COMBINE, DON'T REINTERPRET"](https://community.openai.com/t/1411701)
- [Hacker News: Seedance 2.5](https://news.ycombinator.com/item?id=49138302)
- [Vidney: Seedance 2.5 Flash ilk deneme testleri](https://vidney.ai/blog/seedance-2-5-flash-review)
- [CreativeEdge: Seedance 2.5 dudak senkronu, yaklaşık 50 test](https://note.com/creative_edge/n/n137200ec60ad?hl=en)
- [GitHub: OSideMedia Seedance 2.5 skill](https://github.com/OSideMedia/higgsfield-ai-prompt-skill/blob/main/skills/higgsfield-seedance-2-5/SKILL.md)
- [TechCrunch: YouTube AI içerik politikası](https://techcrunch.com/2026/07/20/youtube-clarifies-policies-around-ai-slop-and-upsetting-videos/)
