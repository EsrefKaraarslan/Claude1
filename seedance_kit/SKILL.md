---
name: seedance-hatasiz-uretim
description: Seedance 2.5 (Higgsfield) ile hatasız kısa film klibi üretme yöntemi — Argo gpt-image başlangıç karesi, test edilmiş prompt kuralları (özellikle doğal tepki/şaşırma/korku oyunculuğu ve donmanın önlenmesi), kare kare kalite kontrolü, son sağlam kareden onarım ve ffmpeg kurgu tarifleri. Seedance, Higgsfield, AI video, dikey dizi, mikro drama, tepki oyunculuğu, video onarımı işlerinde kullan.
---

# Seedance 2.5 — Hatasız Üretim Rehberi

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
