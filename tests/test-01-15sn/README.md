# Test 01: 15 saniyelik deneme sahnesi

**Amaç:** Kurduğumuz iş akışını tek bir sahnede uçtan uca denemek:
1. GPT Image 2.6 Sunburst ile karakter tutarlılığı
2. Seedance 2.5 ile çok çekimli sahne
3. Türkçe tek replik ve dudak senkronu

**Nerede çalıştırılacak:** Sınırsız modun çalıştığı yerlerden birinde:
- higgsfield.ai web sitesi, model menüsünde **Unlimited düğmesi AÇIK**
- Higgsfield bağlantısı kurulu **claude.ai sohbeti, Claude Cowork veya ChatGPT**

Claude Code'dan çalıştırılırsa krediden düşüyor: 15 sn 720p video 105 kredi, görsel başına 2 kredi. Bunu Higgsfield'ın kendi yanıtı doğruladı.

**Sahne:** İstanbul'da bir apartman mutfağı, gece. Anne, oğlunun sakladığı bir mektubu bulmuş. Tek Türkçe replik var.

Sahne araştırmadaki kurallara göre tasarlandı:
- 2 karakter var.
- Kamera göz hizasında.
- Hızlı hareket yok.
- Mektup zaten masada duruyor, yani el ile nesne alma etkileşimi yok.
- Tek konuşan ve tek replik var.
- Son çekim statik.

---

## ADIM 1: Karakter anchor görselleri (GPT Image 2.6 Sunburst)
**Ayarlar:** model `GPT Image 2.6` (Sunburst), resolution **2k**, quality **high**, aspect ratio **9:16** (tam boy için dikey), 1 görsel.

### 1A: KARAKTER 1 (anne)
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

### 1B: KARAKTER 2 (oğul)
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

**Kontrol:**
- [ ] Annede ben sağ yanakta mı?
- [ ] Oğulda yara sol kaşta mı?
- [ ] Gözler simetrik mi?
- [ ] Ayaklar kadrajda mı?
- [ ] Yazı ya da logo yok mu?

Bu kontrollerden geçmeyen görseli **yeniden üret, düzeltme yapma.**

### 1C: İfade sheet'leri (her karakter için 1 tane, anchor referans olarak verilir)
Dudak senkronu için dişleri gösteren güçlü bir ifade şart.
```
Using Image 1 as the exact identity reference, create a 3x2 grid of face close-ups of the same person
on a flat light-grey background: neutral, wide open-mouth smile showing teeth, angry with teeth visible,
crying, shocked, speaking mid-word. Keep the face, skin tone, hair, mole/scar and wardrobe collar identical to Image 1.
Change only the expression. Neutral white balance. No text labels, no names, no logo, no watermark.
```
Ayarlar: 2k, quality **xhigh**, 3:2 oran.

---

## ADIM 2: Mekân plakası (boş mutfak)
**Ayarlar:** 2k, high, **16:9**.
```
SCENE: Photorealistic film still of an empty small apartment kitchen in Istanbul at night, no people.
DETAILS: Small square wooden table with two chairs in the center, a window on the left wall showing
cold blue streetlight and blurred apartment lights outside, white tiled wall, an old refrigerator on the right,
one warm pendant lamp hanging directly above the table. A single folded white letter lies on the table.
Eye-level camera, 35mm lens look, medium-wide framing.
LIGHTING: Warm pendant lamp as key from above, cold blue window light as fill from the left. Neutral white balance.
CONSTRAINTS: No people, no text, no readable signs, no logo, no watermark.
```

---

## ADIM 3: Storyboard ilk karesi (karakterler + mekân)
**Referanslar (bu sırayla yüklenir):** Image 1 = anne anchor, Image 2 = oğul anchor, Image 3 = mutfak plakası.
**Ayarlar:** 2k, xhigh, 16:9.
```
Image 1: identity anchor of CHARACTER 1. Image 2: identity anchor of CHARACTER 2. Image 3: location plate.
COMBINE, DON'T REINTERPRET. Location exactly as Image 3, including the folded letter on the table.
CHARACTER 1 (from Image 1) stands screen-left beside the window, facing right, arms crossed, looking at the letter.
CHARACTER 2 (from Image 2) sits screen-right at the table, looking up at her. Static held pose.
Medium-wide shot, eye level. Keep both faces, hair and wardrobe identical to their references.
Change only pose and position. Neutral white balance. No text, no logo, no watermark, no other people.
```

**Kontrol:**
- [ ] Anne solda, oğul sağda mı?
- [ ] Mektup masada mı?
- [ ] İki yüz anchor'larla aynı mı?

---

## ADIM 4: Seedance 2.5 video (15 saniye)
**Ayarlar:**
- model `Seedance 2.5`
- mode **omni_reference** (sitede "Reference")
- duration **15**
- resolution **720p**
- aspect ratio **16:9**
- generate_audio **açık**

**Referanslar (bu sırayla yüklenir):**
- Image 1: storyboard ilk karesi (start_image / ilk kare rolü)
- Image 2: anne anchor
- Image 3: anne ifade sheet'i
- Image 4: oğul anchor
- Image 5: oğul ifade sheet'i
- Image 6: mutfak plakası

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

### Video kontrolü (izle: 1 kez sesli, 1 kez sessiz, 1 kez yarım hızda)
- [ ] Yüzler 4 çekimde de aynı mı? Anne sağ yanakta ben, oğul sol kaşta yara.
- [ ] Anne solda, oğul sağda mı? Taraf değiştirmediler mi?
- [ ] Mektup hep katlı ve masada mı?
- [ ] Kesmeler yaklaşık 4, 9 ve 13. saniyelerde mi? Fazladan kesme var mı?
- [ ] Türkçe replik **kelimesi kelimesine** doğru mu? (en kritik test)
- [ ] Dudaklar sese uyuyor mu? Ağız m, b, p seslerinde kapanıyor mu?
- [ ] Müzik ya da altyazı çıktı mı?
- [ ] Abartılı mimik var mı?

**Sonuca göre karar:**
- Türkçe replik doğru ve senkronlu çıkarsa diyaloğu Seedance ile üretmeye devam ederiz.
- Replik değişirse ya da senkron bozuksa **B planına** geçeriz: repliği ElevenLabs ile üretip `audio_references` olarak veririz ya da kurguda ekleriz.

---

## Bütçe özeti (kredi modunda yapılsaydı)
| Adım | Adet | Kredi |
|---|---|---|
| Anchor görseller (2k high) | 2 | 4 |
| İfade sheet'leri (2k xhigh) | 2 | yaklaşık 4–6 |
| Mekân plakası | 1 | 2 |
| Storyboard karesi (xhigh) | 1 | yaklaşık 2–3 |
| Seedance 2.5, 15 sn, 720p | 1 | **105** |
| **Toplam** | | **yaklaşık 117–120** |

Araştırmaya göre üretimlerin yaklaşık %25'i kullanılamıyor. Bu yüzden Unlimited modda çalıştırmak çok daha mantıklı.
