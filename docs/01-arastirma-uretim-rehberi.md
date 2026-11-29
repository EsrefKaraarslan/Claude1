# YouTube Mini Dizi Üretim Rehberi: Seedance 2.5 + GPT Image 2.6 Sunburst

*Araştırma tarihi: 29 Kasım 2026. Kaynaklar: Higgsfield'ın resmî rehberleri, OpenAI'nin resmî görsel prompt rehberi, BytePlus/ByteDance belgelerini aktaran üretim rehberleri, kullanıcı test raporları (Japonca, Korece, İngilizce) ve GitHub prompt kütüphaneleri. Kaynak listesi en sonda.*

> **İngilizce forum bulguları (2. tur):** [`03-ingilizce-forum-bulgulari.md`](03-ingilizce-forum-bulgulari.md). Burada 10 bölümlük bir AI dizisinin hata kaydı (%26 kullanılamayan üretim), OpenAI forumundaki düzenleme ve moderasyon dersleri ve Hacker News yorumları var.
>
> **Forum ve kullanıcı yorumu bulguları için:** [`02-forum-yorum-bulgulari.md`](02-forum-yorum-bulgulari.md). Kullanıcılar Kasım 2026 sonunda GPT Image 2.6'da karakter tutarlılığının gerilediğini bildiriyor. Ayrıca Unlimited kuyruğunda bekleme süreleri ve Seedance'te sık görülen hatalar burada.

---

## 0. Başlamadan önce 3 kritik uyarı

### ⚠️ 1. Higgsfield "Sınırsız" API'de geçerli değil
Higgsfield'ın kendi sayfasına göre sınırsız mod **yalnızca higgsfield.ai web uygulamasında** çalışıyor:

> "Generations through MCP, CLI, Supercomputer, Canvas, Plugins, or internal features like Presets, Apps, and Studios always deduct credits, regardless of unlimited status."

- "Argo" bir API ya da anahtar ile çalışan aracı bir servisse, üretimler **sınırsız paketten değil, kredi ya da para bakiyesinden** düşer.
- Sınırsız modda **aynı anda yalnızca 1 video üretimi** yapılabiliyor, üretimler standart kuyruğa giriyor ve yoğun saatlerde yavaşlıyor.
- Model menüsündeki **"Unlimited" düğmesi açık değilse** sınırsız paket aktif olsa bile kredi harcanıyor. Higgsfield bunu en sık yapılan hata olarak gösteriyor.
- Seedance 2.5 sınırsız modda **720p** ile sınırlı. Klip süresi plana göre değişiyor: giriş planlarında 10 saniye, en üst planda 30 saniye.

→ **Karar:** Argo'nun ne olduğunu netleştirmemiz gerekiyor. Bu bir API anahtarı mı, yoksa web hesabını kullanan bir otomasyon mu?

