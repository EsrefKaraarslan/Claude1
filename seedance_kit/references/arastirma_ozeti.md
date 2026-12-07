# Seedance 2.5 araştırma özeti (testlerden ÖNCE yapılan kaynak taraması)

> Bu belge testlerden önce, kaynaklardan derlendi. Testlerle doğrulanan/düzeltilen kurallar için asıl kaynak `../SKILL.md`'dir. Çelişki varsa SKILL.md geçerlidir. Özellikle: §6'daki "lips part a few millimeters" örneği testte ağzı fazla açtırdı — KULLANMA (SKILL.md §5.4).

Higgsfield'ın kendi rehberini, test yapılmış bağımsız rehberleri (Grailogic, Luma, Krea, Atlas Cloud) ve senin daha önce denediğin "Dikey Kısa Film Dizisi — AI Video Üretim Kuralları" dokümanını birleştirdim. Kaynaklar birbiriyle çeliştiğinde, gerçekten test yapmış olanı ve senin denenmiş kurallarını esas aldım.

## 1. Higgsfield'da kullanacağımız ayarlar

| Ayar | Değer | Neden |
|---|---|---|
| Model | `seedance_2_5` | Ücretsiz üretim hakkı bu modeli kapsıyor |
| Mod | `t2v` (sadece yazı) veya `omni_reference` (görsel referanslı) | Referanslı üretim daha öngörülebilir sonuç veriyor |
| Çözünürlük | 720p | Ücretsiz hak ve senin kuralın; Higgsfield da ilk denemeler için 720p öneriyor |
| Süre | Klip başına 15 sn | 30 sn'lik klipte kayma artıyor ve onarmak zorlaşıyor. 30 sn lazımsa aynı referanslarla iki tane 15 sn'lik klip üretiyoruz |
| En-boy | 9:16 (dikey) veya 16:9 | Formatı doğrudan istenen oranda üretiyoruz; sonradan kırpılan görüntü yumuşuyor |
| Ses | `generate_audio: true` | Ortam sesi ve efektler aynı üretimde çıkıyor. Müziği sonradan ekliyoruz |
| Ödeme | `use_unlim: true` | Kredi harcamaz. Kredin zaten 10, bir klip 35 tutuyor |

Bilinmesi gerekenler:
- Higgsfield'daki Seedance 2.5'te ayrı bir negatif prompt alanı, seed (tekrar üretilebilirlik) ayarı ya da kamera kilidi yok. Hepsini prompt içinde yazıyoruz.
- Kare hızı 24 fps, değiştirilemiyor.

## 2. Prompt yapısı

Bütün kaynaklar aynı noktada birleşiyor: prompt bir yönetmen brifi gibi yazılıyor, tek parça metin ama etiketli bölümlerden oluşuyor. Sıra şu:

1. **Referans eşlemesi** (en üstte). Her görsele tek bir görev veriyoruz ve neyin alınmayacağını da yazıyoruz: `@Image1 defines only her face… do not copy its background or lighting`.
2. **GLOBAL STYLE.** Görünüm, renk, format ve gerçek zamanlı hareket bir kez burada belirtiliyor.
3. **SCENE.** Tek cümlelik hikâye.
4. **CHARACTERS.** Her karakterin 2-3 sabit özelliği.
5. **LOCATION.** Yüzeyler, malzemeler, renkler, kadrajın iki yanında ne olduğu. Higgsfield'a göre çekimler arasındaki kaymanın en yaygın sebebi belirsiz bırakılan mekân.
6. **FIRST FRAME / BLOCKING.** Kim nerede duruyor, nereye bakıyor, ne tarafa hareket ediyor.
7. **SHOT BY SHOT.** Her çekimin saniye aralığı, çekim boyu, tek eylemi ve bitiş durumu. Her çekim `HARD CUT` ile bitiyor.
8. **OPTICS / CAMERA, PHYSICS, LIGHTING.**
9. **AUDIO** sonda.
10. **AVOID.** En sonda, kısa ve o sahneye özel. Uzun, genel yasak listeleri sahne tarifiyle yarışıyor.

## 3. Süre ve tempo

