# SEEDANCE 2.5 HATASIZ ÜRETİM — HEPSİ BİR ARADA

> **Bu dosyayı alan Claude için talimat (önce bunu uygula):**
> 1. Bu dosyayı BAŞTAN SONA oku. Burası bizim kurallarımız; başka kaynaklarla çelişirse bu dosya geçerlidir.
> 2. Kod çalıştırabiliyorsan, en alttaki "AÇMA KODU" ile betikleri (Bölüm C) `seedance_kit/` klasörüne yaz ve çalıştırılabilir yap.
>    Kod çalıştıramıyorsan kurallar ve promptlar yine geçerlidir; kontrolü kareleri inceleyerek yap.
> 3. Higgsfield araçlarının (generate_video, jobs_wait, media_upload, media_confirm) erişilebilir olduğunu kontrol et.
>    Yoksa kullanıcıya Higgsfield bağlayıcısını açmasını söyle.
> 4. Başlangıç karesi gerekecekse kullanıcıdan Argo API anahtarını iste. Anahtarı hiçbir dosyaya, prompta, nota veya commit'e yazma;
>    sadece komutta ortam değişkeni (ARGO_KEY) olarak kullan.
> 5. Sonra kullanıcıya kendi cümlelerinle kısaca özetle: üretim hattı, donmayı/saçma tepkiyi önleyen kurallar, hata bulunca
>    kurguda mı düzelttiğin yoksa yeniden mi ürettiğin, kontrolde hangi aracı ne için kullandığın. Kullanıcı onaylayınca başla.
> 6. Kullanıcıyla Türkçe konuş; Seedance ve görsel promptlarını İngilizce yaz. Yeni bir şey öğrenirsen sebebiyle birlikte kurallara ekle ve söyle.

İçindekiler: **A.** Rehber (kurallar) · **B.** Denenmiş promptlar · **C.** Betikler (kod) · **D.** Test günlüğü · **E.** Kaynaklar · AÇMA KODU

Not: Rehberde geçen `prompts/...`, `scripts/...`, `references/test_gunlugu.md` yolları bu dosyada sırasıyla Bölüm B, C ve D'dir.

---

# A. REHBER

Bu belge, 5 test sahnesi ve 11 üretim boyunca kare kare ölçülerek öğrenilen her şeyin toplamıdır.
Kurallar "denendi → sonuç ölçüldü → düzeltildi → tekrar denendi" döngüsünden geçti. Her kuralın yanında
**neden** var; yeni bir durumda kuralı körü körüne değil, sebebine göre uygula.

**Ana ders:** Hatasızlık tek bir mükemmel prompttan gelmez. Hatasız üretim =
**tek başlangıç karesi + kısa ve net çekimler + doğru oyunculuk dili + kare kare ölçüm + hatalı noktadan onarım + kurguda düzeltme.**
Test sonuçları: referanssız t2v'de bütün kurallar yazılı olsa bile sayı ve mekan hataları kaldı. Tek başlangıç kareli üretim
ilk seferde %80-90 doğru çıktı. Kalanı onarım ve kurgu çözdü.

## 0. Dosya haritası ve okuma sırası

```
seedance_kit/
  SKILL.md                     <- bu belge (her şeyin özeti ve kuralları; ÖNCE BUNU baştan sona oku)
  BASLA_BURADAN.md             <- kullanıcı için: yeni sohbete nasıl verilir
  prompts/                     <- testlerde AYNEN gönderilmiş promptlar + sonuç notları (iyi ve kötü örnekler)
    01..08_*.txt               (Seedance video promptları)
    argo/01..04_*.txt          (başlangıç karesi görsel promptları)
  scripts/                     <- test edilmiş araçlar (hepsi Linux + ffmpeg + python3/opencv ile çalıştı)
    argo_image.sh   başlangıç karesi üret (Argo API)
    higgsfield_put.sh  yükleme URL'sine PUT
    analyze.sh      kesmeler + kontak tablosu
    sheet.sh        riskli anın yoğun kareleri (bölge kırpma ile)
    motion.py       çekim başına hareket + DONMA tespiti
    color.py        çekim başına renk (R/B, G/B) + düzeltme önerisi
    transcribe.py   kelime zamanlı replik kontrolü (Whisper, VAD açık)
    ecc_align.py    iki klip arası kadraj kaymasını ölç/düzelt
    loudness.sh     -14 LUFS final ses
  references/
    test_gunlugu.md      <- 5 testin ayrıntılı günlüğü, 42 numaralı ders (bu belgenin ham kaynağı)
    arastirma_ozeti.md   <- testlerden önceki kaynak taraması (Higgsfield/Luma/Krea... rehberleri, linkler)
```
Test videoları repo kökünde: `seedance_test1_*.mp4` … `seedance_test5_*_final.mp4`.

## 1. Altyapı