> **✅ Doğrulandı (29 Kasım 2026, Higgsfield MCP'nin kendi yanıtı):** "You are using Higgsfield from Claude Code, where unlimited generations are not available. They are available in: Claude chat, Claude Cowork, ChatGPT."
> - Seedance 2.5 ve GPT Image 2.6 sınırsız moda uygun modeller (`supports_unlim: true`).
> - Higgsfield MCP bağlantısı **Claude Code'da her zaman kredi harcıyor.**
> - Aynı bağlantı **claude.ai sohbetinde, Claude Cowork'te ve ChatGPT'de** sınırsız çalışıyor. higgsfield.ai web sitesinde de Unlimited düğmesi açıkken sınırsız.

### ⚠️ 2. Türkçe diyalog Seedance 2.5'te garanti değil
- Resmî ve yarı resmî dil listelerinde Türkçe görünmüyor. Listelenen diller: İngilizce, Çince, Japonca, Korece, İspanyolca, Fransızca, Almanca, Portekizce, Rusça ve Arapça.
- Japon bir kullanıcı yaklaşık 50 test yaptı. Raporuna göre kendi dilinde "telaffuz ve tonlama dengesiz, **diyaloğun içeriği bile sık sık değişiyor**, başarı oranı düşük."
- **Önerim:** Türkçe dudak senkronunu önce 5 saniyelik bir testle deneyelim. Tutmazsa iki yedek yol var:
  - **(a)** Sesi ayrı üretip (ElevenLabs) referans ses olarak vermek.
  - **(b)** Seedance'i diyalogsuz, yalnızca ortam sesiyle üretmek. Diyalog kurgu aşamasında eklenir. Sahne, ağzın az göründüğü açılardan kurgulanır.

### ⚠️ 3. Gerçek insan yüzü referans olarak kullanılamıyor
BytePlus'ın resmî belgesine göre gerçek insan yüzü içeren fotoğraflar referans olarak kabul edilmiyor. Bu yüzden **bütün karakterleri GPT Image 2.6 ile sıfırdan, tamamen kurgusal olarak üretmeliyiz.** Bu bizim akışımıza zaten uygun.

---

## 1. Doğru üretim sırası (araştırmadaki ortak akış)

Kaynakların hepsi aynı sırada birleşiyor. **Görsel ucuz, video pahalı.** Bu yüzden her şey önce görselde onaylanır.

```
1. Hikâye ve bölüm planı (beat'ler)
2. Karakter ANCHOR görseli   → GPT Image 2.6 Sunburst, 2K, tam boy, sade fon
3. Karakter SHEET'leri        → turnaround (ön/yan/arka + yüz yakın) + ifade sheet'i
4. Mekân plakaları            → her mekân için 1–3 boş mekân görseli
5. Storyboard kareleri         → her çekim için ilk kare (karakter + mekân birleşik)
6. Video                      → Seedance 2.5 (referanslı mod veya ilk kare modu), 720p
7. Kurgu                      → klipleri birleştir, ses, müzik, altyazı
```

### Bölüm yapısı (kısa dizi sektörünün kuralları)
- **Logline tek cümle olmalı:** kahraman, hedef, tetikleyici olay ve çatışma.
- **Her bölüm 4 vuruştan oluşur:**

  | Vuruş | Süre | İşlevi |
  |---|---|---|
  | Kanca | 0–15 sn | İzleyiciyi yakalar |
  | Sürtünme | 15–60 sn | Ekranda **görünen** fiziksel veya sözlü çatışma |
  | Patlama | 60–90 sn | Doruk noktası |
  | Düğme | Son 5–10 sn | Cliffhanger |

- **3 saniye testi:** 3. saniyede durdurulan karede, hikâyeyi bilmeyen biri durumu anlayabilmeli.
- **Ritim:** her 15 saniyede bir çatışma ya da ters köşe, her 30 saniyede hikâyede ilerleme, son 10 saniyede merak unsuru.
- **Cliffhanger:** "güvenli hissettiren andan 2 saniye önce kes."
- Bir bölüm genellikle 60–120 saniye sürer. Bu da 30 saniyelik üst sınırla **2–4 Seedance klibi** demek.

---

## 2. GPT Image 2.6 Sunburst: görselleri tek seferde doğru üretmek

### Teknik ayarlar (OpenAI resmî rehberi)
| Parametre | Değer | Not |
|---|---|---|
| model | `gpt-image-2.6-sunburst` | Detay ve düzenleme doğruluğu için. Flare daha hızlı ama daha kaba. |
| size | 16:9 → `2048x1152`, 9:16 → `1152x2048`, kare → `2048x2048` | Boyutlar 16'nın katı olmalı, oran 1:3 ile 3:1 arasında kalmalı. 2560×1440 üstü deneysel. |
| quality | `high`, son karelerde `xhigh` | Küçük yazı ya da yoğun detay varsa yükseltilir. |
| complexity | varsayılan (`high`) | Değiştirilmez. |
| input_fidelity | **GÖNDERİLMEZ** | 2.6 bunu desteklemiyor, gönderilirse 400 hatası verir. Referanslar zaten yüksek doğrulukla işleniyor. |
| referans sayısı | düzenlemede en fazla 16 görsel | Pratikte 2–4 yeterli. |

### Altın kurallar
1. **Etiketli bölümlerle yaz:** SCENE / SUBJECT / DETAILS / CONSTRAINTS.
2. **Ruh hali kelimeleri yerine görünen detay yaz.** "Güzel, epik" yerine malzeme, ışık, renk ve kadraj belirt. Gerçekçi görüntü isteniyorsa açıkça "photorealistic" yaz.
3. **Poz ve eylemi somut yaz:** "full body visible, feet included", "looking down at the letter".
4. **Her referansa numara ve görev ver:** "Image 1: identity anchor. Image 2: location."
5. **Düzenlemede "change only X" kalıbını kullan** ve korunacakları tek tek say: yüz, ten, saç, kıyafet, kadraj, ışık.
6. **Zincirleme üretim yapma.** Her yeni sahnede **orijinal anchor'ı** yükle. 1. sahnenin çıktısını 2. sahneye referans verirsen küçük hatalar birikir (Atlas Cloud testi).
7. **Kimlik kilidini her prompt'ta kelimesi kelimesine tekrarla.** Model önceki üretimi hatırlamaz.
8. **Gözle denetlenebilir 3–5 ayırt edici özellik seç:** "sol kaşında küçük yara izi", "sağ bilekte örgü bileklik" gibi. "Sevimli genç kadın" denetlenemez.
9. **Her karede şunu ekle:** "No text, no logo, no watermark, no other people."
10. Bir kare kayarsa **yeniden üretme, dar bir düzenleme yap:** anchor + "fix only the nose shape to match Image 1".

### Şablon A: Karakter anchor (her karakter için 1 kez)
```
SCENE: Character reference photo for a drama series, plain light-grey studio backdrop.
SUBJECT: [AD-YOK, numara kullan] A wholly original, invented [yaş] [cinsiyet], [boy/yapı].
Face: [yüz şekli], [göz rengi], [burun], [dudak], [ayırt edici iz: ör. small pale scar through the left eyebrow].
Hair: [renk, uzunluk, stil].
Wardrobe: [üst], [alt], [ayakkabı], [imza aksesuar: ör. thin braided cord bracelet on right wrist].
DETAILS: Full body visible head to feet, standing straight, face in clear three-quarter view,
arms relaxed. Soft even three-point studio lighting. Photorealistic, unretouched skin with visible pores.
CONSTRAINTS: One person only. No text, no logo, no watermark. Does not resemble any real person.
```
size: 1152x2048, quality: high. Onaylanan PNG **ana kaynak** olarak saklanır ve üzerinde hiçbir zaman değişiklik yapılmaz.

### Şablon B: Turnaround ve ifade sheet'i (anchor'dan)
```
Using Image 1 as the exact identity, outfit and proportions reference, create a character turnaround sheet
on a flat light-grey background: front view, left side view, back view (full body, same scale),
plus one large face close-up. Keep the face, skin tone, hair, scar, bracelet and wardrobe identical to Image 1.
Change only the pose and viewing angle. No text labels, no names, no logo, no watermark.
```
İfade sheet'i için: "...a 3×2 grid of face close-ups: neutral, smiling, crying, angry, shocked, whispering...".

> ⚠️ Sheet'lere **karakter adı yazdırma.** Seedance belgesi, görsele isim yazıp prompt'ta o isimle çağırmanın karakterleri karıştırdığını ya da kopyaladığını söylüyor. Numara kullan.

### Şablon C: Storyboard karesi (Seedance'e ilk kare olacak)
```
Image 1: identity anchor of CHARACTER 1. Image 2: identity anchor of CHARACTER 2. Image 3: location plate.
Create one photorealistic 16:9 film still. Location exactly as Image 3.
CHARACTER 1 (from Image 1) stands screen-left at the window, facing right, holding a folded letter.
CHARACTER 2 (from Image 2) sits screen-right at the table, looking up at her.
Medium-wide shot, eye level, 35mm lens look. Lighting: cold blue window light from the left, one warm practical lamp on the table.
Keep both faces, hair and wardrobe identical to their references. Change only pose, position and setting.
No text, no logo, no watermark, no other people.
```

---

## 3. Seedance 2.5: videoları tek seferde doğru üretmek

### Mod seçimi
| İhtiyaç | Mod |
|---|---|
| Kesin bir açılış karesi istiyorum (storyboard karesi) | **Image-to-Video (ilk kare)** |
| Başlangıç ve bitiş karesi belli | **First & Last Frame** |
| Karakter sheet'leri + mekân + ses referansıyla çoklu çekim | **Reference-to-Video (R2V / Omni Reference)**. Bu modda bitiş karesi kullanılamaz. |
| Önceki klibin devamı | **Video Extend**, ya da önceki klibin son karesi yeni klibe ilk kare olarak verilir. |

### Teknik ayarlar
- Süre 4–30 saniye. Sınırsız modda plan tavanına bağlı.
- **Kesin kural:** her 15 saniyede 3–4 vuruş. 30 saniyede en fazla 4–6 çekim.
- Oran: 16:9 (YouTube) ya da 9:16 (Shorts).
- **Seed'i kaydet.** Beğenilen klibin seed'i ile varyasyon üretilebilir.
- **Referans sayısı:** üst sınır 30 görsel + 10 video + 10 ses, ama **en iyi sonuçlar 8–12 referansla alınıyor.** Fazla referans "ortalama yüz" üretir ve kayma bu yüzden olur.
- **Referans sırası önceliği belirler.** En önemli kimlik referansı her zaman ilk sıraya yüklenir.
- Bir klipte 1–8 özne stabil kalıyor, 9–12 arası zayıflıyor. **Mini dizide bir sahnede en fazla 2–3 karakter olsun.**
- R2V modunda görsel bir yüzü yeniden üretmek için aynı hesapta üretilmiş, 30 günden eski olmayan ve düzenlenmemiş bir Seedance videosu ya da son karesi tekrar referans olarak verilebilir. **İndirilen dosyaları ham hâliyle sakla.** Kaynak URL'ler 24 saatte geçersiz oluyor.

### Prompt yapısı (Higgsfield'ın test edilmiş resmî yapısı)
Tek bir metin bloğu kullanılır ve bölümler etiketlenir. **Bir bölüm atlanırsa çıktı tahmin edilebilir bir şekilde bozulur.**

```
GLOBAL STYLE: tür, renk düzenlemesi, film/dijital görünüm, oran, ve ASLA görünmeyecek şeyler
SCENE: tek satırlık logline (ne, nerede, hangi duygu)
CHARACTERS: her kişi (referans varsa sadece "Image 1 is CHARACTER 1" + kısa kimlik kilidi)
LOCATION: mekân ve objeler, insanlardan ayrı. ← belirsiz mekân = kesmeler arası kayma
FIRST FRAME AND BLOCKING: başlangıçta kim nerede, hangi yöne bakıyor (x/y yüzdeleri bile işe yarıyor)
SHOTS / ACTION TIMING: Shot 1 (0–4s) ... Hard cut. Shot 2 (4–9s) ...
OPTICS / CAMERA: her çekim için lens ve TEK hareket
PHYSICS: saç, kumaş, sıvı, duman nasıl hareket eder
LIGHTING: motive edilmiş kaynak, yön, yüze nasıl düşüyor
AUDIO: ortam sesi, efektler, diyalog ve YASAKLAR ("No music, no subtitles")
```

Higgsfield'ın test sonuçları:
- Referans görsel kimliği metinden çok daha iyi korur.
- Çekim çekim yazılmış prompt, tek paragraflık prompt'tan daha iyi sonuç verir.
- **En sık bozulma nedeni belirsiz geçişlerdir.**
- GLOBAL STYLE ve AUDIO bölümlerine yazılan yasaklar, olumlu betimleme eklemekten daha fazla hatayı önler.

### Seedance altın kuralları
1. **İlk 20–30 kelime en ağırlıklı kısımdır.** Özne ve ana eylemle başla.
2. **Her çekimde tek eylem ve tek kamera hareketi olsun.** Dört kamera hareketini bir araya koymak bozuk çıktı verir.
3. **Görselde görünen şeyi tekrar anlatma.** İlk kare modunda **yalnızca değişeni** yaz: hareket, kamera, ışık değişimi.
4. **Geçişleri açıkça yaz:** "Hard cut. INTERIOR, the car." Yazılmazsa iki mekân birbirine eriyerek karışır. Bu, yapay zekâ videosunun en tanınan hatası.
5. **Tekrar görünen karakterler için sürekliliği belirt:** "same face, same coat, same bag".
6. **Sağ ve sol kilidi kullan:** "THE WOMAN always on the man's LEFT. They never swap sides." Ters açıda ekran tarafını da belirt.
7. **Tek ışık anahtar kelimesi on sıfattan iyidir:** `golden hour cinematography`, `chiaroscuro lighting`, `tungsten practical lighting`, `diffused cloudy daylight`.
8. **"Cinematic, epic, masterpiece, 8K" gibi ölçülemeyen kelimeleri kullanma.** Bunların yerine lens, ışık kaynağı ve renk yaz.
9. **Uzun negatif listelerden kaçın.** Bunun yerine hedefli yasaklar yaz: `no subtitles, no on-screen text, no music, no extra people, no logos`.
10. **Eylemi soyut duyguyla değil, fiziksel ve gözlemlenebilir hareketle yaz:** "çenesi titriyor, mektubu buruşturuyor".
11. **Klibin sonunda karakter ve kamera hatası daha çok çıkar.** 30 saniye yerine **10–15 saniyelik klipler** üretmek başarı oranını artırır.

### Diyalog ve dudak senkronu kuralları
- Diyalog **çift tırnak içinde** yazılır, dil ve konuşan kişi belirtilir: `CHARACTER 1 says in Turkish, softly: "Seni hep seveceğim."`
- **Bir çekimde tek konuşan ve tek kısa cümle olsun.** Konuşan yüz **orta yakın planda** ve net görünmeli, kamera sabit kalmalı.
- **Dudak senkronunu bozan durumlar:** uzun cümle, küçük ya da dönen yüz, ağzı kapatan el, iki kişinin aynı anda konuşması, aynı çekimde fazla eylem, arka planda müzik.
- Higgsfield'ın örnek prompt'unda olduğu gibi her replik **saniyesiyle** verilir: `At 5.4s she says: "..."`.
- Noktalama ritmi belirler: virgül duraklama yaratır, nokta cümleyi bitirir. Kısaltma ve rakamları yazıyla yaz.
- Sesi ayrı vereceksen: WAV, 44.1/48 kHz, mono, tepe seviyesi -6 ile -3 dBFS arası, kuru ses (yankısız ve müziksiz).
- Japon testinde, prompt'a yazılan diyalogla Seedance'in kendi ürettiği ses, dışarıdan verilen ElevenLabs sesinden **daha canlı** bulundu. Ama başarı oranı düşüktü.

### Şablon D: Mini dizi sahnesi (15 sn, 2 karakter, diyalog)
```
GLOBAL STYLE: Photoreal live-action Turkish family drama, 16:9, natural film grain, muted teal-and-amber grade.
No subtitles, no on-screen text, no music, no logos, no other people.
SCENE: In a dim Istanbul apartment kitchen at night, a mother confronts her son about a hidden letter.
CHARACTERS: @Image1 and @Image2 are CHARACTER 1 (the mother): late 40s, grey-streaked dark bun, navy cardigan,
small mole on right cheek. @Image3 is CHARACTER 2 (the son): early 20s, short black hair, grey hoodie.
Keep faces, hair and wardrobe identical to references in every shot.
LOCATION: @Image4 is the kitchen exactly as shown: small wooden table, window screen-left, one warm pendant lamp.
FIRST FRAME AND BLOCKING: CHARACTER 1 stands screen-left by the window holding a folded letter, facing right.
CHARACTER 2 sits screen-right at the table. They never swap sides.
SHOTS:
Shot 1 (0–4s) medium-wide, static, eye level: she places the letter on the table. Hard cut.
Shot 2 (4–9s) medium close-up on CHARACTER 1, locked camera: at 5.5s she says in Turkish, low and shaking: "Bunu ne zaman söyleyecektin?" Hard cut.
Shot 3 (9–13s) medium close-up on CHARACTER 2, slow push in: he looks at the letter, jaw tightens, no words. Hard cut.
Shot 4 (13–15s) close-up insert: his hand slowly covers the letter.
LIGHTING: single warm pendant lamp overhead as key, cold blue streetlight through the window as fill.
AUDIO: quiet kitchen room tone, refrigerator hum, distant traffic, paper rustle when the letter touches the table.
Only one spoken line in the whole clip, in Turkish. NO BGM. No music, no narration, no subtitles.
```
> Forumlardan çıkan notlar:
> - Kasıtlı replikler dışında prompt'un hiçbir yerinde tırnak içinde metin olmasın. Model tırnak içindeki her şeyi seslendirebilir.
> - Müzik yasağını parantez içine yazma, düz metinle yaz.
> - Aksiyon ve diyalog sahnelerini ayrı üret.

---

## 4. "Tek seferde doğru" kontrol listesi

**Görsel üretmeden önce:**
- [ ] Kimlik kilidi metni yazıldı: 3–5 denetlenebilir özellik.
- [ ] Prompt'ta "no text, no logo, no watermark" var.
- [ ] Orijinal anchor yüklendi. Önceki sahne çıktısı kullanılmadı.
- [ ] Boyut tüm dizi boyunca sabit: örneğin hep 2048x1152.
- [ ] Sheet'te dişleri gösteren güçlü bir ifade var: kızgın ya da geniş gülümseme.
- [ ] Storyboard karesi sabit pozla üretildi. Yürüme anı yakalanmış kare kullanılmadı.
- [ ] Gözler simetrik ve vücut oranları anchor ile aynı (2.6'da bildirilen gerileme).

**Video üretmeden önce:**
- [ ] Storyboard karesi onaylandı. Yüz, sağ ve sol konumu, kıyafet doğru.
- [ ] En fazla 8–12 referans var ve kimlik referansı ilk sırada.
- [ ] Her referansın görevi yazıldı: "@Image1 is CHARACTER 1".
- [ ] Her çekimde tek eylem, tek kamera hareketi, saniye aralığı ve "Hard cut" var.
- [ ] Mekân ve başlangıç konumları (blocking) yazıldı.
- [ ] AUDIO bölümünde yasaklar var.
- [ ] Bir çekimde tek konuşan ve kısa replik var.
- [ ] Klip 15 saniye ya da daha kısa (deneme aşamasında).
- [ ] Higgsfield'da Unlimited düğmesi AÇIK.
- [ ] Kamera göz hizasına yakın. Hızlı hareket gösterilmiyor, ima ediliyor.
- [ ] Mekânın ışık tarifi ve karakter kısıtlama kartı kelimesi kelimesine yapıştırıldı.
- [ ] Prompt'ta `no extra cuts` ve `natural, understated acting` var.

**Üretimden sonra:**
- [ ] Klip bir kez sesli, bir kez sessiz, bir kez yarım hızda izlendi.
- [ ] Beğenilen klibin seed'i, prompt'u ve referans listesi kaydedildi.
- [ ] Hata varsa **tek bir değişken değiştirilerek** yeniden denendi.
- [ ] Prop sürekliliği (kutu, mektup, bardak) ve arka plandaki kişiler kontrol edildi.
- [ ] Aynı hata 3 kez geldiyse tekrar denenmedi. Bu muhtemelen moderasyon reddidir, girdi değiştirildi.

---

## 5. Hata ve çözüm tablosu

| Belirti | Olası neden | İlk çözüm |
|---|---|---|
| Yüz kesmeler arasında değişiyor | Referans yok ya da çok fazla referans var. Kimlik kilidi tekrarlanmamış. | Sheet'i ilk sıraya koy, referansları 8–12'ye indir, kimlik bloğunu kopyala-yapıştır. |
| Karakterler yer değiştiriyor | Başlangıç konumları yazılmamış. | "always screen-left, never swap sides" ekle. |
| Mekânlar birbirine eriyor | Geçiş belirsiz. | "Hard cut." ve yeni mekânın adını yaz. |
| Klibin sonu bozuluyor | Klip çok uzun. | 10–15 saniyelik klibe böl, son kareyi bir sonraki klibe ilk kare olarak ver. |
| Ağız sese geç başlıyor ya da kayıyor | Uzun cümle, küçük yüz, birden fazla konuşan. | Orta yakın plan, tek kısa replik, sabit kamera. |
| Yanlış kişi konuşuyor | İki yüz var, konuşan belirsiz. | Her repliği karakter numarasıyla ata. |
| Türkçe telaffuz bozuk | Dil desteği zayıf. | Sesi ElevenLabs ile üret ve referans olarak ver, ya da sesi kurguda ekle. |
| Görüntü plastik ya da CGI gibi | Doku tarifi yok. | "unretouched skin, visible pores, film grain, NOT CGI sheen" ekle. |
| Ekranda istenmeyen yazı ya da altyazı var | Yasak yazılmamış. | "No subtitles, no on-screen text". |
| GPT görselinde referans görmezden geliniyor | Prompt yeni bir betimleme gibi yazılmış. | "Using Image 1, keep X, change only Y" kalıbını kullan. |

---

## 6. Önerilen ilk test (bütçeyi yakmadan)
1. Bir karakter için anchor ve sheet üretilir. GPT Image 2.6 ile yaklaşık 3–4 görsel.
2. Bir mekân plakası üretilir.
3. **5 saniyelik Türkçe dudak senkronu testi:** tek kişi, orta yakın plan, tek cümle.
4. **15 saniyelik, 4 çekimlik sahne testi** (Şablon D).
5. Sonuçlara göre Türkçe sesin Seedance'te mi yoksa ayrı mı üretileceğine karar verilir. Sonra bölüm üretimine geçilir.

---

## Kaynaklar
**Resmî ve platform kaynakları**
- [Higgsfield: Seedance 2.5 Complete Prompting Guide](https://higgsfield.ai/blog/seedance-2-5-prompting-guide)
- [Higgsfield: Seedance 2.5 on Higgsfield 2026](https://higgsfield.ai/blog/seedance-2-5-on-higgsfield-2026)
- [Higgsfield: All Unlimited Explained (API/MCP kredi uyarısı)](https://higgsfield.ai/blog/higgsfield-all-unlimited-explained)
- [Higgsfield: 33 Days Unlimited Seedance 2.5](https://higgsfield.ai/blog/33-days-unlimited-seedance-2-5)
- [OpenAI: Image prompting guide (GPT-Image-2.6)](https://developers.openai.com/api/docs/guides/image-prompting?model=gpt-image-2.6)
- [APIYI: GPT-Image-2.6 API dokümanı](https://docs.apiyi.com/en/api-capabilities/gpt-image-2/overview)

**Üretim rehberleri ve kullanıcı testleri**
- [Carat: AI kısa drama üretimi, karakter sheet ve Seedance 2.5 R2V](https://carat.im/en/curated/ai-short-drama-production-guide)
- [CreativeEdge (note.com): Seedance 2.5 dudak senkronu, yaklaşık 50 testlik Japonca rapor](https://note.com/creative_edge/n/n137200ec60ad?hl=en)
- [Getstarrd: Seedance 2.5 Prompt Handbook](https://www.getstarrd.app/blog/seedance-2-5-prompt-guide)
- [RunDiffusion: Seedance 2.5 Prompt Guide](https://www.rundiffusion.com/seedance-2-5-prompt-guide)
- [Luma: Seedance 2.5 Complete Guide](https://lumalabs.ai/learning-center/articles/seedance-2-5-complete-guide)
- [Seedance.tv: Lip Sync Issues](https://www.seedance.tv/blog/seedance-2-5-lip-sync-issues)
- [Seedance.tv: Supported Languages](https://www.seedance.tv/blog/seedance-2-5-supported-languages)
- [Atlas Cloud: GPT Image 2.6 tutarlı karakter iş akışı](https://www.atlascloud.ai/blog/tips/gpt-image-2.6-consistent-character)
- [Krea: Seedance 2.5 Prompt Guide](https://www.krea.ai/blog/seedance-2-5-prompt-guide)
- [Kapwing: Storyboard'dan Seedance 2.5 videosu](https://www.kapwing.com/resources/how-to-make-a-full-ai-video-from-a-storyboard-seedance-2-5/)
- [GitHub: awesome-seedance-2.5-api-prompts](https://github.com/Anil-matcha/awesome-seedance-2.5-api-prompts)
- [GitHub: OSideMedia higgsfield-ai-prompt-skill](https://github.com/OSideMedia/higgsfield-ai-prompt-skill)

**Türkçe kaynaklar**
- [Dreamina TR: Seedance 2.5 prompt kılavuzu](https://dreamina.capcut.com/tr-tr/seedance/seedance-2-5-prompt)
- [MagicLight TR: Seedance 2.5 AI video prompts](https://magiclight.ai/tr/academy/seedance-2-5-ai-video-prompts/)
- [Morphic TR: Seedance 2.5 eksiksiz rehber](https://morphic.com/tr/resources/how-to/seedance-2-5-guide)

> Not: Kaynakların bir kısmı model satan platformların pazarlama içerikleri. Sayısal limitler (süre, referans sayısı, sınırsız plan koşulları) sık değişiyor. Üretimden önce Higgsfield'daki güncel değerler kontrol edilmeli.