- **15 sn = 5-7 çekim**, her biri 2-3 sn. Zaman çizelgesinde boşluk bırakmıyoruz.
- **Her çekime süre veriyoruz.** Verilmezse model başta fazla oyalanıyor ve son çekimi kesiyor.
- **Her çekimde tek ana eylem olacak.** İnsan veya ürün hareket ediyorsa çekim 1,5 sn'den kısa olmamalı. Son çekim en az 2 sn olmalı.
- **Durağan bekleme yok.** Prompta `No static holds, motion on every beat` ekliyoruz.
- **Ağır çekim kendiliğinden geliyor.** "Slowly", "calmly", "glides" gibi yumuşak kelimeler her şeyi ağır çekime çeviriyor. Çözüm: `Real-time motion, no slow motion`.

## 4. Kamera

- **Her çekime adı olan tek bir hareket ve süresi.** Örnek: `Push-in on a dolly from waist to chest framing over 3 seconds`.
- **Belirsiz kelimeler kamerayı bozuyor.** "Cinematic", "epic", "smooth pan", "dramatic zoom" titrek ve hızlı hareket üretiyor.
- **Modelin anladığı hareket adları:** dolly in, push in, pull back wide, truck left, arc shot, orbit, crane up, handheld follow, `locked-off tripod, camera does not move`.
- **Her çekimde tek ve sabit bir lens.** Örnekler: `fixed 50mm`; ya da görüş açısıyla 84° ≈ 24mm, 47° ≈ 50mm, 29° ≈ 85mm.
- **Kamerayı bir olaya bağlıyoruz.** Örnek: `push-in starts only after the cup tips`.

## 5. Referanslar ve karakter tutarlılığı

- **Görsellere yükleme sırasıyla atıf yapıyoruz:** `@Image1`, `@Image2`. Önce yüklenen görsel daha ağır basıyor.
- **6-8 görsel ideal.** Üst sınır 30 görsel, 10 video, 10 ses dosyası. Birbirine benzeyen çok yüz kimliği bulanıklaştırıyor.
- **Her karakter için bir karakter kartı:** gri fon, solda yüz yakın çekimi, ortada önden tam boy, sağda arkadan.
- **Aksesuar kartın görselinde de olmalı.** Sadece metinde yazınca model şapkayı fötr ya da kovboy şapkasına çevirdi.
- **Kusurlu veya tüm sahneyi gösteren görseli referans vermiyoruz.** Model kusurları da birebir kopyalıyor.
- **Kimlik bloğunu her prompta aynen yapıştırıyoruz.** Karakter kadrajdan çıkıp geri girdiğinde 2-3 özelliği tekrar yazıyoruz.
- **Klip asla başlangıç karesinden daha gerçekçi olmaz.** Yüz zayıfsa onu karede düzeltiyoruz.

## 6. Oyunculuk ve eylem (dokümanındaki en kritik kural)

Seedance duygu kelimelerini en yüksek şiddette oynuyor. "Shocked" yazınca gözler fal taşı gibi açılıyor. Bu yüzden:

- **Her prompta bir PERFORMANCE bloğu:** `Naturalistic, understated indie-film acting… about 30% intensity. Nobody looks into the camera.`
- **Duygunun adı yerine 2-3 küçük, görünür işaret:** `eyebrows lift slightly, lips part a few millimeters`.
- **Eylemi bir fiziksel zincir olarak yazıyoruz:** tetik, hazırlık, hareket, temas, tepki, durulma. Niyeti de belirtiyoruz (kazara mı, bilerek mi): `He never throws the keys`.
- **Duygu durumundan sonra davranışı yazıyoruz.** Luma'nın örneği: "Her jaw sets. She lowers her chin…" Yani "She becomes determined" demiyoruz.

## 7. Gerçekçilik, renk ve ışık