### 1.1 Higgsfield (MCP araçları)
- Model kimliği: `seedance_2_5`. Çıktı: 720x1280 (9:16), **24 fps sabit**, AAC ses (32 kHz stereo). Seed, negatif prompt alanı, kamera kilidi YOK; hepsi prompt içinde yazılır.
- Kullanılan parametreler (hepsi çalıştı):
```json
{"model":"seedance_2_5","mode":"omni_reference","duration":15,"resolution":"720p","aspect_ratio":"9:16",
 "generate_audio":true,"use_unlim":true,
 "medias":[{"value":"<media_id>","role":"start_image"}],
 "prompt":"@Image1 is the first frame of the video. ..."}
```
  - `mode`: `t2v` (sadece yazı) veya `omni_reference` (görselli). Başlangıç karesi için `omni_reference` + `role:"start_image"`.
    Yanıtta parametre `reference_images` olarak görünür ama model görseli **gerçekten ilk kare** olarak kullanır.
  - `duration`: 4-30 sn. Kullanılan: 5, 7, 12, 15. **15 sn üst sınır olarak kullan**; uzun klipte kayma artar, onarım zorlaşır.
  - `use_unlim:true` = ücretsiz (unlim) hak. Kullanıcı açıkça istemedikçe kredi harcama. (Bu hesapta unlim hakkı 2026-12-10 12:35 UTC'de bitiyordu; kredi 10, 720p 5 sn ≈ 35 kredi. Güncel durumu `show_usage_limits` / `balance` ile kontrol et.)
- **Unlim modda aynı anda yalnız 1 iş çalışır** (sunucu hatası: `Rate limit reached: max 1 concurrent job(s)`). Kullanıcı "aynı anda çok iş yapılıyordu" diye hatırlasa da bu modda sınır 1. İşleri sıralı planla; bekleme sırasında kontrol/kurgu yap.
- Süre: durum sırası `pending → waiting (kuyruk) → in_progress → completed` (ya da `failed` / `nsfw`). Kuyruk 0-25 dk, üretim 4-8 dk sürdü. Toplam 6-30 dk hesapla.
- Bekleme: `jobs_wait(jobs=[{"index":0,"job_id":"..."}], timeout_seconds=15)` tekrar tekrar (en fazla 15 sn). Bitince `result_url` gelir; `curl -s -o x.mp4 "<url>"`.
- Görsel yükleme: `media_upload(filename, content_type)` → `upload_url` + `media_id` → `scripts/higgsfield_put.sh dosya.png '<upload_url>'` (**`If-None-Match: *` başlığı şart**, yoksa 403) → `media_confirm(type="image", media_id=...)`.
- İçerik filtresi (NSFW) masum sahneyi de reddedebilir. Reddedilen promptu AYNEN tekrar gönderme. Tetikleyen kelimeler (testte): `swallow`, `skin pores`, `fingertips`, `lip-sync` → çıkarınca geçti. Başlangıç karesinde çıplak ten (bacak) riskli → "fully clothed, long sweatpants".

### 1.2 Argo (başlangıç karesi)
- `POST https://argolink.io/v1/images/generations`, `Authorization: Bearer $ARGO_KEY`, gövde
  `{"model":"gpt-image-2.6-sunburst","size":"1152x2048","quality":"high","n":1,"prompt":"..."}` → `data[0].b64_json`. Süre 20-35 sn.
  Hazır betik: `scripts/argo_image.sh prompt.txt klasor`. Diğer modeller: gpt-image-2, gpt-image-2.5-*, gpt-image-2.6-flare, grok-imagine-image-2.0.
- **API anahtarını kullanıcıdan iste; hiçbir dosyaya, prompta, nota, commit'e yazma.** Sadece komut içinde ortam değişkeni olarak kullan.

### 1.3 Yerel araçlar
ffmpeg/ffprobe, python3 + opencv-python + numpy, faster-whisper (`pip install faster-whisper`). Betiklerin hepsi bu oturumda gerçek test videolarıyla doğrulandı.

## 2. Üretim hattı (her klip için sırayla)

1. **Plan:** Tek cümlelik sahne + 5-6 çekimlik liste (her biri 2-3 sn, tek ana eylem, bitiş durumu). Mantık kontrolü: nesne sayıları, kim nerede, kim neye bakıyor, eylem sırası.
2. **Başlangıç karesi (Argo):** Klip başına **TEK görsel**. (Kullanıcının deneyimi ve test 3: çok referans görsel verilince model her birine "ulaşmaya" çalışıp atlama yapıyor; tek kare kimliği, mekanı ve nesne sayısını kilitledi.) Kural §6.1.
3. **Kareyi gözle ve ölçerek kontrol et:** yüzler, eller, sayılar, kıyafet tam kapalı mı, yazı/logo yok mu. `scripts/color.py kare.png` → R/B > 1.08 ise nötrle (`colorchannelmixer=rr=0.97:gg=1.0:bb=1.03`, hedef ~1.03). Klip asla başlangıç karesinden daha gerçekçi olmaz: kare zayıfsa kareyi yeniden üret.
4. **720x1280'e indir, yükle** (§1.1).
5. **Promptu şablonla yaz** (§3), oyunculuk dili §5'e göre. Göndermeden önce §5.8 "yasak kalıplar" listesini tara.
6. **Üret** (unlim, sıralı). Beklerken önceki klibin kontrol/kurgusunu yap.
7. **Kalite kontrolü** (§8): kesmeler, kontak tablosu, hareket/donma, renk, replikler, riskli anların yoğun kareleri, nesne sayımı.
8. **Hataları sınıflandır** (§9): kurguda düzelir mi → düzelt; düzelmez mi → son sağlam kareden onar (§10).
9. **Kurgu** (§11): parçaları birleştir, renk, ses (-14 LUFS), crf 20-22 kodla.
10. **Son kontrol** finalde tekrar (§8). Hatasız değilse 8'e dön.

## 3. Prompt şablonu (testlerle doğrulanmış)

Prompt İngilizce, etiketli bloklar halinde, tek metin. Sıra önemli. Tam örnekler: `prompts/05_korku_tepki_15sn.txt`, `prompts/07_iki_kisi_sevinc_v2_DOGRU.txt`.

```
@Image1 is the first frame of the video. It sets <the people>, their clothes, the <location>, the light and the color. Keep this exact <location> in every shot.

FORMAT: 15-second vertical video, 5 shots, 4 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. <Bright soft daylight | ...>, neutral white balance, true-to-life natural colors and skin tones, real unretouched skin texture, fine film grain, no CGI look.

SCENE: <1-3 cümle hikâye>. The mood is <warm and happy | tense | ...>.      <- duygunun YÖNÜ burada da yazılır (§5.5)

CHARACTERS: NAME — <yaş, saç, 2-3 sabit özellik, kıyafet>; <nerede, elinde ne var>. ... Only these <two> people exist.

GEOGRAPHY AND EYELINES: she is always on the left, he is always on the right. When she looks at him she looks toward the right edge of the frame. When he looks at her he looks toward the left edge of the frame.

PERFORMANCE: naturalistic, understated indie-film acting, about 30 percent intensity. Every reaction starts about 0.3 seconds after its cause and flows straight into the next action. Nobody pauses or holds a pose: their hands, heads and eyes are always moving. When a person is not speaking or laughing, their mouth stays closed. Nobody looks into the camera. No theatrical gestures.

Shot 1 (0-3s): same framing as @Image1, locked-off. <tek ana eylem + replik>. HARD CUT
Shot 2 (3-6s): <çekim boyu, açı, kamera>, <arka planı tekrar yaz>. <fiziksel tepki zinciri>. HARD CUT
...
Shot 5 (11-15s): <...>; <bitiş durumu>.

CONTINUITY: same hair and clothes in every shot. Same <location> ... in every shot. Exactly one <nesne> ... Screen direction never flips.
LIGHTING: <tek kaynak + yön>, neutral, same direction in every shot.
AUDIO: <oda sesi>, <çekime bağlı efektler>. Only these <N> lines are spoken, each by the named person: "...", "...". No music, no subtitles.
AVOID: exaggerated facial expressions, frozen faces, a third person, readable text, yellow or orange color cast, plastic CGI look, slow motion.
```

Blok kuralları:
- **FORMAT:** çekim ve kesme sayısını yaz; `Real-time motion ..., no slow motion` (yumuşak kelimeler — slowly, calmly, glides — ağır çekim üretir; "slowly" sadece tek bir hareket için ve gerekiyorsa).
- **Çekim satırları:** her çekime saniye aralığı ver (vermezsen model başta oyalanır, son çekimi keser). Seedance aralıklara ±0,5-1 sn uyar. 15 sn = 5-6 çekim; son çekim ≥ 2 sn. Her çekim `HARD CUT` ile biter. Kamera: çekim başına tek adı olan hareket (locked-off, handheld with light natural shake, slow push-in, over-the-shoulder, high-angle/top-down).
- **Arka planı her çekim satırında tekrar yaz** ("white cabinets behind him"); bir kez tarif etmek yetmedi (test 1'de buzdolabı, test 2'de ocak eklendi).
- **AVOID:** kısa ve genel tut; **nesne adı yazma** (§5.4/§6.4).

## 4. Renk ve ışık
- `neutral white balance`, `true-to-life natural colors and skin tones`; sahneye nötr bir nesne koy ("the mug reads clean white"). "warm/golden/amber" kullanma.
- **Tek ana ışık kaynağı + yönü** ve "same direction in every shot".
- **Ekran ışığını "cool" diye tarif etme.** Test 4'te "soft cool light from the phone" tüm çekimi mavi-mora boyadı (R/B 0.88, G/B 0.81). Yaz: "soft neutral light from the phone screen" ve kurguda ölç.
- Ölçüm: `scripts/color.py klip.mp4`. Referans değerler: nötr geniş çekim R/B 1.00-1.08; ten ağırlıklı yakın plan 1.20-1.30 normal; ahşap masa inserti 1.39 normal (içerik). **Aynı ışıktaki komşu çekimlerle karşılaştır**; içerik farkını renk kayması sanma.
- Düzeltme örnekleri (çalıştı): sıcak kare `rr=0.96:gg=1.01:bb=1.04` (R/B>1.08), çok sıcak `rr=0.93:gg=1.02:bb=1.08` (R/B>1.25), mavi-mor ten `rr=1.15:gg=1.07:bb=0.89`.
- Final genel ton (isteğe bağlı, test 1'de kullanıldı): `huesaturation=colors=r+y:saturation=-0.12,noise=alls=4:allf=t` (sarı/kırmızı yumuşatma + ince gren).

## 5. Oyunculuk ve tepki (şaşırma, korku, sevinç) — EN KRİTİK BÖLÜM

Seedance duygu kelimelerini en yüksek şiddette oynar ("shocked" → fal taşı gözler, açık ağız). Saçma ya da donuk tepkinin
testlerde görülen **iki ana sebebi**: (1) promptta yazılı bir duraksama/bekleme anı, (2) duygunun yönünü belirtmeyen nötr yüz işaretleri.
Aşağıdaki kurallarla hem korku (test 4) hem sevinç (test 5 v2) doğal çıktı; donma kalmadı.

### 5.1 PERFORMANCE bloğu (her promptta aynen)
`naturalistic, understated indie-film acting, about 30 percent intensity. Every reaction starts about 0.3 seconds after its cause and flows straight into the next action. Nobody pauses or holds a pose: their hands, heads and eyes are always moving. When a person is not speaking or laughing, their mouth stays closed. Nobody looks into the camera. No theatrical gestures.`
Korku sahnesinde ekle: `No wide eyes, no gasp, no scream, no jumping, no hands over the mouth, no head snap.` (Bu yasak listesi işe yaradı; bunlar yüz hareketi yasakları olduğu için sorun çıkarmadı. Nesne adlarıyla karıştırma, §5.4.)

### 5.2 Tepkiyi duygu kelimesiyle değil, fiziksel zincirle yaz
**neden → ~0,3 sn → küçük fiziksel işaret → hemen sıradaki eylem.**
- Duygu adı yerine 2-3 görünür mikro işaret: `her shoulders rise slightly and the book dips a few centimeters in her hands`.
- **Sıralı yönelme:** `her eyes move toward the right edge of the frame first, then she slowly turns her head` (önce göz, sonra baş — çok doğal duruyor).
- **Gerilim anına sürekli bir fiziksel eylem ver:** `she slowly closes the book with one finger inside it, puts her feet down to the floor and leans forward a little ... her chest rises and falls with slow controlled breaths`. Sadece "she listens tensely" yazarsan model donar.
- Tepki nedenle aynı anda başlarsa yapay durur; "0.3 seconds after its cause" yazmak gecikmeyi doğru verdi.

### 5.3 DURAKSAMA YAZMA (donmanın 1 numaralı sebebi)
Test 5 v1: `for half a second only his eyes and breathing move while he looks at her` → model **2 saniyelik donmaya** çevirdi
(hareket ölçümü 0.23-0.27, normalin ~1/15'i), üstelik ağzı yarı açık klasik "şok yüzü"yle. Model duraksamaları ~4 kat uzatıyor.
- Doğrusu (v2'de çalıştı): `Right away he sets the knife down flat on the cutting board while already turning toward her, breaks into a big joyful laugh and says ... while he walks quickly to her.`
- "pause", "beat of silence", "freezes", "stands still", "holds", "for a moment only X moves" gibi ifadeleri kullanma. "a short beat" bile riskli (test 4'te "after a short beat" sorun çıkarmadı ama sadece nefes/göz kapama gibi eylemle bağlıydı).

### 5.4 İstemediğin şeyin adını anma
- `her lips are parted a few millimeters` → ağız belirgin açıldı ve çekim boyunca açık kaldı (test 4). Sessiz kişi için: `Her mouth stays closed the whole shot, lips together.` / `lips pressed together`.
- Aynı mekanizma nesnede: AVOID'e `an envelope` yazınca kâğıt zarfa döndü (test 5 v1). İstediğini olumlu tarif et: `one flat sheet of white paper`.
- (Not: test 1 onarımlarında AVOID'deki `a fourth apple`, `a second glass` sorun çıkarmadı, kanıt karışık. Güvenli yol: sayıyı olumlu kilitle — `exactly three red apples ... never more, never fewer` — ve AVOID'de nesne adı verme.)

### 5.5 Duygunun yönünü (olumlu/olumsuz) belirleyen işareti mutlaka yaz
- `a small crease forms between her eyebrows` → iyi haber okuyan kadın endişeli/üzgün göründü (v1).
- Olumlu şaşkınlık (v2'de çok doğal çıktı): `Her eyebrows lift slightly, the corners of her mouth start to rise in a happy smile she is trying to hold back, lips pressed together, and she lets out a short breath through her nose.` + SCENE'de `The mood is warm and happy`.
- Rahatlama (test 4, doğal): `her shoulders drop, she exhales slowly through her nose, closes her eyes for a moment, shakes her head slightly with a small closed-mouth smile of relief and says quietly ...`
- Korku/gerginlik: `Her jaw tightens slightly and her lips press together; her chest rises and falls with slow controlled breaths.`

### 5.6 Bakış yönü ve 180° kuralı
- "over his shoulder", "toward her" YETMEDİ (v1'de 3. ve 4.-5. çekimde yön ters döndü).
- Yaz: `GEOGRAPHY AND EYELINES: she is always on the left, he is always on the right. When she looks at him she looks toward the right edge of the frame...` + çekim satırında tekrar: `looking toward the left edge of the frame at her`.
- v2'de kadının bakışı ve geniş çekim düzeni tuttu; **arkası dönük adamın omuz üstü bakışı hâlâ ters** çıktı. Bakış yönü kritikse yüzü kameraya dönük açı seç; ters çıkarsa kurguda `hflip` (§10.3).

### 5.7 Diyalog ve iki kişi
- Replik: tırnak içinde, konuşan kişi adıyla, `in English`. Sonda: `Only these four lines are spoken, each by the named person: "...", "..."`. 5 testte replikler hep doğru kişiye ve doğru çekime düştü.
- Çekim sınırına yakın replik önceki çekime taşabiliyor (v2'de "Hey" kesmeden 0,05 sn önce başladı) — J-cut gibi durur, genelde sorun değil. Kesin olması gerekirse repliği çekimin ortasına koy.
- Türkçe dudak senkronu belgelenmiş diller arasında yok → test edilmedi, riskli. İngilizce güvenli.
- **"same angle as @Image1" sonraki bir çekimde başlangıç karesinin EYLEMİNİ de geri getirir** (v2: adam 3. çekimde durmuştu, 5. çekimde yeniden doğramaya başladı). Aynı açıyı kullanırken anlık durumu yaz: `he is already half-turned toward her with the knife resting in his hand; he is no longer slicing`.

### 5.8 Hızlı kontrol listesi: yasak ve güvenli kalıplar
| Yazma | Yerine |
|---|---|
| shocked, terrified, surprised, overjoyed | 2-3 mikro işaret + zincir (§5.2) |
| for half a second only his eyes move / he pauses / freezes | right away he ... while already ... |
| lips parted, mouth slightly open | mouth stays closed, lips together (sessizken) |
| a small crease between her eyebrows (iyi haberde) | corners of her mouth start to rise in a smile she is trying to hold back |
| she listens tensely | she closes the book, puts her feet down, controlled breaths |
| looks over his shoulder at her | looks toward the left edge of the frame at her |
| AVOID: an envelope | one flat sheet of white paper |
| soft cool light from the phone | soft neutral light from the phone screen |
| same angle as @Image1 (eylem değişmişse) | same angle as @Image1; he is already ..., no longer ... |

## 6. Nesneler, mekan, kamera

### 6.1 Başlangıç karesi (Argo) kuralları
Örnekler: `prompts/argo/*.txt`. Kalıp: `Photoreal vertical film still, documentary realism, 35mm lens, locked-off tripod at <yükseklik>. <mekan, zaman>. <kişi: yaş, saç, kıyafet tam kapalı>, <poz, nereye bakıyor, ne tutuyor, ifade nötr>. <nesneler: TAM sayı ve kadrajdaki yeri (left/right side of the frame)>. <arka plan>. One <lamba> is the only light source; neutral white balance around 4500-5200K, true-to-life natural skin tones, the mug reads clean white. Real unretouched skin with natural texture, fine film grain, not a beauty retouch. No other people, no text, no logos. No yellow or orange color cast.`
- Sahnede sonradan görünecek her şey ilk karede olmalı (kapı ve kolu, telefon, kupa…) ve yeri sabit yazılmalı.
- İfade nötr başlasın; tepkiyi video oynasın.
- İki kişide ikisinin de yüzü net ve konumları (kim solda/sağda, önde/arkada) bütün sahnenin geografisini belirler.

### 6.2 Sayı ve tek nesne kilidi
- `APPLE COUNT: there are exactly three red apples in the whole video, never more, never fewer.`
- `Exactly one tall glass exists: after he picks it up it is in his hand and nowhere else.` → fazladan bardak kalktı.
- Aynı nesnenin tekrar ettiği hızlı harekette (jonglörlük) t2v sayıyı artırır (4 elma); başlangıç karesiyle tuttu. Her çekimde nesneleri **say**.

### 6.3 Kritik olay geniş planda
Sayı/mantık açısından kritik olay, ilgili tüm nesnelerin aynı anda göründüğü çekimde geçsin. Yakın planda istenen düşüşü model yapmadı; geniş planda yaptı. Küçük nesne olayı (kapı kolu iner) tek başına bir çekimde, o çekimin ana olayı olarak yazılınca çalıştı.

### 6.4 Yansıma, tepeden çekim, filtre
- Yansımanın göstereceğini en aza indir: `The window reflection shows only him from the chest up ...; the countertop is below the window frame and is not visible in the reflection.` Yansımadaki nesneler en kolay bozulan şey.
- Tepeden/insert çekimde kadraj içeriği t2v'de tutmuyor; başlangıç karesi ve "all three apples and the mug stay fully inside the frame for the whole shot" ile tuttu (yine de kenarda kayıp olabilir → kırp).
- Yazı/logo üretme; içerikli kağıdı "its blank back toward the camera" yaz.

## 7. Ses
- `generate_audio:true` ortam + efekt + replik üretir. Her zaman `No music, no subtitles`; müzik kurguda.
- Efektleri çekime bağla: `three firm wooden knocks at 1.8s`, `the knife set down on wood in shot 5`. Zamanlama ±0,5 sn tuttu.
- Final seviye: `scripts/loudness.sh` (kompresör → kazanç → 192 kHz limiter). Tek geçişli `loudnorm` LRA 12-18 olduğu için -14'e ulaşmadı. Hedef -14 LUFS ±1, tepe ≤ -1 dBFS (sonuçlar: -14,1 / -15,0 / -14,5, tepe ~-2,7).

## 8. Kalite kontrol protokolü (her klipte, finalde tekrar)

```bash
S=seedance_kit/scripts
$S/analyze.sh klip.mp4 kontrol/          # teknik bilgi + kesme saniyeleri + kontak tablosu (kontrol/all.jpg) -> görseli AÇ ve bak
python3 $S/motion.py klip.mp4            # çekim başına hareket; "DONMA ŞÜPHESİ" satırlarına kare kare bak
python3 $S/color.py klip.mp4             # çekim başına R/B, G/B; komşu çekimlerle karşılaştır
python3 $S/transcribe.py klip.mp4        # replikler: doğru kelime, doğru çekim, doğru kişi (VAD açık)
$S/sheet.sh klip.mp4 <bas> <sure> 4 yuz.jpg               # riskli anlar: yüz, el, düşüş, birleşme
$S/sheet.sh klip.mp4 <bas> <sure> 4 kol.jpg 360:400:0:500 # küçük nesne: bölgeyi kırp
```
Kontrol listesi (her çekim için):
1. Kesme sayısı ve süreleri plana uyuyor mu (±0,5-1 sn normal)?
2. Kimlik: saç, kıyafet, aksesuar (saat hangi bilekte) her çekimde aynı mı?
3. Mekan: istenmeyen eşya (buzdolabı, ocak) eklendi mi? Arka plan tutarlı mı?
4. Nesneleri **say** (her çekimde, yansımalar dahil).
5. Olay gerçekten oldu mu (düştü mü, kol indi mi)? Küçük bölgeyi kırparak bak; tüm kare hareket ölçüsü küçük olayları göstermez.
6. Oyunculuk: ağız sessizken kapalı mı, tepki yönü doğru mu (sevinç/korku), donma var mı (motion.py + gözle), kameraya bakan var mı?
7. Bakış yönü/ekran yönü tutarlı mı?
8. Renk: çekimler arası sıçrama, mavi/sarı kayma.
9. Replikler: kelime, kişi, çekim; fazladan konuşma.
10. Problemlerin çoğu 5-8. saniyede çıkar; kontak tablosunu sonuna kadar oku.

**Whisper uyarısı:** VAD kapalıyken sessiz bölümde uydurma metin ("Thank you for watching!", kapı vuruşundan "I") ve kayan zamanlar üretir. VAD açıkken de kısa bir uydurma kelime çıkabilir (v2'de "Yeah."). Şüpheli kelimeyi ses seviyesi (RMS) ve ağız hareketiyle doğrula.

**Hareket ölçüsü referansı** (180x320 gri kare farkı ortalaması): normal 0,8-4,5; sabit kamera sakin okuma 0,35-0,5 (donma değil); gerçek donma 0,22-0,27.

## 9. Hata sınıflandırma — karar ağacı

```
Hata bulundu
 ├─ Kurguda düzelir mi?  (ÖNCE BUNU DENE: ücretsiz, kuyruk yok, ses/dudak senkronu bozulmaz)
 │    ├─ Çekimin başında/sonunda yanlış birkaç kare      -> kırp (trim)                         §10.3
 │    ├─ Kadraj kenarında küçük artefakt                  -> %15-25 punch-in kırpma               §10.3
 │    ├─ Bakış/ekran yönü ters, arka plan simetrik/yazısız -> hflip                               §10.3
 │    ├─ Renk kayması                                     -> colorchannelmixer                    §4
 │    └─ Birleşmede küçük kadraj kayması (ölçek ≤ %4)      -> ECC hizalama                         §10.4
 └─ Düzelmez (olay olmadı, sayı yanlış, yüz/oyunculuk çekimin çoğunda hatalı)
      -> SON SAĞLAM KAREDEN ONARIM                                                                §10.1
```
Hata tek bir çekimdeyse o çekimi değiştir; geri kalan aynen kalır. Her yeniden üretimde **tek şeyi** değiştir, promptun geri kalanı aynı kalsın.

## 10. Onarım yöntemleri

### 10.1 Son sağlam kareden yeniden üretim (start_image onarımı)
1. **Hatanın başladığı kareyi kare kare bul.** Onarım karesi onun ÖNCESİNDEN seçilir. (Test 4: ağız hatası yakın planda sanılıyordu; aslında geniş çekimin son 4 karesinde başlıyordu. O karelerden biri seçilseydi hata yeni klibe taşınırdı.) Kare çıkar: `ffmpeg -i klip.mp4 -vf "select='eq(n\,45)'" -frames:v 1 kare.png`.
2. Kareyi renk ölç/nötrle (§4), yükle.
3. Prompt: `@Image1 is the first frame of the video ...` + **sadece kalanı yaz**; olmuş biteni tekrar anlatma, durumunu bildir (`He has already said his line; nobody speaks in this video.`, `exactly three apples: two in his hands, one already on the counter`). Hatanın kuralını düzelt (§5.8).
4. **Başa 1 sn "tutamak" çekimi koy** (başlangıç karesiyle aynı çekim boyu, küçük bir eylem), ardından `HARD CUT` ile asıl çekim(ler). Süre en az 4-5 sn.
5. Kurguda: orijinali son sağlam kareye kadar al → tutamağı AT → yeni çekime kes. **Tutamağı asla kullanılacak görüntü olarak planlama:** "same framing" yazılsa bile %31 yakınlaşmış geldi (test 4, ECC ölçeği 0,76). Bazen aynı kadrajla gelir (test 1) — o zaman ECC ile ölç, gerekirse hizala.
Örnekler: `prompts/02_*`, `prompts/03_*`, `prompts/08_*`.

### 10.2 Tamamen yeniden üretim
Klipteki hatalar kural eksikliğinden geliyorsa (ör. v1'deki 4 hata), kuralları düzeltip aynı başlangıç karesiyle baştan üret ve iki sürümü karşılaştır (`prompts/06` → `prompts/07`). Kural gerçekten işe yarıyor mu, böyle doğrulanır.

### 10.3 Kurgu düzeltmeleri (yeniden üretmeden)
- **Kırpma (trim):** v2 5. çekimin ilk 8 karesi (0,33 sn, yeniden doğrama) atıldı → çekim bıçağı bırakıp dönmesiyle başladı.
- **Punch-in:** `crop=576:1024:76:250,scale=720:1280:flags=lanczos` (kenardaki lamba silueti, yansıma kenarındaki nesneler).
- **Yatay çevirme:** `hflip` (v2 3. çekim: arka plan beyaz dolap/kapı, yazı yok → fark edilmedi, ses ve dudak senkronu aynen kaldı). Yazı, logo, saat/yüzük gibi taraf belirten aksesuar, tanıdık asimetrik nesne varsa kullanma.
- **Renk:** §4.

### 10.4 Kadraj hizalama (ECC)
Aynı çekimin ortasından iki klip birleşiyorsa (onarım klibi orijinalin devamıysa) kadraj ~%3 kayabilir:
```bash
python3 $S/ecc_align.py measure orijinal.mp4 72 onarim.mp4 0 --mask 0:200,880:1280,s:0:120,s:600:720   # sadece sabit arka plan
python3 $S/ecc_align.py apply onarim.mp4 0 61 onarim_hizali.mp4 "<6 sayı>"
```
Test 1: ölçek 1,033 → hizalama sonrası kalan sapma 0,0/0,1 px. Ölçek %10'dan fazla farklıysa hizalama değil, kesme gerekir.

## 11. Kurgu tarifleri (ffmpeg)

Kare numarasıyla kes (24 fps; kesme saniyesi × 24 = kare). Video ve ses AYNI noktalardan kesilmeli; ses birleşmelerine 13-20 ms fade.
```bash
# Örnek (test 5 final): A 0-137, B 138-194 çevrilmiş, C 195-265, D 274-son
ffmpeg -y -i r.mp4 -filter_complex "
[0:v]trim=start_frame=0:end_frame=138,setpts=PTS-STARTPTS[a];
[0:v]trim=start_frame=138:end_frame=195,setpts=PTS-STARTPTS,hflip[b];
[0:v]trim=start_frame=195:end_frame=266,setpts=PTS-STARTPTS[c];
[0:v]trim=start_frame=274,setpts=PTS-STARTPTS[d];
[a][b][c][d]concat=n=4:v=1:a=0[v];
[0:a]atrim=0:11.0833,asetpts=PTS-STARTPTS,afade=t=out:st=11.07:d=0.013[x];
[0:a]atrim=start=11.4167,asetpts=PTS-STARTPTS,afade=t=in:d=0.013[y];
[x][y]concat=n=2:v=0:a=1[an]" -map "[v]" -map "[an]" -c:v libx264 -crf 20 -preset slow -pix_fmt yuv420p -c:a pcm_s16le ara.mkv
seedance_kit/scripts/loudness.sh ara.mkv final.mp4
```
```bash
# Örnek (test 4 final): orijinal 0-45 + onarım klibinin yakın planı (kare 29-98) + orijinal 115-son, son çekime renk düzeltmesi
# Ses: orijinal (kapı vuruşları) -> onarım klibinin sesi (nefes) -> orijinal (replik). Sonraki çekimlerde görüntü ve ses
# aynı miktarda kaydığı için dudak senkronu korunur; VAD açık transkripsiyonla doğrula.
[0:v]trim=start_frame=0:end_frame=46,setpts=PTS-STARTPTS[a];
[1:v]trim=start_frame=29:end_frame=99,setpts=PTS-STARTPTS[b];
[0:v]trim=start_frame=115:end_frame=289,setpts=PTS-STARTPTS[c];
[0:v]trim=start_frame=289,setpts=PTS-STARTPTS,colorchannelmixer=rr=1.15:gg=1.07:bb=0.89[d];
[a][b][c][d]concat=n=4:v=1:a=0[v];
[0:a]atrim=0:1.9167,asetpts=PTS-STARTPTS,afade=t=out:st=1.896:d=0.02[x];
[1:a]atrim=1.2083:4.125,asetpts=PTS-STARTPTS,afade=t=in:d=0.02,afade=t=out:st=2.896:d=0.02[y];
[0:a]atrim=start=4.7917,asetpts=PTS-STARTPTS,afade=t=in:d=0.02[z];
[x][y][z]concat=n=3:v=0:a=1[an]
```
- Ses kesimi sessiz/oda sesi anına denk gelmeli; replik veya efektin ortasından kesme (önce RMS'e bak).
- Final kod: `-c:v libx264 -crf 20-22 -preset slow -pix_fmt yuv420p -movflags +faststart`. Gren yüzünden crf 17 → 58 MB oldu; crf 21-22 GitHub için yeterli.

## 12. Bilinen hata kataloğu (belirti → sebep → çözüm)

| Belirti | Sebep | Çözüm |
|---|---|---|
| Fazladan/eksik nesne (4. elma) | t2v sayıyı kilitleyemez; tekrar eden hızlı hareket | Başlangıç karesi + `exactly N ... never more, never fewer`; say |
| Mekana eşya eklenir (buzdolabı, ocak) | Mekan bir kez tarif edildi | Arka planı her çekim satırında tekrarla; başlangıç karesi |
| İstenen olay olmaz (düşüş) | Olay yakın planda istendi | Kritik olayı geniş planda yaz |
| Tepeden çekimde nesne kadraj dışı | t2v kadraj içeriğini tutmaz | Başlangıç karesi + "fully inside the frame"; kalan küçük sorunu kırp |
| Yansımada fazla nesne | Yansıma çok şey gösteriyor | Yansımayı "only him from the chest up" ile sınırla |
| 2 sn donma, şok yüzü | Promptta duraksama yazıldı | Tepkiyi sonraki eyleme bağla (§5.3) |
| Ağız açık kalıyor | "lips parted" yazıldı | "mouth stays closed, lips together" (§5.4) |
| İyi haberde üzgün yüz | Yön belirtmeyen işaret (kaş kırışığı) | Gülümseme işareti + SCENE'de mood (§5.5) |
| Yasaklanan nesne çıkar (zarf) | AVOID'de adı geçti | Olumlu tarif (§5.4) |
| Bakış yönü ters | Göreli tarif (over his shoulder) | Kadraj kenarıyla yaz; olmazsa hflip (§5.6) |
| Eski eylem geri gelir (yeniden doğrama) | "same angle as @Image1" | Anlık durumu yaz (§5.7); kurguda kırp |
| Mavi/mor ten | "cool light" | "neutral light"; colorchannelmixer (§4) |
| Sarı/turuncu görüntü | Sıcak başlangıç karesi / warm kelimeleri | Kareyi nötrle; neutral white balance (§4) |
| Tutamak kadrajı farklı | Model "same framing"i her zaman tutmaz | Tutamağı at; orijinalden doğrudan kes (§10.1) |
| Birleşmede kadraj zıplaması | Aynı çekimin ortasından birleşme | ECC (§10.4) ya da birleşmeyi kesmeye denk getir |
| İş reddedildi (NSFW) | Beden kelimeleri / çıplak ten | Kelimeleri çıkar; kıyafeti kapat; aynı promptu tekrar gönderme |
| "max 1 concurrent job" | Unlim modda tek iş | Sıralı üret |
| Whisper'da olmayan replik | Sessizlikte uydurma | VAD açık + RMS + ağız (§8) |
| Final ses kısık/patlıyor | Dinamik aralık yüksek | loudness.sh (§7) |

## 13. Test özeti (ayrıntı: references/test_gunlugu.md)
| Test | Sahne | Yöntem | Sonuç |
|---|---|---|---|
| 1 | Gece mutfak: 3 elma jonglörlük, düşüş, replik, su, yansıma | t2v + 2 onarım + ECC + kırpma | İlk deneme kullanılamaz; onarımlarla hatasız final |
| 2 | Aynı sahne | t2v, bütün kurallar yazılı, onarımsız | Hâlâ 4 elma, ocak eklendi, tepeden çekimde eksikler |
| 3 | Aynı sahne | Tek Argo başlangıç karesi | Büyük iyileşme; sadece tepeden çekimde 1 elma eksik |
| 4 | Gece salon: kapı çalınır, korku, rahatlama | Tek kare + oyunculuk kuralları | 6 çekimin 5'i iyi; ağız + mavi renk → onarım/renkle hatasız |
| 5 v1 | Mutfak, iki kişi, iyi haber, sarılma | Tek kare | Donma, yanlış duygu, zarf, ters bakış |
| 5 v2 | Aynı | Kurallar düzeltildi, tek seferde | Donma yok, duygu doğru; 2 küçük hata kurguda düzeltildi |

## 14. Henüz test edilmeyenler / açık sorular
- Türkçe replik ve dudak senkronu.
- 15 sn'den uzun klip; aynı karakterin klipler arası tutarlılığı (karakter kartı + başlangıç karesi zinciri — bir klibin son karesini sonrakinin başlangıç karesi yapmak mantıklı, test edilmedi).
- Kalabalık sahneler, sıvı sıçraması, el yakın planları (kaynaklara göre zayıf; kadraj dışında bırak).
- Çok referans görsel + başlangıç karesi birlikte (kullanıcının gözlemi: çok görsel atlama yaptırıyor; tek kare tercih edildi).
- Kredili (unlim olmayan) modda eşzamanlı iş sayısı.

---

# B. DENENMİŞ PROMPTLAR

Her dosyanın başındaki `# NOT:` satırı o promptun testte ne ürettiğini anlatır. HATALI = kötü örnek (neden kötü olduğu notta), DOGRU = düzeltilmiş hali.

### dosya: prompts/01_t2v_tek_seferde_mutfak_KONTROL.txt
````text
# NOT: Test 2 (kontrol): referanssız t2v, tüm kurallar yazılı. SONUÇ: düşüş/yuvarlanma/replik/yansıma doğru; AMA jonglörlükte 4 elma, mekana ocak eklendi, tepeden çekimde kupa ve 3. elma yok. DERS: t2v sayıyı ve mekanı kilitleyemez -> başlangıç karesi kullan.
# PARAMETRELER: {"model": "seedance_2_5", "mode": "t2v", "duration": 15, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}
# ---- PROMPT (aynen gönderildi) ----
FORMAT: 15-second vertical video, 5 shots, 4 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Neutral white balance around 5000K, true-to-life natural colors: the mug reads clean white, the apples read deep natural red. Natural texture, fine film grain, no CGI look.

SCENE: At night in a small kitchen, a young man juggles three red apples and misses one catch; the apple falls onto the counter and rolls to a white mug. He says a short line, pours a glass of water and drinks it in front of a dark window.

CHARACTER: one man in his late 20s, short curly black hair, dark green crewneck knit sweater, silver wristwatch on his LEFT wrist. Only this one person appears in the whole video.

LOCATION (same in every shot): small apartment kitchen at night. He stands behind a light oak countertop. Behind him: white tile wall, and to his left a tall black window. On the counter, from his point of view: one plain white ceramic mug at the right end; one empty tall clear glass and one glass water jug full of water at the left end. Light: one white ceiling lamp directly above the counter. No fridge and no other furniture appears.

APPLE COUNT: exactly three red apples in the whole video, never more, never fewer.

PERFORMANCE: calm, natural, understated acting. He never looks into the camera.

Shot 1 (0-3.5s): medium shot from the front, waist-up, locked-off; the countertop with the mug, glass and jug is visible in the bottom of the frame, white tile wall behind him. He juggles the three apples in a steady circle with both hands for two throws. Then the apple coming down toward his left hand misses his fingers by a few centimeters, falls straight down in front of him and hits the countertop. He catches the other two apples, one in each hand, and stops juggling. End state: one apple in each hand, the third apple on the countertop. HARD CUT
Shot 2 (3.5-6s): low angle at countertop level, locked-off, white tile wall blurred in the background. The third apple bounces once on the oak countertop, rolls sideways and stops touching the white mug. It stays there. HARD CUT
Shot 3 (6-9s): medium close-up from the front, slight three-quarter angle, handheld with light natural shake, white tile wall behind him. He holds one apple in each hand at chest height, and the third apple touching the mug is visible at the bottom of the frame. He looks down at it with a small relaxed smile and says quietly in English: "Two out of three. Not bad." HARD CUT
Shot 4 (9-12s): camera directly above the countertop looking straight down, locked-off; he stands at the bottom edge of the frame. The frame shows the whole countertop area: on the RIGHT side the white mug with the third apple touching it; on the LEFT side the tall glass and the glass jug; the middle is free. He places his two apples side by side in the middle, so all three apples and the mug stay fully inside the frame for the whole shot. Then his right hand lifts the glass jug, pours water into the tall glass until it is two-thirds full and sets the jug back down. HARD CUT
Shot 5 (12-15s): over-the-shoulder from behind him, facing the tall black window, slow dolly-in. He lifts the glass and drinks one sip, then lowers it to chest height and looks at his reflection. The window reflection shows only him from the chest up holding the glass, and the ceiling lamp above him; the countertop is below the window frame and is not visible in the reflection. His reflection copies his movement at the same time.

CONTINUITY: curly black hair, dark green sweater, silver watch on the LEFT wrist in every shot. Same kitchen in every shot. Exactly one tall glass exists: after he picks it up it is in his hand and nowhere else. Screen direction never flips. Motion in every shot.
LIGHTING: one white ceiling lamp above the counter, neutral, same in every shot; the window stays dark.
AUDIO: quiet kitchen room tone. Soft taps of apples landing in his hands, one wooden knock and a short rolling sound when the apple hits the counter, a light clink against the mug, two soft knocks as the apples are set down, water pouring into the glass. He speaks only the one line in shot 3; nothing else is spoken. No music, no subtitles.
AVOID: yellow or orange color cast, plastic CGI look, extra people, a fourth apple, a second glass, fridge, logos, readable text, slow motion.
````

### dosya: prompts/02_onarim_son_saglam_kareden_12sn.txt
````text
# NOT: Test 1 onarım 1: ilk denemenin son sağlam karesi (frame 73, rengi nötrlenmiş) start_image. Kalan 12 sn yazıldı. SONUÇ: düşüş, yuvarlanma, replik, mekan doğru; tepeden çekimde 3. elma kadraj dışı, yansımada fazla bardak, birleşmede %3 kadraj kayması (ECC ile düzeltildi).
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 12, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the start frame: it sets the man, his clothes, the kitchen, the light and the color. The video continues directly from this exact frame.

FORMAT: 12-second vertical video, 5 shots, 4 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Neutral white balance around 5000K, true-to-life natural colors: the mug reads clean white, the apples read deep natural red. Natural texture, fine film grain, no CGI look.

SCENE: Night kitchen. The man juggling three red apples misses one catch; the apple falls onto the counter and rolls to the white mug. He says a short line, pours a glass of water and drinks it in front of the dark window.

CHARACTER: the man from @Image1 — short curly black hair, dark green crewneck knit sweater, silver wristwatch on his LEFT wrist. Only this one person appears in the whole video.

LOCATION (same in every shot): the kitchen from @Image1. Behind him: white tile wall, and to the right of him a tall black window. In front of him: light oak countertop with the white mug at the left end, the empty tall glass and the glass water jug at the right end. One white ceiling lamp above. No fridge, no other furniture appears.

APPLE COUNT: there are exactly three red apples in the whole video, never more, never fewer.

PERFORMANCE: calm, natural, understated acting. He never looks into the camera.

Shot 1 (0-3s): same medium shot and framing as @Image1, locked-off. He keeps juggling for one more throw. Then the apple coming down toward his left hand (the hand with the silver watch) misses his fingers by a few centimeters, falls straight down in front of him and hits the countertop. He catches the other two apples, one in each hand, and stops juggling. End state: one apple in his right hand, one apple in his left hand, the third apple on the countertop. HARD CUT
Shot 2 (3-5s): low angle at countertop level, locked-off, the white tile wall in the background. The third apple bounces once on the oak countertop, rolls to the left and stops touching the white mug. It stays there. HARD CUT
Shot 3 (5-7.5s): medium close-up on his face, three-quarter angle, handheld with light natural shake, white tile wall behind him. He holds one apple in each hand at chest height, looks down at the apple by the mug, a small relaxed smile, and says quietly in English: "Two out of three. Not bad." HARD CUT
Shot 4 (7.5-10s): high-angle view down at the countertop, locked-off. He puts his two apples down side by side in the middle of the counter; the third apple is still touching the white mug, so three apples are visible. His right hand lifts the glass jug and pours water into the tall glass until it is about two-thirds full, then sets the jug down. The water settles. HARD CUT
Shot 5 (10-12s): over-the-shoulder from behind him, facing the tall black window, slow dolly-in. He lifts the glass and drinks; his reflection in the window glass copies the same movement at the same time. In the reflection the three apples are visible on the counter behind him. He lowers the glass to chest height and looks at his reflection.

CONTINUITY: curly black hair, dark green sweater, silver watch on the LEFT wrist in every shot. Same kitchen in every shot. Screen direction never flips. Motion in every shot.
LIGHTING: one white ceiling lamp above the counter, neutral, same in every shot; the window stays dark.
AUDIO: quiet kitchen room tone. Soft taps of apples landing in his hands, one wooden knock and a short rolling sound when the apple hits the counter, a light clink against the mug, water pouring into the glass. He speaks only the one line in shot 3; nothing else is spoken. No music, no subtitles.
AVOID: yellow or orange color cast, plastic CGI look, extra people, a fourth apple, fridge, logos, readable text, slow motion.
````

### dosya: prompts/03_onarim_tutamakli_7sn.txt
````text
# NOT: Test 1 onarım 2: onarım 1'in son sağlam karesi start_image + 1 sn 'tutamak' çekimi (Shot 1, kurguda atılır). Yansıma sadeleştirildi, tek bardak kilidi. SONUÇ: 3 elma + kupa kadrajda, yansımada fazlalık yok; küçük lamba silueti kırparak temizlendi.
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 7, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the start frame: it sets the man, his clothes, the kitchen, the light and the color. The video continues directly from this exact frame. He has already said his line; nobody speaks in this video.

FORMAT: 7-second vertical video, 3 shots, 2 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Neutral white balance around 5000K, true-to-life natural colors: the mug reads clean white, the apples read deep natural red. Natural texture, fine film grain, no CGI look.

CHARACTER: the man from @Image1 — short curly black hair, dark green crewneck knit sweater, silver wristwatch on his LEFT wrist. Only this one person appears.

LOCATION: the night kitchen from @Image1: white tile wall behind him, a tall black window, a light oak countertop, one white ceiling lamp. On the counter: the white mug with the third red apple touching it, one empty tall clear glass and one glass water jug.

APPLE COUNT: exactly three red apples in total: two in his hands at the start, one already on the counter touching the white mug.

Shot 1 (0-1s): same medium close-up and framing as @Image1. He lowers both hands with the two apples toward the counter. HARD CUT
Shot 2 (1-4s): camera directly above the countertop looking straight down, locked-off; he stands at the bottom edge of the frame. The frame shows the whole countertop area: on the RIGHT side the white mug with the third apple touching it; on the LEFT side the tall glass and the glass jug; the middle is free. He places his two apples side by side in the middle, so all three apples and the mug stay fully inside the frame for the whole shot. Then his right hand lifts the glass jug and pours water into the tall glass until it is two-thirds full and sets the jug back down. HARD CUT
Shot 3 (4-7s): over-the-shoulder from behind him, facing the tall black window, slow dolly-in. He lifts the glass and drinks one sip, then lowers it to chest height and looks at his reflection. The window reflection shows only him from the chest up holding the glass, and the ceiling lamp above him; the countertop is below the window frame and is not visible in the reflection. His reflection copies his movement at the same time.

CONTINUITY: curly black hair, dark green sweater, silver watch on the LEFT wrist. Exactly one tall glass exists: after he picks it up it is in his hand and nowhere else. Screen direction never flips. Motion in every shot.
LIGHTING: one white ceiling lamp, neutral, same in every shot; the window stays dark.
AUDIO: quiet kitchen room tone, two soft knocks as the apples are set down, water pouring into the glass, glass set down on wood. Nobody speaks. No music, no subtitles.
AVOID: yellow or orange color cast, plastic CGI look, extra people, a fourth apple, a second glass, logos, readable text, slow motion.
````

### dosya: prompts/04_tek_baslangic_karesi_mutfak_15sn.txt
````text
# NOT: Test 3: aynı sahne, Argo gpt-image-2.6-sunburst ile üretilmiş TEK başlangıç karesiyle (prompts/argo/01_mutfak_adam.txt). SONUÇ: büyük iyileşme — her jonglörlük karesinde 3 elma, mekan ve kişi sabit; sadece tepeden çekimde 3. elma eksik.
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 15, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the first frame of the video. It sets the man, his clothes, the kitchen, the layout of every object on the counter, the light and the color. Keep this exact kitchen in every shot.

FORMAT: 15-second vertical video, 5 shots, 4 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Neutral white balance around 5000K, true-to-life natural colors: the mug reads clean white, the apples read deep natural red. Natural texture, fine film grain, no CGI look.

SCENE: The man from @Image1 juggles the three red apples and misses one catch; the apple falls onto the counter and rolls to the white mug. He says a short line, pours a glass of water and drinks it in front of the dark window.

CHARACTER: the man from @Image1 — short curly black hair, dark green crewneck knit sweater, silver wristwatch on his LEFT wrist. Only this one person appears in the whole video.

LOCATION (same in every shot, exactly as in @Image1): white subway-tile wall behind him, the tall black window behind him on the right side of the frame, the white pendant lamp above, the light oak countertop. On the counter: the white mug at the left side of the frame; the tall glass and the glass water jug at the right side of the frame. No other objects or furniture appear.

APPLE COUNT: exactly three red apples in the whole video, never more, never fewer.

PERFORMANCE: calm, natural, understated acting. He never looks into the camera.

Shot 1 (0-3.5s): same framing as @Image1, locked-off. He starts juggling the three apples in a steady circle for two throws. Then the apple coming down toward his left hand (the hand with the watch) misses his fingers by a few centimeters, falls straight down and hits the countertop in front of him. He catches the other two apples, one in each hand, and stops juggling. End state: one apple in each hand, the third apple on the countertop. HARD CUT
Shot 2 (3.5-6s): low angle at countertop level, locked-off, white tile wall blurred in the background. The third apple bounces once on the oak countertop, rolls toward the white mug and stops touching it. It stays there. HARD CUT
Shot 3 (6-9s): medium close-up from the front, slight three-quarter angle, handheld with light natural shake, white tile wall behind him. He holds one apple in each hand at chest height; the third apple touching the mug is visible at the bottom of the frame. He looks down at it with a small relaxed smile and says quietly in English: "Two out of three. Not bad." HARD CUT
Shot 4 (9-12s): camera directly above the countertop looking straight down, locked-off; he stands at the bottom edge of the frame. On the RIGHT side of the frame the white mug with the third apple touching it; on the LEFT side the tall glass and the glass jug. He places his two apples side by side in the middle, so all three apples and the mug stay fully inside the frame for the whole shot. Then he lifts the glass jug, pours water into the tall glass until it is two-thirds full and sets the jug back down. HARD CUT
Shot 5 (12-15s): over-the-shoulder from behind him, facing the tall black window, slow dolly-in. He lifts the glass and drinks one sip, then lowers it to chest height and looks at his reflection. The window reflection shows only him from the chest up holding the glass, and the lamp above him; the countertop is not visible in the reflection. His reflection copies his movement at the same time.

CONTINUITY: curly black hair, dark green sweater, silver watch on the LEFT wrist in every shot. Same kitchen as @Image1 in every shot. Exactly one tall glass exists: after he picks it up it is in his hand and nowhere else. Screen direction never flips. Motion in every shot.
LIGHTING: the white pendant lamp above the counter, neutral, same in every shot; the window stays dark.
AUDIO: quiet kitchen room tone. Soft taps of apples landing in his hands, one wooden knock and a short rolling sound when the apple hits the counter, a light clink against the mug, two soft knocks as the apples are set down, water pouring into the glass. He speaks only the one line in shot 3; nothing else is spoken. No music, no subtitles.
AVOID: yellow or orange color cast, plastic CGI look, extra people, a fourth apple, a second glass, fridge, stove, logos, readable text, slow motion.
````

### dosya: prompts/05_korku_tepki_15sn.txt
````text
# NOT: Test 4: korku/irkilme/rahatlama oyunculuğu, tek başlangıç karesi (prompts/argo/03_salon_kadin_DUZELTILMIS.txt). SONUÇ: 6 çekimin 5'i iyi. HATALAR: 'lips parted a few millimeters' -> ağız belirgin açıldı (adını anma kuralı); 'soft cool light' -> son çekim mavi/mor (R/B 0.88). Çözüm: 08 numaralı onarım + renk düzeltmesi.
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 15, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the first frame of the video. It sets the woman, her clothes, the living room, the door, the light and the color. Keep this exact room in every shot.

FORMAT: 15-second vertical video, 6 shots, 5 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Neutral white balance, true-to-life natural colors and skin tones, real unretouched skin texture, fine film grain, no CGI look.

SCENE: Late at night a woman reading alone on her sofa is startled by knocks on her front door, listens tensely while the door handle moves, then a text message on her phone tells her it is only her friend, and she relaxes.

CHARACTER: the woman from @Image1 — shoulder-length dark brown hair, oversized light grey hoodie, long dark grey sweatpants, white socks. Only she is visible in the whole video. The front door stays closed the whole time; nobody comes in.

GEOGRAPHY: she sits on the dark blue sofa; the closed white front door with the silver lever handle is behind her on the right side of the frame; the coffee table with the face-down phone and the white mug is in front of her.

PERFORMANCE: naturalistic, understated indie-film acting. Every reaction is small and realistic, about 30 percent intensity. Each reaction starts about 0.3 seconds after its cause, never at the same moment. She never freezes completely: during every reaction her breathing, eyes or fingers keep moving. She never looks into the camera. No wide eyes, no open mouth, no gasp, no scream, no jumping, no hand over the mouth, no head snap, no theatrical gestures.

Shot 1 (0-2.5s): same framing as @Image1, locked-off. She reads and turns one page with her right hand. At 1.8s three firm knocks sound on the door. At 2.1s her shoulders rise slightly and the book dips a few centimeters in her hands. HARD CUT
Shot 2 (2.5-5s): close-up of her face, three-quarter angle, handheld with light natural shake. Her eyebrows are lifted slightly and her lips are parted a few millimeters; she inhales quickly through her nose and holds her breath for a moment. Her eyes move to the right toward the door first, then she slowly turns her head toward the door. HARD CUT
Shot 3 (5-7.5s): over-the-shoulder from behind her head, toward the closed front door, slow push-in. The silver lever handle slowly moves down, stays down for a moment, then springs back up. The door stays closed. HARD CUT
Shot 4 (7.5-10s): medium shot from the front, locked-off, the closed door visible behind her. Still looking at the door, she slowly closes the book with one finger inside it, puts her feet down to the floor and leans forward a little. Her jaw tightens slightly and her lips press together; her chest rises and falls with slow controlled breaths. HARD CUT
Shot 5 (10-12.5s): top-down insert of the coffee table, locked-off. The face-down phone buzzes and vibrates a few millimeters on the wood next to the white mug. Her right hand enters the frame, picks the phone up and lifts it out of the frame. HARD CUT
Shot 6 (12.5-15s): close-up of her face, front, slight low angle, her face softly lit from below by the phone screen; the screen itself faces away from the camera. She reads; after a short beat her shoulders drop, she exhales slowly through her nose, closes her eyes for a moment, shakes her head slightly with a small closed-mouth smile of relief and says quietly in English: "Seriously, Emma..."

CONTINUITY: same hair, grey hoodie, dark grey sweatpants and white socks in every shot. Same room in every shot. The book stays in her hands until shot 4, then rests closed on her lap. The front door stays closed. Screen direction never flips. Motion in every shot, no static holds.
LIGHTING: the floor lamp with the white shade on the left is the only light, neutral, same direction in every shot; in shot 6 the phone screen adds a soft cool light from below.
AUDIO: quiet night room tone, a page turning, three firm wooden knocks at 1.8s, her quick breath in shot 2, the metal door handle clicking down and springing back up in shot 3, the phone vibrating on wood in shot 5. She speaks only the one line in shot 6; nothing else is spoken. No music, no subtitles.
AVOID: exaggerated facial expressions, horror-movie face, wide eyes, open mouth, the door opening, another person, yellow or orange color cast, plastic CGI look, readable text on the phone, logos, slow motion.
````

### dosya: prompts/06_iki_kisi_sevinc_v1_HATALI.txt
````text
# NOT: Test 5 v1 — KÖTÜ ÖRNEK. HATALAR ve sebepleri: (1) 'for half a second only his eyes and breathing move' -> 2 sn donma + ağzı açık şok yüzü; (2) 'a small crease forms between her eyebrows' -> iyi haberde endişeli yüz; (3) AVOID'de 'an envelope' -> kağıt zarfa döndü; (4) 'over his shoulder/toward her' -> bakış yönü ters (180° kuralı). Düzeltilmiş hali: 07.
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 15, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the first frame of the video. It sets both people, their clothes, the kitchen, the light and the color. Keep this exact kitchen in every shot.

FORMAT: 15-second vertical video, 5 shots, 4 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Bright soft daylight, neutral white balance, true-to-life natural colors and skin tones, real unretouched skin texture, fine film grain, no CGI look.

SCENE: On an ordinary morning a woman reads a letter at the kitchen table while her partner cooks. She slowly realizes it is the acceptance she has been waiting for. He notices her silence, she tells him, and after a beat of disbelief he laughs and hugs her.

CHARACTERS: MAN — early 30s, short dark curly hair, short trimmed beard, plain navy blue t-shirt; he stands at the counter on the right with a knife, a red bell pepper and a wooden cutting board. WOMAN — early 30s, long straight black hair in a low ponytail, mustard yellow cardigan over a white t-shirt; she sits at the small round white table on the left with one sheet of white paper and one glass of water. Only these two people exist.

PERFORMANCE: naturalistic, understated indie-film acting, about 30 percent intensity. Every reaction starts about 0.3 seconds after its cause. Nobody ever freezes: in every moment their hands, breathing or eyes keep moving. When a person is not speaking, their mouth stays closed. Nobody looks into the camera. No wide eyes, no gasp, no scream, no jumping, no hands over the mouth, no tears, no theatrical gestures.

Shot 1 (0-3s): same framing as @Image1, locked-off. He keeps slicing the pepper with steady short cuts and says casually without looking up, in English: "Was that the mail?" She does not answer; her eyes move left to right across the paper, reading line by line. HARD CUT
Shot 2 (3-6s): close-up of her face, three-quarter angle, the sheet of paper at the bottom edge of the frame with its back toward the camera, handheld with light natural shake, white cabinets behind her. Her eyes move along a line, stop, jump back to the start of the line and read it again more slowly. A small crease forms between her eyebrows. Her fingers tighten on the edges of the paper and the paper trembles very slightly. Her breathing becomes slower and deeper. Mouth closed. HARD CUT
Shot 3 (6-8.5s): medium close-up of him at the counter, from the side of the window, soft daylight on his face, white cabinets behind him. His knife slows down and stops on the board. He glances over his shoulder toward her with a small concerned frown and says softly, in English: "Hey... what is it?" HARD CUT
Shot 4 (8.5-11s): medium shot of her at the round white table, seen over his blurred right shoulder in the right foreground, the window on the left. She stands up slowly, turns the paper toward him with its back to the camera, her chin trembles slightly, and with a small unsteady smile she says quietly, in English: "I got in." HARD CUT
Shot 5 (11-15s): two-shot from the same angle as @Image1. He puts the knife down flat on the cutting board, and for half a second only his eyes and breathing move while he looks at her. Then a short disbelieving laugh breaks out of him and he says, in English: "No way..." He walks two steps to her and hugs her; she laughs softly against his shoulder, still holding the paper in one hand.

CONTINUITY: same hair and clothes in every shot. Same kitchen, same window on the left, same white table and same counter in every shot. Exactly one sheet of paper, always with its back toward the camera, no readable writing. The knife stays on the counter side, and is put down before the hug. The glass of water stays on the table. Screen direction never flips: she is on the left, he is on the right.
LIGHTING: soft daylight from the window on the left in every shot, neutral, same direction, no blue or orange cast.
AUDIO: quiet kitchen room tone, the knife tapping on the wooden board in shots 1 and 3, a soft paper rustle in shot 2, a chair scraping lightly when she stands in shot 4, the knife set down on wood in shot 5. Only these four lines are spoken, each by the named person: "Was that the mail?", "Hey... what is it?", "I got in.", "No way..." No music, no subtitles.
AVOID: exaggerated facial expressions, open mouth while silent, frozen faces, a third person, readable text on the paper, an envelope, extra glasses, yellow or orange color cast, plastic CGI look, slow motion.
````

### dosya: prompts/07_iki_kisi_sevinc_v2_DOGRU.txt
````text
# NOT: Test 5 v2 — 06'nın düzeltilmiş hali, tek seferde. SONUÇ: donma yok, olumlu gülümseme doğru, tek düz kağıt, 4 replik doğru kişide. KALAN: 5. çekimde 'same angle as @Image1' adamın doğrama EYLEMİNİ de geri getirdi (ilk 0,33 sn kırpıldı); 3. çekimde omuz üstü bakış hâlâ sağa (çekim hflip ile çevrildi).
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 15, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the first frame of the video. It sets both people, their clothes, the kitchen, the light and the color. Keep this exact kitchen in every shot.

FORMAT: 15-second vertical video, 5 shots, 4 hard cuts. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Bright soft daylight, neutral white balance, true-to-life natural colors and skin tones, real unretouched skin texture, fine film grain, no CGI look.

SCENE: On an ordinary morning a woman reads a letter at the kitchen table while her partner cooks. She slowly realizes it is the good news she has been hoping for. He notices her silence, she tells him, and he laughs with joy and hugs her. The mood is warm and happy.

CHARACTERS: MAN — early 30s, short dark curly hair, short trimmed beard, plain navy blue t-shirt; he stands at the counter on the right side of the kitchen with a knife, a red bell pepper and a wooden cutting board. WOMAN — early 30s, long straight black hair in a low ponytail, mustard yellow cardigan over a white t-shirt; she sits at the small round white table on the left side of the kitchen with one flat sheet of white paper and one glass of water. Only these two people exist.

GEOGRAPHY AND EYELINES: she is always on the left, he is always on the right. When she looks at him she looks toward the right edge of the frame. When he looks at her he looks toward the left edge of the frame.

PERFORMANCE: naturalistic, understated indie-film acting, about 30 percent intensity. Every reaction starts about 0.3 seconds after its cause and flows straight into the next action. Nobody pauses or holds a pose: their hands, heads and eyes are always moving. When a person is not speaking or laughing, their mouth stays closed. Nobody looks into the camera. No theatrical gestures.

Shot 1 (0-3s): same framing as @Image1, locked-off. He keeps slicing the pepper with steady short cuts and says casually without looking up, in English: "Was that the mail?" She does not answer; her eyes move left to right across the paper, reading line by line. HARD CUT
Shot 2 (3-6s): close-up of her face, three-quarter angle, the top edge of the flat sheet of paper at the bottom of the frame, handheld with light natural shake, white cabinets behind her. Her eyes stop on one line and read it again more slowly. Her eyebrows lift slightly, the corners of her mouth start to rise in a happy smile she is trying to hold back, lips pressed together, and she lets out a short breath through her nose. Her fingers tighten on the paper. HARD CUT
Shot 3 (6-8.5s): medium close-up of him at the counter, soft daylight on his face, white cabinets behind him. His knife slows down and he turns his head over his left shoulder, looking toward the left edge of the frame at her, with a curious half-smile, and says softly, in English: "Hey... what is it?" HARD CUT
Shot 4 (8.5-11s): medium shot of her alone at the round white table, the window behind her on the left. She stands up, looks toward the right edge of the frame at him, holds the flat sheet of paper up toward him, and with a bright, slightly shaky smile she says, in English: "I got in." HARD CUT
Shot 5 (11-15s): wide two-shot from the same angle as @Image1, she on the left, he on the right. Right away he sets the knife down flat on the cutting board while already turning toward her, breaks into a big joyful laugh and says, in English: "No way!" while he walks quickly to her. He hugs her tightly and lifts her slightly; she laughs against his shoulder, still holding the sheet of paper in one hand.

CONTINUITY: same hair and clothes in every shot. Same kitchen, same window on the left, same white table and same counter in every shot. Exactly one flat sheet of white paper, its blank back toward the camera, no readable writing. The knife stays on the cutting board after he puts it down. The glass of water stays on the table.
LIGHTING: soft daylight from the window on the left in every shot, neutral, same direction.
AUDIO: quiet kitchen room tone, the knife tapping on the wooden board in shots 1 and 3, a soft paper rustle in shot 2, a chair scraping lightly when she stands in shot 4, the knife set down on wood and both of them laughing in shot 5. Only these four lines are spoken, each by the named person: "Was that the mail?", "Hey... what is it?", "I got in.", "No way!" No music, no subtitles.
AVOID: exaggerated facial expressions, frozen faces, a third person, readable text on the paper, yellow or orange color cast, plastic CGI look, slow motion.
````

### dosya: prompts/08_onarim_yakin_plan_5sn.txt
````text
# NOT: Test 4 onarımı: ağız hatası yakın planda değil, geniş çekimin son 4 karesinde başlıyordu; ağzı kapalı son kare (frame 45) start_image. Shot 1 = tutamak (1 sn) -> %31 yakınlaşmış geldi, kullanılmadı; orijinal frame 45'ten doğrudan yeni yakın plana kesildi. SONUÇ: ağız kapalı, gözler önce kapıya sonra baş, donma yok, renk eşleşti.
# PARAMETRELER: {"model": "seedance_2_5", "mode": "omni_reference", "duration": 5, "resolution": "720p", "aspect_ratio": "9:16", "generate_audio": true, "use_unlim": true}  medias: ['start_image'] (değer = media_upload ile yüklenen başlangıç karesinin media_id'si)
# ---- PROMPT (aynen gönderildi) ----
@Image1 is the first frame of the video. It sets the woman, her clothes, the living room, the light and the color.

FORMAT: 5-second vertical video, 2 shots, 1 hard cut. Real-time motion at natural speed, no slow motion.

GLOBAL STYLE: photoreal short film, documentary realism, 24fps. Neutral white balance, true-to-life natural colors and skin tones, real unretouched skin texture, fine film grain, no CGI look.

SCENE: Late at night, a woman reading on her sofa has just heard three knocks on her front door, which is behind her on the right side.

PERFORMANCE: naturalistic, understated indie-film acting, about 30 percent intensity. Her mouth stays closed the whole video, lips together. She never looks into the camera. No theatrical gestures.

Shot 1 (0-1s): same framing as @Image1, locked-off. She keeps holding the open book; her shoulders rise slightly and the book dips a few centimeters. HARD CUT
Shot 2 (1-5s): close-up of her face, three-quarter angle, handheld with light natural shake, plain light grey wall behind her, warm-neutral light from the floor lamp on the left side of her face, same light as @Image1. Lips together. She inhales quickly through her nose, her eyebrows lift slightly, her eyes move toward the right edge of the frame first, then she slowly turns her head to the right toward the door, her breathing slow and controlled, her eyes keep moving.

CONTINUITY: same shoulder-length dark brown hair and oversized light grey hoodie in both shots.
AUDIO: quiet night room tone and her quick breath through the nose. Nobody speaks. No music.
AVOID: exaggerated facial expressions, horror-movie face, wide eyes, another person, yellow, orange or blue color cast, plastic CGI look, slow motion.
````

### dosya: prompts/argo/01_mutfak_adam.txt
````text
# NOT: Test 3 başlangıç karesi. Sayılar (tam 3 elma, hangi elde kaç tane), nesnelerin kadrajdaki yeri (kupa solda, bardak+sürahi sağda), tek ışık kaynağı ve 'no fridge, no stove' açıkça yazıldı.
# PARAMETRELER: model=gpt-image-2.6-sunburst size=1152x2048 quality=high
# ---- PROMPT ----
Photoreal vertical film still, documentary realism, shot on a 35mm lens at chest height, locked-off tripod. A small apartment kitchen at night. A man in his late 20s with short curly black hair, light stubble, wearing a dark green crewneck knit sweater and a silver wristwatch on his LEFT wrist, stands behind a light oak wooden countertop, framed waist-up, centered, looking at his hands with a calm, focused expression. He holds exactly three red apples: one apple in his left hand and two apples in his right hand, hands at chest height, about to start juggling. On the countertop in the lower part of the frame: at the left side of the frame one plain white ceramic mug; at the right side of the frame one empty tall clear drinking glass and one clear glass water jug full of water. Behind him: a plain white subway-tile wall. On the right side of the frame behind him: a tall black window, completely dark night outside. One white ceiling pendant lamp directly above the counter is the only light source; neutral white balance around 5000K, true-to-life natural skin tones and real-world colors, the mug reads clean white, the apples read deep natural red. Natural skin texture, fine film grain. Nothing else in the kitchen: no fridge, no stove, no other furniture, no other people, no text, no logos. No yellow or orange color cast.
````

### dosya: prompts/argo/02_salon_kadin_ILK_TASLAK.txt
````text
# NOT: Test 4 ilk taslağı: bacaklar çıplak çıktı. Video aşamasında içerik filtresini tetikleme riski yüzünden kullanılmadı, 03 ile yeniden üretildi.
# PARAMETRELER: model=gpt-image-2.6-sunburst size=1152x2048 quality=high
# ---- PROMPT ----
Photoreal vertical film still, documentary realism, 35mm lens at seated eye height, locked-off tripod. A small apartment living room at night. A woman in her late 20s with shoulder-length straight dark brown hair, no makeup look, wearing an oversized light grey hoodie, sits relaxed on a dark blue fabric sofa, framed from the knees up, slightly turned to the left of frame, reading an open paperback book held in both hands with a calm neutral expression. In front of her, at the bottom of the frame, a low wooden coffee table with one smartphone lying face down and one plain white mug. Behind her on the right side of the frame, in the background, a closed plain white apartment front door with a silver lever handle, clearly visible. Plain light grey wall. One floor lamp with a white shade beside the sofa on the left is the only light source; neutral white balance around 4500K, true-to-life natural skin tones and real-world colors, the mug reads clean white. Natural skin texture, fine film grain. No other people, no text, no logos, no pictures on the wall. No yellow or orange color cast.
````

### dosya: prompts/argo/03_salon_kadin_DUZELTILMIS.txt
````text
# NOT: Test 4 kullanılan kare: 'long dark grey sweatpants, fully clothed, white socks' eklendi. Kapı ve kolu kadrajda net görünür; telefon ve kupa masada sabitlendi.
# PARAMETRELER: model=gpt-image-2.6-sunburst size=1152x2048 quality=high
# ---- PROMPT ----
Photoreal vertical film still, documentary realism, 35mm lens at seated eye height, locked-off tripod. A small apartment living room at night. A woman in her late 20s with shoulder-length straight dark brown hair, no makeup look, wearing an oversized light grey hoodie and long dark grey sweatpants, fully clothed, white socks, sits relaxed with her feet tucked on a dark blue fabric sofa, framed from the knees up, slightly turned to the left of frame, reading an open paperback book held in both hands with a calm neutral expression. In front of her, at the bottom of the frame, a low wooden coffee table with one smartphone lying face down and one plain white mug. Behind her on the right side of the frame, in the background, a closed plain white apartment front door with a silver lever handle, clearly visible. Plain light grey wall. One floor lamp with a white shade beside the sofa on the left is the only light source; neutral white balance around 4500K, true-to-life natural skin tones and real-world colors, the mug reads clean white. Real unretouched skin with visible natural texture and slight under-eye shadows, not a beauty retouch, fine film grain. No other people, no text, no logos, no pictures on the wall. No yellow or orange color cast.
````

### dosya: prompts/argo/04_mutfak_cift.txt
````text
# NOT: Test 5 başlangıç karesi: iki kişi, ikisinin de yüzü net; konumlar (kadın solda arkada, adam sağda önde) sonraki tüm çekimlerin geografisini belirledi.
# PARAMETRELER: model=gpt-image-2.6-sunburst size=1152x2048 quality=high
# ---- PROMPT ----
Photoreal vertical film still, documentary realism, 35mm lens, locked-off tripod at standing chest height. A bright small home kitchen in the late morning, soft daylight from a large window on the left, neutral white balance around 5200K. In the foreground on the right, a man in his early 30s with short dark curly hair and a short trimmed beard, wearing a plain navy blue crew-neck t-shirt, stands at the counter facing the counter, his body in three-quarter profile, slicing a red bell pepper on a light wooden cutting board, calm neutral expression. Behind him in the middle ground on the left, a woman in her early 30s with long straight black hair tied in a low ponytail, wearing a mustard yellow knit cardigan over a white t-shirt, sits at a small round white kitchen table, holding a plain white A4 envelope in both hands, looking down at it with a neutral expression. On the table next to her: one glass of water. Both people are fully visible from the waist up, both faces clearly visible and in focus. White cabinets, light grey wall, a few green herbs in pots on the windowsill. Real unretouched skin with natural texture, true-to-life colors, fine film grain, not a beauty retouch. No other people, no text, no logos, no readable writing anywhere. No yellow or orange color cast on the skin.
````

---

# C. BETİKLER

Hepsi Linux + ffmpeg + python3 (opencv-python, numpy, faster-whisper) ile gerçek test videolarında doğrulandı. Kullanım her dosyanın başında.

### dosya: scripts/argo_image.sh
````bash
#!/bin/bash
# Argo (argolink.io) ile başlangıç karesi üretir: gpt-image-2.6-sunburst, 1152x2048 (9:16).
# Kullanım:
#   export ARGO_KEY=...          # anahtarı kullanıcıdan iste; ASLA dosyaya, prompta, commit'e yazma
#   argo_image.sh <prompt.txt> <cikti_klasoru> [model] [boyut]
# Çıktı: <klasor>/start_raw.png (tam çözünürlük), <klasor>/start_720.png (720x1280, video için),
#        ekrana ortalama R/B ve G/B oranı (renk kontrolü için; bkz. SKILL.md §4).
set -euo pipefail
PROMPT_FILE="$1"; OUT="$2"; MODEL="${3:-gpt-image-2.6-sunburst}"; SIZE="${4:-1152x2048}"
: "${ARGO_KEY:?ARGO_KEY ortam değişkeni yok. Anahtarı kullanıcıdan iste.}"
mkdir -p "$OUT"
python3 - "$PROMPT_FILE" "$MODEL" "$SIZE" > "$OUT/req.json" <<'E'
import json,sys
p=open(sys.argv[1]).read().strip()
print(json.dumps({"model":sys.argv[2],"size":sys.argv[3],"quality":"high","n":1,"prompt":p}))
E
curl -s --max-time 240 https://argolink.io/v1/images/generations \
  -H "Authorization: Bearer $ARGO_KEY" -H "Content-Type: application/json" \
  -d @"$OUT/req.json" -o "$OUT/resp.json"
python3 - "$OUT" <<'E'
import json,base64,sys
o=sys.argv[1]; d=json.load(open(o+"/resp.json"))
if "data" not in d: sys.exit("HATA: "+str(d)[:400])
open(o+"/start_raw.png","wb").write(base64.b64decode(d["data"][0]["b64_json"]))
E
rm -f "$OUT/resp.json"   # büyük base64 yanıtı tutma
ffmpeg -v error -y -i "$OUT/start_raw.png" -vf scale=720:1280:flags=lanczos "$OUT/start_720.png"
ffmpeg -v error -y -i "$OUT/start_raw.png" -vf scale=360:-1 "$OUT/preview.jpg"
python3 -c "
import cv2,sys;i=cv2.imread('$OUT/start_720.png').astype(float);b,g,r=[i[...,k].mean() for k in range(3)]
print(f'R/B {r/b:.3f}  G/B {g/b:.3f}  (nötr sahne hedefi R/B ~1.00-1.05; >1.08 ise colorchannelmixer ile nötrle)')"
echo "Hazır: $OUT/start_720.png  (önizleme: $OUT/preview.jpg — mutlaka gözle kontrol et)"
````

### dosya: scripts/higgsfield_put.sh
````bash
#!/bin/bash
# Higgsfield media_upload'un verdiği upload_url'e dosyayı yükler. 200 dönerse media_confirm çağır.
# Kullanım: higgsfield_put.sh <dosya.png> '<upload_url>' [content-type=image/png]
# Not: İmzalı URL "if-none-match" başlığını imzaya dahil ediyor; bu başlık olmadan 403 alınır.
set -euo pipefail
F="$1"; URL="$2"; CT="${3:-image/png}"
CODE=$(curl -s -o /dev/null -w "%{http_code}" -X PUT -H "Content-Type: $CT" -H "If-None-Match: *" --data-binary @"$F" "$URL")
echo "HTTP $CODE"; [ "$CODE" = "200" ]
````

### dosya: scripts/analyze.sh
````bash
#!/bin/bash
# Bir klibin ilk kontrolü: teknik bilgi, kesme noktaları, 0,5 sn arayla kontak tablosu.
# Kullanım: analyze.sh <video.mp4> <cikti_klasoru>
# Çıktı: <klasor>/all.jpg (tüm klip, 10 sütun, 2 fps), <klasor>/cuts.txt (kesme saniyeleri)
# Not: Kesme tespiti eşiği 0.25; el kamerası/flaşta yanlış kesme, benzer iki çekimde eksik kesme
#      çıkabilir. Kontak tablosuyla karşılaştırarak doğrula.
set -euo pipefail
V="$1"; O="${2:?ikinci argüman: çıktı klasörü}"; mkdir -p "$O"
ffprobe -v error -show_entries stream=codec_type,width,height,r_frame_rate,duration,sample_rate -of compact "$V"
ffmpeg -hide_banner -i "$V" -vf "select='gt(scene,0.25)',showinfo" -f null - 2>&1 \
  | grep -o 'pts_time:[0-9.]*' | sed 's/pts_time://' | tee "$O/cuts.txt" | sed 's/^/kesme @ /'
D=$(ffprobe -v error -show_entries format=duration -of csv=p=0 "$V")
ROWS=$(python3 -c "import math;print(math.ceil($D*2/10))")
ffmpeg -v error -y -i "$V" -vf "fps=2,scale=150:-1,tile=10x${ROWS}:padding=2" -frames:v 1 "$O/all.jpg"
echo "Kontak tablosu: $O/all.jpg (soldan sağa, her kare 0,5 sn; satır = 5 sn)"
````

### dosya: scripts/sheet.sh
````bash
#!/bin/bash
# Riskli bir anı yoğun karelerle tek görselde gösterir (yüz, el, nesne sayımı, birleşme noktası).
# Kullanım: sheet.sh <video> <baslangic_sn> <sure_sn> <fps> <cikti.jpg> [crop=w:h:x:y] [kare_genisligi]
# Örnek:   sheet.sh r.mp4 2.1 2.6 4 yuz.jpg               (2,1-4,7 sn arası saniyede 4 kare)
#          sheet.sh r.mp4 4.8 2.5 4 kol.jpg 360:400:0:500  (sadece bir bölgeyi kırparak — küçük nesneler için)
set -euo pipefail
V="$1"; SS="$2"; T="$3"; FPS="$4"; OUT="$5"; CROP="${6:-}"; W="${7:-180}"
N=$(python3 -c "import math;print(max(1,math.ceil($T*$FPS)))")
F="fps=$FPS"; [ -n "$CROP" ] && F="$F,crop=$CROP"
ffmpeg -v error -y -ss "$SS" -t "$T" -i "$V" -vf "$F,scale=$W:-1,tile=${N}x1:padding=2" -frames:v 1 "$OUT"
echo "$OUT: $N kare, $SS sn'den itibaren, her kare $(python3 -c "print(round(1/$FPS,3))") sn"
````

### dosya: scripts/motion.py
````python
#!/usr/bin/env python3
"""Çekim başına hareket ölçümü ve DONMA tespiti (Seedance'ın en sık oyunculuk hatası).

Kullanım: python3 motion.py <video.mp4> [--cuts 2.6,6.0,...] [--th 0.3]
  --cuts verilmezse ffmpeg sahne tespiti (eşik 0.25) kullanılır.

Ölçü: ardışık karelerin 180x320 gri sürümlerinin ortalama mutlak farkı (0-255 ölçeğinde).
Testlerden referans değerler (720x1280, 24 fps):
  - Normal oyunculuk / el kamerası çekimleri: ortalama 0.8-4.5
  - Sabit kamera, sakin okuma çekimi: 0.35-0.5  (donma DEĞİL, gözle bak)
  - Gerçek donma (ağzı açık, kıpırtısız "şok yüzü"): 0.22-0.27, ~2 sn sürdü
  - Küçük nesne olayı (kapı kolu iner) tüm karede ~0.44 görünür -> bölgeyi sheet.sh ile kırparak kontrol et
Kural: 0,5 sn'lik pencere ortalaması < --th (varsayılan 0.3) ve bu durum >= 1 sn sürüyorsa "DONMA ŞÜPHESİ".
Bu bir uyarıdır; karar her zaman karelere bakarak verilir.
"""
import argparse, subprocess, re
import cv2, numpy as np

ap = argparse.ArgumentParser()
ap.add_argument("video"); ap.add_argument("--cuts", default=None); ap.add_argument("--th", type=float, default=0.3)
a = ap.parse_args()

cap = cv2.VideoCapture(a.video); fps = cap.get(cv2.CAP_PROP_FPS) or 24
prev = None; d = []
while True:
    ok, f = cap.read()
    if not ok: break
    g = cv2.cvtColor(cv2.resize(f, (180, 320)), cv2.COLOR_BGR2GRAY).astype(np.float32)
    if prev is not None: d.append(float(np.abs(g - prev).mean()))
    prev = g
d = np.array(d); dur = (len(d) + 1) / fps

if a.cuts:
    cuts = [float(x) for x in a.cuts.split(",")]
else:
    out = subprocess.run(["ffmpeg", "-hide_banner", "-i", a.video, "-vf", "select='gt(scene,0.25)',showinfo",
                          "-f", "null", "-"], capture_output=True, text=True).stderr
    cuts = [float(x) for x in re.findall(r"pts_time:([0-9.]+)", out)]
bounds = [0.0] + cuts + [dur]
win = max(2, int(round(fps / 2)))
print(f"süre {dur:.2f} sn, kesmeler: {cuts}")
for i in range(len(bounds) - 1):
    s0, s1 = bounds[i], bounds[i + 1]
    a0, a1 = int(s0 * fps) + 2, int(s1 * fps) - 1      # kesme karelerinin sıçramasını dışarıda bırak
    seg = d[a0:a1]
    if len(seg) < win:
        print(f"çekim {i+1} ({s0:.2f}-{s1:.2f}): çok kısa"); continue
    w = np.convolve(seg, np.ones(win) / win, "valid")
    low = w < a.th
    # en uzun düşük-hareket serisi
    best = cur = 0; best_end = 0
    for k, v in enumerate(low):
        cur = cur + 1 if v else 0
        if cur > best: best, best_end = cur, k
    longest = (best + win - 1) / fps if best else 0.0
    flag = ""
    if longest >= 1.0:
        st = s0 + (a0 - int(s0 * fps) + best_end - best + 1) / fps
        flag = f"  <-- DONMA ŞÜPHESİ: ~{longest:.1f} sn, yaklaşık {st:.2f} sn'den itibaren"
    print(f"çekim {i+1} ({s0:5.2f}-{s1:5.2f}): ort {seg.mean():.2f}  en düşük 0,5sn {w.min():.2f} "
          f"@ {s0 + (w.argmin() + 2) / fps:.2f}s{flag}")
````

### dosya: scripts/color.py
````python
#!/usr/bin/env python3
"""Çekim başına renk ölçümü (R/B, G/B, parlaklık) + renk düzeltme önerisi.

Kullanım: python3 color.py <video.mp4> [--cuts 2.1,4.8,...] [--target 1.03]
          python3 color.py <kare.png>                 (tek görsel: başlangıç karesi kontrolü)

Yorumlama (testlerden):
  - Nötr beyaz ışıklı geniş çekim: tüm kare R/B ~1.00-1.08. >1.08 sarı, >1.25 belirgin sarı/turuncu.
  - Ten ağırlıklı yakın plan doğal olarak daha sıcaktır: R/B ~1.20-1.30 normal.
  - Ahşap masa üstü insert: ~1.39 normal (içerik sıcak).
  - R/B < 0.95 veya G/B < 0.9 olan ten yakın planı = mavi/mor kayma (ör. "cool phone light" yazınca 0.88/0.81).
  En sağlam kural: AYNI ışıktaki komşu çekimlerle karşılaştır; içerik farkını renk kayması sanma.
Öneri formülü kanal çarpanı verir: colorchannelmixer=rr=..:gg=..:bb=..  (gözle kontrol et, gerekirse yumuşat)
"""
import argparse, subprocess, re, sys
import cv2, numpy as np

ap = argparse.ArgumentParser()
ap.add_argument("path"); ap.add_argument("--cuts", default=None); ap.add_argument("--target", type=float, default=None)
a = ap.parse_args()

def stats(f):
    b, g, r = [f[..., k].astype(np.float64).mean() for k in range(3)]
    return r / b, g / b, (r + g + b) / 3

def suggest(rb, gb, target_rb, target_gb=1.0):
    # kırmızı ve maviyi zıt yönde bölüştür, yeşili G/B hedefine çek
    k = (target_rb / rb) ** 0.5
    rr, bb = k, 1 / k
    gg = (target_gb / gb) * bb
    return f"colorchannelmixer=rr={rr:.2f}:gg={gg:.2f}:bb={bb:.2f}"

if a.path.lower().endswith((".png", ".jpg", ".jpeg", ".webp")):
    rb, gb, l = stats(cv2.imread(a.path))
    print(f"R/B {rb:.3f}  G/B {gb:.3f}  parlaklık {l:.1f}")
    if rb > 1.08: print("sıcak -> öneri:", suggest(rb, gb, a.target or 1.03, min(gb, 1.02)))
    sys.exit()

cap = cv2.VideoCapture(a.video if hasattr(a, "video") else a.path); fps = cap.get(cv2.CAP_PROP_FPS) or 24
if a.cuts:
    cuts = [float(x) for x in a.cuts.split(",")]
else:
    out = subprocess.run(["ffmpeg", "-hide_banner", "-i", a.path, "-vf", "select='gt(scene,0.25)',showinfo",
                          "-f", "null", "-"], capture_output=True, text=True).stderr
    cuts = [float(x) for x in re.findall(r"pts_time:([0-9.]+)", out)]
vals = {}; n = 0
while True:
    ok, f = cap.read()
    if not ok: break
    t = n / fps; n += 1
    i = sum(1 for c in cuts if c <= t)
    vals.setdefault(i, []).append(stats(f))
bounds = [0.0] + cuts + [n / fps]
for i in sorted(vals):
    rb, gb, l = np.mean(vals[i], axis=0)
    note = ""
    if rb < 0.95 or gb < 0.9: note = "  <-- mavi/mor kayma şüphesi; öneri: " + suggest(rb, gb, a.target or 1.10, 0.98)
    elif rb > 1.25: note = "  <-- çok sıcak (içerik mi ışık mı? gözle bak)"
    print(f"çekim {i+1} ({bounds[i]:5.2f}-{bounds[i+1]:5.2f}): R/B {rb:.3f}  G/B {gb:.3f}  parlaklık {l:5.1f}{note}")
````

### dosya: scripts/transcribe.py
````python
#!/usr/bin/env python3
"""Replik kontrolü: kelime zamanlı transkripsiyon (faster-whisper small, CPU int8).

Kullanım: python3 transcribe.py <video_veya_ses> [--lang en] [--novad]

ÖNEMLİ (testlerde görüldü):
- VAD kapalıyken Whisper sessiz/oda sesli bölümde uydurma metin üretir
  ("Thank you for watching!", kapı vuruşundan "I"). Varsayılan VAD açık.
- Çok konuşmacılı ve gürültülü klipte kelime zamanları kayabilir (VAD kapalıyken "hey" 1,4-6,8 sn çıktı).
  Zamanlamayı VAD açık sonuçla, kesme noktalarıyla ve ağız hareketiyle doğrula.
- Kurulum yoksa: pip install faster-whisper   (ilk çalıştırmada model indirilir)
"""
import subprocess, sys, argparse
import numpy as np
from faster_whisper import WhisperModel

ap = argparse.ArgumentParser()
ap.add_argument("path"); ap.add_argument("--lang", default="en"); ap.add_argument("--novad", action="store_true")
a = ap.parse_args()
# ffmpeg ile 16 kHz mono float32'ye çöz (bazı PyAV sürümleri doğrudan dosya açarken hata veriyor)
raw = subprocess.run(["ffmpeg", "-v", "error", "-i", a.path, "-ac", "1", "-ar", "16000", "-f", "f32le", "-"],
                     capture_output=True, check=True).stdout
audio = np.frombuffer(raw, np.float32)
m = WhisperModel("small", device="cpu", compute_type="int8")
segs, _ = m.transcribe(audio, language=a.lang, word_timestamps=True, vad_filter=not a.novad)
n = 0
for s in segs:
    n += 1
    print(f"[{s.start:6.2f}-{s.end:6.2f}] {s.text.strip()}")
    for w in s.words:
        print(f"     {w.start:6.2f}-{w.end:6.2f} {w.word.strip()}")
if n == 0:
    print("(konuşma bulunamadı)")
````

### dosya: scripts/ecc_align.py
````python
#!/usr/bin/env python3
"""İki kareyi hizalama (aynı çekimin ortasından birleştirilen iki klip arasındaki kadraj kayması).

1) Ölç:     python3 ecc_align.py measure <A.mp4> <A_kare_no> <B.mp4> <B_kare_no> [--mask y0:y1,...]
   A'nın karesi referans, B'nin karesi hizalanacak olan. Çıktı: korelasyon (cc) ve 2x3 affine matris.
   - cc ~0.99+ ve ölçek 0.96-1.04 -> küçük kayma, "apply" ile düzelt (testte ölçek 1.033 çıktı, kalan sapma <0.1 px).
   - ölçek 1'den %10'dan fazla farklı (testte 0.76 = %31 yakınlaşma) -> model kadrajı değiştirmiş;
     warp kurtarmaz (kırpma = çözünürlük kaybı), o kısmı kullanma.
   --mask: hareketli kişiyi dışarıda bırakmak için sadece sabit arka plan bantlarını kullan.
           Biçim "satır0:satır1" veya "s:sütun0:sütun1" (virgülle birden çok). Örn: 0:200,880:1280,s:0:120,s:600:720

2) Uygula:  python3 ecc_align.py apply <B.mp4> <ilk_kare> <kare_sayisi> <cikti.mp4> "a b c d e f"
   (matris satır satır 6 sayı). Çıktı yüksek kaliteli ara dosyadır (crf 12, sessiz); kurguda kullan.
"""
import sys, subprocess
import cv2, numpy as np

W_, H_ = 720, 1280

def frame(v, n, gray=True):
    pf = "gray" if gray else "bgr24"
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", v, "-vf", f"select='eq(n,{n})'", "-frames:v", "1",
                          "-f", "rawvideo", "-pix_fmt", pf, "-"], capture_output=True, check=True).stdout
    shp = (H_, W_) if gray else (H_, W_, 3)
    return np.frombuffer(raw, np.uint8).reshape(shp)

def parse_mask(s):
    m = np.zeros((H_, W_), np.uint8)
    for part in s.split(","):
        p = part.split(":")
        if p[0] == "s": m[:, int(p[1]):int(p[2])] = 1
        else: m[int(p[0]):int(p[1]), :] = 1
    return m

if sys.argv[1] == "measure":
    A, an, B, bn = sys.argv[2], int(sys.argv[3]), sys.argv[4], int(sys.argv[5])
    mask = parse_mask(sys.argv[sys.argv.index("--mask") + 1]) if "--mask" in sys.argv else None
    a = frame(A, an).astype(np.float32) / 255; b = frame(B, bn).astype(np.float32) / 255
    w = np.eye(2, 3, dtype=np.float32)
    # template=B, input=A: çıkan matris doğrudan B'ye warpAffine ile uygulanınca B, A'ya oturur
    cc, w = cv2.findTransformECC(b, a, w, cv2.MOTION_AFFINE,
                                 (cv2.TERM_CRITERIA_EPS | cv2.TERM_CRITERIA_COUNT, 200, 1e-6), mask, 5)
    print(f"cc {cc:.4f}"); print("matris:", " ".join(f"{x:.6g}" for x in w.flatten()))
    print(f"ölçek x {w[0,0]:.3f} y {w[1,1]:.3f}, kayma x {w[0,2]:.1f}px y {w[1,2]:.1f}px")
elif sys.argv[1] == "apply":
    B, first, cnt, out = sys.argv[2], int(sys.argv[3]), int(sys.argv[4]), sys.argv[5]
    w = np.array([float(x) for x in sys.argv[6].split()], np.float32).reshape(2, 3)
    dec = subprocess.Popen(["ffmpeg", "-v", "error", "-i", B, "-vf", f"select='gte(n,{first})'", "-vsync", "0",
                            "-frames:v", str(cnt), "-f", "rawvideo", "-pix_fmt", "bgr24", "-"], stdout=subprocess.PIPE)
    enc = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "bgr24", "-s", f"{W_}x{H_}",
                            "-r", "24", "-i", "-", "-c:v", "libx264", "-crf", "12", "-pix_fmt", "yuv420p", out],
                           stdin=subprocess.PIPE)
    for _ in range(cnt):
        buf = dec.stdout.read(W_ * H_ * 3)
        if len(buf) < W_ * H_ * 3: break
        f = np.frombuffer(buf, np.uint8).reshape(H_, W_, 3)
        enc.stdin.write(cv2.warpAffine(f, w, (W_, H_), flags=cv2.INTER_LANCZOS4,
                                       borderMode=cv2.BORDER_REPLICATE).tobytes())
    enc.stdin.close(); enc.wait(); print("yazıldı:", out)
else:
    print(__doc__)
````

### dosya: scripts/loudness.sh
````bash
#!/bin/bash
# Final ses seviyesi: -14 LUFS (±1), true peak <= -1 dB. Görüntüye dokunmaz (-c:v copy).
# Kullanım: loudness.sh <girdi.mp4|mkv> <cikti.mp4> [hedef_LUFS=-14]
# Neden tek geçişli loudnorm değil: oda sesi + sert efektler çok dinamik (LRA 12-18); loudnorm -14'e ulaşmadı.
# Zincir: kompresör -> kazanç -> 192 kHz'de limiter (true peak'i yakalar) -> 48 kHz.
# Kazanç otomatik bulunur (en fazla 5 deneme, ±0,5 LU).
set -euo pipefail
IN="$1"; OUT="$2"; T="${3:--14}"
measure(){ ffmpeg -hide_banner -i "$1" -af ebur128=peak=true -f null - 2>&1 | awk '/I:/{i=$2} /Peak:/{p=$2} END{print i, p}'; }
G=10
for try in 1 2 3 4 5; do
  ffmpeg -v error -y -i "$IN" -c:v copy -af "acompressor=threshold=-26dB:ratio=3:attack=5:release=120:makeup=1,volume=${G}dB,aresample=192000,alimiter=limit=0.7:attack=1:release=50:level=false,aresample=48000" -c:a aac -b:a 192k -movflags +faststart "$OUT"
  read I P < <(measure "$OUT")
  echo "deneme $try: kazanç ${G} dB -> ${I} LUFS, tepe ${P} dBFS"
  D=$(python3 -c "print(round($T-($I),1))")
  python3 -c "import sys;sys.exit(0 if abs($D)<=0.5 else 1)" && break
  G=$(python3 -c "print(round($G+$D,1))")
done
````

---

# D. TEST GÜNLÜĞÜ (ham kayıt; kurallar A bölümünde birleştirildi)

## Seedance 2.5 — Zor Test Klibinden Çıkan Dersler (7 Aralık 2026)

Test sahnesi: gece mutfak, 3 elmayla jonglörlük → bir elma kazara düşer, sekip kupaya yuvarlanır → replik ("Two out of three. Not bad.") → bardağa su dökme → karanlık camda yansımayla içme. 15 sn, 9:16, 720p, Higgsfield ücretsiz (unlim) mod.

Dosyalar (videolar repo kökünde; özet ve güncel kurallar için `../SKILL.md`):
- `seedance_test1_ilk_deneme.mp4` — ilk ham deneme (yalnız yazı, t2v)
- `seedance_test1_final.mp4` — 3 parça onarım + kurgu sonrası hatasız final
- `seedance_test2_tek_seferde.mp4` — tüm kurallar yazılıp tek seferde, onarımsız üretilen kontrol klibi
- `seedance_test3_argo_tek_kare.mp4` — aynı sahne, Argo (gpt-image-2.6-sunburst) ile üretilmiş tek başlangıç karesiyle
- `seedance_test5_sevinc_iki_kisi_v1.mp4` — iki kişili olumlu şaşkınlık testi (mektup → "I got in." → "No way!" → sarılma), ilk sürüm
- `seedance_test5_sevinc_iki_kisi_v2.mp4` — aynı sahne, 31-34 numaralı kurallar uygulanarak tek seferde yeniden üretildi
- `seedance_test4_korku_tepki_final.mp4` — korku testi, 2. çekim yeniden üretildi + son çekim renk düzeltmesi
- `seedance_test5_sevinc_iki_kisi_final.mp4` — v2'nin kurguda onarılmış hali
- `seedance_test4_korku_tepki.mp4` — oyunculuk testi: gece kapı çalınır, irkilme → gerilim → kapı kolu iner → telefon mesajı → rahatlama + replik

### Sonuç özeti

| Deneme | Yöntem | Sonuç |
|---|---|---|
| İlk deneme | t2v, iyi prompt | Elma düşmedi, sahneye 4. elma girdi, elma sayısı çekimden çekime değişti, 2 çekimde mekan değişti (buzdolabı) |
| Onarım 1 | Son sağlam kare = start_image, kalan 12 sn | Düşüş, yuvarlanma, replik, mekan doğru; masa çekiminde 3. elma kadraj dışı, yansımada 2 elma + fazladan bardak, birleşmede %3 kadraj kayması |
| Onarım 2 | Son sağlam kare = start_image, kalan 7 sn + 1 sn "tutamak" | 3 elma + kupa kadrajda, yansımada fazlalık yok; küçük lamba silueti ve yansıma kenarındaki elmalar kırparak giderildi |
| Tek seferde (kontrol) | t2v, bütün kurallar promptta | Düşüş, yuvarlanma, replik, yansıma doğru; jonglörlükte 4 elma, mekana ocak eklendi, tepeden çekimde kupa ve 3. elma yok |

**Ana ders:** Hatasızlık tek bir mükemmel promptla gelmiyor. Sadece yazıyla (t2v) model sayıyı ve mekan düzenini kilitleyemiyor. Hatasız üretim = **referans görsel + kısa ve net çekimler + kare kare kontrol + hatalı noktadan onarım + kurguda kırpma**.

### Kurallar (öğrenilenler)

### Planlama ve prompt
1. **Sayı/mantık açısından kritik olay, ilgili tüm nesnelerin aynı anda göründüğü çekimde geçsin.** Yakın planda düşüş istenince model elmayı düşürmedi; geniş planda istenince düşürdü.
2. **Arka planı her çekim satırında tekrar yaz** ("white tile wall behind him") ve istenmeyeni adıyla yasakla ("No fridge"). Bir kez tarif etmek yetmiyor.
3. **t2v'de mekan ve nesne düzeni kilitlenmiyor** (ocak eklendi, kupa yer değiştirdi). Film üretiminde her sahne için mekan referans görseli ve gerekirse başlangıç karesi kullan (omni_reference).
4. **Tepeden/insert çekimlerde kadraj içeriği talimatı t2v'de tutmuyor; başlangıç karesiyle (start_image) tutuyor.** Kritik düzen gereken çekimi referanslı üret.
5. **Yansıma/ayna:** Yansımanın göstereceği şeyi en aza indir ("reflection shows only him from the chest up; the countertop is not visible in the reflection"). Yansımadaki nesneler (elma sayısı, bardak) en kolay bozulan şey.
6. **Tek nesne kilidi:** "Exactly one tall glass exists: after he picks it up it is in his hand and nowhere else" → fazladan bardak sorunu kalktı.
7. **İçerik filtresi:** Masum sahne bile reddedilebiliyor. İlk prompttaki beden kelimeleri ("swallow", "skin pores", "fingertips", "lip-sync") çıkarılınca geçti. Bu kelimeleri kullanma; reddedilen promptu aynen tekrar gönderme.
8. Jonglörlük gibi aynı nesnenin tekrar ettiği hızlı hareketlerde model nesne sayısını artırabiliyor (kontrol klibinde 4 elma). Bu tür çekimleri referansla başlat ve kontrolde sayıyı kare kare say.

### Onarım
9. **Onarım = son sağlam kareyi start_image ver, sadece kalanı yaz.** Model bu kareden başlıyor; olmuş biteni tekrar anlatma ("He has already said his line; nobody speaks").
10. **Onarımın başına 1 sn "tutamak" çekim koy** (başlangıç karesiyle aynı çekim boyu), kurguda kes. Böylece birleşme bir hard cut'a denk gelir.
11. **Aynı çekimin ortasından birleştirirsen kadraj ~%3 kayabilir.** OpenCV ECC ile kaydı ölç ve warpAffine ile hizala (kalan sapma < 0,1 px oldu). Mümkünse birleşmeyi kesmeye denk getir.
12. Başlangıç karesini vermeden önce rengini ölç; sıcaksa hafif nötrleştir (R/B > 1,08 → `colorchannelmixer=rr=0.96:gg=1.01:bb=1.04`).
13. Küçük artefaktları (kadraj kenarındaki lamba silueti, yansıma kenarındaki nesneler) yeniden üretmek yerine kurguda %15-25 punch-in kırpma ile temizle.

### Kontrol
14. Her klip: 0,5 sn arayla kontak tablosu + riskli anlarda 4-6 fps yoğun kare + kesme tespiti + kelime zamanlı transkripsiyon. Nesneleri her çekimde **say**.
15. **Whisper sessiz/oda sesli klipte uydurma metin üretebilir** ("Thank you for watching!"). Konuşma olmayan klipte VAD açık transkripsiyon + saniye saniye RMS ile doğrula.
16. Seedance çekim sürelerine ±0,5-1 sn uyuyor ama replik her 3 denemede de doğru çekime ve doğru kişiye düştü.

### Teknik
17. **Ücretsiz (unlim) modda aynı anda yalnız 1 iş çalışıyor** (sunucu hatası: "max 1 concurrent job"). Planlamayı sıralı yap; bekleme sırasında kurgu/kontrol işlerini yürüt.
18. Bir 15 sn klip ~6-10 dk sürüyor; bazen dakikalarca "waiting" sırasında bekliyor.
19. Ses: oda sesi + sert foley çok dinamik (LRA ~18), tek geçişli loudnorm -14'e ulaşmıyor. Çözüm: `acompressor=threshold=-26dB:ratio=3` → kazanç → 192 kHz'de `alimiter` (limit ~0,7) → -13,9 LUFS, true peak -2,8 dB.
20. GitHub'a koymadan önce videoyu crf 21-22 ile yeniden kodla (gren yüzünden crf 17 dosyası 58 MB oluyor).

### Tek başlangıç karesi testi (Argo gpt-image-2.6-sunburst)

21. **Video başına tek başlangıç karesi** (birden çok referans görsel değil) büyük fark yaptı: jonglörlüğün her karesinde 3 elma, mekan ve kişi sabit, düşüş/yuvarlanma/replik doğru. Tek hata: tepeden çekimde 3. elma eksikti, start_image onarımıyla düzeltilebilir. Birden çok görsel verince model her birine "ulaşmaya" çalışıp atlama yapıyor.
22. Başlangıç karesinde çıplak bacak/ten gibi detaylar filtreyi tetikleyebiliyor; kıyafeti tam kapalı tarif et ("fully clothed, long sweatpants").
23. Karenin rengini yüklemeden önce ölç ve nötrle (Argo kareleri genelde hafif sıcak, R/B ~1,10).

### Oyunculuk / tepki testi (irkilme, korku, rahatlama)

Sonuç: Tepkiler saçmalamadı ve donmadı; 6 çekimin 5'i doğrudan kullanılabilir.

| Çekim | İstenen | Sonuç |
|---|---|---|
| 1 Geniş | Kapı çalınınca omuzlar hafif kalkar | ✓ Küçük, doğal irkilme |
| 2 Yakın | Kaşlar hafif, gözler önce, sonra baş döner | Gözler→baş sırası ✓; **ağız fazla açık** (prompttaki "lips parted" abartıldı) |
| 3 Kapı kolu | Kol iner, bekler, geri kalkar | ✓ (küçük bölge olduğu için hareket ölçümü düşük çıktı, karelerle doğrulandı) |
| 4 Gerilim | Kitabı kapatır, ayakları iner, dudakları bastırır | ✓ Donmadı, sürekli küçük hareket var; kitap bir an "V" gibi katlandı |
| 5 Telefon | Titrer, el alır | ✓ |
| 6 Rahatlama | Nefes verir, göz kapar, gülümser, replik | ✓ Çok doğal; **güçlü mavi renk kayması** (telefon ışığı "cool" diye yazıldı) |

24. **Tepkiyi duyguyla değil fiziksel mikro işaretle yaz**, ~%30 yoğunluk: "shoulders rise slightly", "the book dips a few centimeters", "eyes move first, then the head turns". Bu sıralı tarif (önce göz, sonra baş) doğal görünüyor.
25. **Tepki nedeninden ~0,3 sn sonra başlasın** diye yaz ("starts about 0.3 seconds after its cause"); eşzamanlı tepki yapay duruyor.
26. **Donmayı önlemek için gerilim anına sürekli bir fiziksel eylem ver** (kitabı kapatmak, ayakları yere indirmek, kontrollü nefes) + "never freezes completely: her breathing, eyes or fingers keep moving". Sadece "she listens tensely" yazarsan model donuyor.
27. **İstemediğin yüz hareketini adıyla bile anma.** "lips parted a few millimeters" → ağız belirgin açıldı. Bunun yerine sessizken "mouth closed" yaz; yasak listesi (no wide eyes, no gasp, no open mouth, no hand over mouth, no head snap) işe yarıyor.
28. **Ekran ışığını "cool" diye tarif etme**; tüm çekimi maviye boyuyor. "soft neutral light from the phone screen" yaz, kurguda R/B ölçüp düzelt.
29. Küçük nesne olayları (kapı kolu) tek başına bir çekimde ve ana olay olarak yazılınca çalışıyor.
30. Whisper, sessiz başlangıçtaki kapı vuruşlarından "I" uydurdu; VAD açıkken boş çıktı. Kural 15 geçerli.

### İki kişili olumlu şaşkınlık testi (v1)

Sahne: kadın mektubu okur, iyi haber olduğunu fark eder; adam sessizliği fark eder, kadın söyler, adam inanamayıp güler ve sarılır. 4 replik, 2 kişi.

Doğru çıkanlar: 4 repliğin hepsi doğru kişide ve doğru sırada (0,0 / 5,7 / 9,8 / 13,3 sn); iki kişinin kimliği sabit; sarılma doğal; bıçak tezgâhta kaldı.

31. **"Yarım saniye dursun" gibi bir duraksama anı asla yazma.** "for half a second only his eyes and breathing move" → model bunu **2 saniyelik donmaya** çevirdi (hareket ölçümü 0,25, normalin ~1/20'si), üstelik ağzı yarı açık klasik "şok yüzü"yle. Modelin duraksamaları ~4 kat uzattığı ve en saçma tepkilerin buradan çıktığı görüldü. Çözüm: tepkiyi bir sonraki eyleme bağla ("right away he sets the knife down while already turning toward her, breaks into a laugh").
32. **Duygunun yönünü (olumlu/olumsuz) belirleyen işareti mutlaka yaz.** "a small crease forms between her eyebrows" → iyi haber okuyan kadın endişeli/üzgün göründü. Olumlu şaşkınlık için: "the corners of her mouth start to rise in a smile she is trying to hold back, lips pressed together". Ayrıca SCENE satırına ortamın havasını yaz ("The mood is warm and happy").
33. **Yasak listesine nesne adı yazma.** AVOID'e "an envelope" yazınca kâğıt zarfa dönüştü (kural 27'nin nesne versiyonu: modele adını verdiğin şeyi getiriyor). İstediğini olumlu tarif et: "one flat sheet of white paper".
34. **Bakış yönünü kadraj kenarıyla yaz.** "over his shoulder" / "toward her" yetmedi; 3. ve 4.-5. çekimlerde yön ters döndü (180° kuralı bozuldu). Yaz: "she is always on the left… when he looks at her he looks toward the left edge of the frame".
35. Çekim sınırına yakın replikler bir önceki çekime taşabiliyor ("Hey" 5,7 sn'de, kesme 6,0 sn'de) — J-cut gibi duruyor, genelde sorun değil; kesin olması gerekiyorsa repliği çekimin ortasına koy.

### İki kişili test (v2) — düzeltilmiş kurallarla tek seferde

| Sorun (v1) | Kural | v2 sonucu |
|---|---|---|
| Adam 2 sn donup ağzı açık kaldı | 31: duraksama yazma, tepkiyi sonraki eyleme bağla | ✓ Donma yok; 0,8 sn içinde döner, güler, yürür, sarılır. Çekimdeki en düşük hareket sarılma anında |
| İyi haberde endişeli yüz | 32: duygunun yönünü belirleyen işaret + sahnenin havası | ✓ Kendini tutan gülümseme, çok doğal |
| Kâğıt zarfa döndü | 33: yasak listesinde nesne adı yok, "one flat sheet of white paper" | ✓ Tek düz kâğıt |
| Bakış yönü ters | 34: bakış yönünü kadraj kenarıyla yaz | Kısmen: kadının bakışı ve 5. çekimin düzeni ✓, adamın 3. çekimdeki omuz üstü bakışı hâlâ sağa |

36. **"same angle as @Image1" sonraki bir çekimde başlangıç karesinin *eylemini* de geri getiriyor.** 5. çekimde adam, 3. çekimde durmuş olmasına rağmen yeniden biber doğramaya başladı. Başlangıç karesinin açısını yeniden kullanırken anlık durumu da yaz: "he is already half-turned toward her with the knife resting in his hand; he is no longer slicing".
37. Arkası dönük birinin omuz üstü bakışında yön, kadraj kenarı yazılsa bile tutmayabiliyor. Bakış yönü kritikse yüzü kameraya dönük bir açı seç ya da çekimi start_image onarımıyla yeniden üret.
38. Whisper çok konuşmacılı ve gürültülü klipte kelime zamanlarını yayabiliyor (v2'de "hey" 1,4-6,8 sn göründü). Replik zamanlamasını kesme noktalarıyla ve kare kare ağız hareketiyle doğrula.

**Oyunculuk özeti:** Seedance'ta saçma veya donuk tepkinin iki ana sebebi (1) promptta yazılı bir duraksama/bekleme anı ve (2) duygunun yönünü belirtmeyen nötr yüz işaretleri. Tepkiyi "neden → 0,3 sn → küçük fiziksel işaret → hemen bir sonraki eylem" zinciri olarak yazınca hem korku hem sevinç doğal çıktı.

### Kalan hataların onarımı

| Klip | Hata | Yöntem | Sonuç |
|---|---|---|---|
| Test 4 | Yakın planda ağız açık (çekimin tamamı) | Ağzı kapalı son sağlam kare (frame 45) start_image + 1 sn tutamak + yeni yakın plan; promptta "mouth stays closed, lips together" | ✓ Ağız kapalı, gözler önce kapıya, sonra baş; donma yok, renk eşleşiyor |
| Test 4 | Son çekimde mavi-mor ten (R/B 0,88) | Kurguda `colorchannelmixer=rr=1.15:gg=1.07:bb=0.89` | ✓ Telefon ışığının hafif serinliği kaldı, mor gitti |
| Test 4 | Kitabın "V" görünmesi | İnceleme | Hata değil: istenen "parmağı içinde kitabı kapatma" hareketi |
| Test 5 | 3. çekimde bakış yönü ters | Çekimi kurguda yatay çevirme (`hflip`); arka plan simetrik, yazı yok | ✓ Ses ve dudak senkronu bozulmadan düzeldi, yeniden üretim gerekmedi |
| Test 5 | 5. çekim yeniden doğramayla başlıyor | Çekimin ilk 0,33 sn'si (8 kare) kırpıldı, ses birleşmesine 13 ms fade | ✓ Çekim, bıçağı bırakıp dönmesiyle başlıyor |

39. **Hatanın başladığı kareyi kare kare bul; onarım karesi onun öncesinden seçilmeli.** Ağzın açılması yakın planda değil, geniş çekimin son 4 karesinde başlamıştı. Start_image o karelerden biri olsaydı hata yeni klibe taşınırdı.
40. **Tutamak çekimi "same framing" yazılsa bile farklı kadrajla gelebiliyor** (burada %31 yakınlaşma, ECC ölçeği 1,31). Tutamağı asla kullanılacak görüntü olarak planlama; orijinalin son sağlam karesinden doğrudan yeni çekime kes.
41. **Yeniden üretmeden önce kurgu çözümlerini dene:** bakış yönü / ekran yönü hatasında yatay çevirme (arka planda yazı, logo veya asimetrik tanıdık bir nesne yoksa), yanlış başlangıçta birkaç kare kırpma, renk kaymasında kanal düzeltmesi. Bu yöntemler ses ve dudak senkronunu korur, kredi ve kuyruk beklemesi gerektirmez.
42. **Değiştirilen çekimde sesi de parça parça birleştir:** orijinal ses (vuruşlar) → yeni klibin sesi (nefes) → orijinal ses (replik), her birleşmede 13-20 ms fade. Sonraki çekimlerde görüntü ve ses aynı miktarda kaydığı için dudak senkronu korunur; VAD açık transkripsiyonla doğrula.

---

# E. KAYNAKLAR (testlerden önceki araştırmanın linkleri)

**Kaynaklar:**
- [Higgsfield – Seedance 2.5 Complete Prompting Guide](https://higgsfield.ai/blog/seedance-2-5-prompting-guide)
- [Higgsfield – How to Use Seedance](https://higgsfield.ai/creator-hub/help-center/ai-models/how-do-i-use-seedance)
- [Grailogic – How to Prompt Seedance 2.5 (test edilmiş)](https://grailogic.com/articles/seedance-2-5-prompt-guide/)
- [Luma AI – Seedance 2.5 Complete Guide](https://lumalabs.ai/learning-center/articles/seedance-2-5-complete-guide)
- [Krea – Seedance 2.5 Prompt Guide](https://www.krea.ai/blog/seedance-2-5-prompt-guide)
- [Atlas Cloud – Seedance 2.5 Camera Control Guide](https://www.atlascloud.ai/blog/tips/seedance-2.5-camera-control-guide)
- [OpenArt – Seedance 2.5 Prompt Guide](https://openart.ai/blog/seedance-2-5-prompt-guide/)
- [Elser – Seedance 2.5 Prompt Guide](https://www.elser.ai/news/seedance-2-5-prompt-guide)
- [PixVerse – Seedance 2.5 Prompt Guide](https://pixverse.ai/en/blog/seedance-2-5-prompt-guide)
- [cdance – Seedance 2.5 Prompt Guide](https://cdance.net/blog/seedance-2-5-prompt-guide)
- [Seeddance.io – Seedance 2.5 Prompt Guide](https://www.seeddance.io/blog/seedance-2-5-prompt-guide)

---

# AÇMA KODU

Bölüm B ve C'deki dosyaları diske yazar (bu dosyayı `HEPSI_BIR_ARADA.md` olarak kaydettiysen):
```python
import re, os, sys
src = sys.argv[1] if len(sys.argv) > 1 else "HEPSI_BIR_ARADA.md"
t = open(src, encoding="utf-8").read()
for path, body in re.findall(r"### dosya: (\S+)\n````\w*\n(.*?)````\n", t, re.S):
    full = os.path.join("seedance_kit", path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    open(full, "w", encoding="utf-8").write(body)
    if path.endswith((".sh", ".py")): os.chmod(full, 0o755)
    print("yazıldı:", full)
```
