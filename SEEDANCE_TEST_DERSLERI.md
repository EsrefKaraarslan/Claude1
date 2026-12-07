# Seedance 2.5 — Zor Test Klibinden Çıkan Dersler (7 Aralık 2026)

Test sahnesi: gece mutfak, 3 elmayla jonglörlük → bir elma kazara düşer, sekip kupaya yuvarlanır → replik ("Two out of three. Not bad.") → bardağa su dökme → karanlık camda yansımayla içme. 15 sn, 9:16, 720p, Higgsfield ücretsiz (unlim) mod.

Dosyalar:
- `seedance_test1_ilk_deneme.mp4` — ilk ham deneme (yalnız yazı, t2v)
- `seedance_test1_final.mp4` — 3 parça onarım + kurgu sonrası hatasız final
- `seedance_test2_tek_seferde.mp4` — tüm kurallar yazılıp tek seferde, onarımsız üretilen kontrol klibi

## Sonuç özeti

| Deneme | Yöntem | Sonuç |
|---|---|---|
| İlk deneme | t2v, iyi prompt | Elma düşmedi, sahneye 4. elma girdi, elma sayısı çekimden çekime değişti, 2 çekimde mekan değişti (buzdolabı) |
| Onarım 1 | Son sağlam kare = start_image, kalan 12 sn | Düşüş, yuvarlanma, replik, mekan doğru; masa çekiminde 3. elma kadraj dışı, yansımada 2 elma + fazladan bardak, birleşmede %3 kadraj kayması |
| Onarım 2 | Son sağlam kare = start_image, kalan 7 sn + 1 sn "tutamak" | 3 elma + kupa kadrajda, yansımada fazlalık yok; küçük lamba silueti ve yansıma kenarındaki elmalar kırparak giderildi |
| Tek seferde (kontrol) | t2v, bütün kurallar promptta | Düşüş, yuvarlanma, replik, yansıma doğru; jonglörlükte 4 elma, mekana ocak eklendi, tepeden çekimde kupa ve 3. elma yok |

**Ana ders:** Hatasızlık tek bir mükemmel promptla gelmiyor. Sadece yazıyla (t2v) model sayıyı ve mekan düzenini kilitleyemiyor. Hatasız üretim = **referans görsel + kısa ve net çekimler + kare kare kontrol + hatalı noktadan onarım + kurguda kırpma**.

## Kurallar (öğrenilenler)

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