- **Plastik "yapay zekâ yüzüne" karşı:** `Natural skin texture with pores, fine film grain, no retouch, no CGI sheen`.
- **Sarılığa karşı:** `Neutral white balance around 5000K, true-to-life skin tones` yazıyoruz ve sahneye nötr bir obje koyuyoruz (`the mug reads clean white`). "Warm", "golden", "amber" kelimelerini kullanmıyoruz.
- **Işığın kaynağını ve yönünü yazıyoruz:** `low sun from screen-left through the window`. Tek bir ana kaynak, her çekimde aynı yönden geliyor. Neyin olmadığını da söylemek işe yarıyor: `NOT golden-hour, NOT teal-and-orange`.
- **Yazı, logo, rakam üretmiyoruz.** Bunlar sonradan ekleniyor. İçeriği olan objeleri boş bırakmıyoruz: `covered in dense handwritten lines, too blurred to read`. Sadece "no text" yazınca mektup bomboş çıktı.

## 8. Ses ve diyalog

- **Replik, zaman damgası ve konuşanla birlikte tırnak içinde yazılıyor:** `At 3 s the man says, quietly and tired: "We missed the last train."` Konuşmayan kişi için `Her mouth stays closed` ekliyoruz.
- **5-8 sn'lik bir çekimde en fazla 1-2 kısa replik.** Konuşan yüz orta-yakın planda ve en fazla 3/4 açıdan görünmeli. Uzun replik ağız senkronunu bozuyor.
- **Dil:** Dil ayarı yok. Dili ve aksanı prompt içinde yazıyoruz. Türkçe dudak senkronu belgelenmiş dillerin listesinde yok, o yüzden riskli.
- **Her zaman:** `No music, no subtitles`. Müziği kurgu aşamasında ekliyoruz.

## 9. Sık görülen hatalar ve çözümleri

| Hata | Çözüm |
|---|---|
| Her şey ağır çekim | `Real-time motion`, zaman damgalı olaylar |
| Son çekim kısa kalıyor | Her çekime saniye bütçesi |
| Karakter kesmeden sonra değişiyor | Tek, temiz bir kart; her çekimde 2-3 özelliği tekrar yazmak |
| Referansın arka planı kopyalanıyor | `defines only…; do not copy background` |
| Ürüne olmayan parçalar ekleniyor | 2-3 açıdan sıkı ürün fotoğrafı ve `exactly one` |
| Kamera sarsılıyor veya kendiliğinden zoom yapıyor | Adı olan tek hareket ve sabit lens |
| Altyazı görüntüye basılıyor | `No subtitles` |
| Eller, kalabalıklar, sıvı sıçraması bozuk çıkıyor | Test edilmiş bir çözümü yok: kadraj dışında bırakmak veya hiç yazmamak |
| Kapı açılırken bir parçası yok oluyor | Kapıyı açık başlatmak |
| Masum bir prompt reddediliyor | Aynı promptu tekrar göndermemek; sadeleştirmek |

Problemlerin çoğu 5-8. saniye arasında ortaya çıkıyor. Bu yüzden her klibi sonuna kadar kare kare kontrol edeceğim.

## 10. Hazır prompt şablonu

```
@Image1: character card of <NAME> — face ONLY from the left close-up panel; outfit (<exact outfit>) from the middle and right panels. Do NOT copy the grey background or panel layout.

GLOBAL STYLE: photoreal short film, documentary realism, vertical 9:16, 24fps, real-time motion, no slow motion, hard cut every 2-3 s. Neutral white balance ~5000K, true-to-life skin tones, natural skin texture with pores, fine film grain, no retouch.
SCENE: <one sentence>.
CHARACTER: <NAME> — <3 fixed traits>. Only these people exist: <list>.
LOCATION: <surfaces, materials, colors, what is left/right of frame>.
PERFORMANCE: Naturalistic, understated acting, ~30% intensity. Nobody looks into the camera.

Shot 1 (0-2.5s): <size/angle>, <one action>, <end state>. Camera: <one named move>, fixed <lens>. HARD CUT
Shot 2 (2.5-5s): ...
...
Shot 6 (12.5-15s): ...; ends on <final state>.

CONTINUITY: <traits> in every shot; screen direction never flips. No static holds.
LIGHTING: <one source + direction>, consistent in every shot.
AUDIO: <ambience>, <foley tied to shots>. No music, no subtitles. <dialogue or "Nobody speaks">.
AVOID: yellow/orange cast, golden-hour grade, plastic CGI look, extra people, logos, readable text.
```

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