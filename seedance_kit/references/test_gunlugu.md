# Seedance 2.5 — Zor Test Klibinden Çıkan Dersler (7 Aralık 2026)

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

## Tek başlangıç karesi testi (Argo gpt-image-2.6-sunburst)

21. **Video başına tek başlangıç karesi** (birden çok referans görsel değil) büyük fark yaptı: jonglörlüğün her karesinde 3 elma, mekan ve kişi sabit, düşüş/yuvarlanma/replik doğru. Tek hata: tepeden çekimde 3. elma eksikti, start_image onarımıyla düzeltilebilir. Birden çok görsel verince model her birine "ulaşmaya" çalışıp atlama yapıyor.
22. Başlangıç karesinde çıplak bacak/ten gibi detaylar filtreyi tetikleyebiliyor; kıyafeti tam kapalı tarif et ("fully clothed, long sweatpants").
23. Karenin rengini yüklemeden önce ölç ve nötrle (Argo kareleri genelde hafif sıcak, R/B ~1,10).

## Oyunculuk / tepki testi (irkilme, korku, rahatlama)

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

## İki kişili olumlu şaşkınlık testi (v1)

Sahne: kadın mektubu okur, iyi haber olduğunu fark eder; adam sessizliği fark eder, kadın söyler, adam inanamayıp güler ve sarılır. 4 replik, 2 kişi.

Doğru çıkanlar: 4 repliğin hepsi doğru kişide ve doğru sırada (0,0 / 5,7 / 9,8 / 13,3 sn); iki kişinin kimliği sabit; sarılma doğal; bıçak tezgâhta kaldı.

31. **"Yarım saniye dursun" gibi bir duraksama anı asla yazma.** "for half a second only his eyes and breathing move" → model bunu **2 saniyelik donmaya** çevirdi (hareket ölçümü 0,25, normalin ~1/20'si), üstelik ağzı yarı açık klasik "şok yüzü"yle. Modelin duraksamaları ~4 kat uzattığı ve en saçma tepkilerin buradan çıktığı görüldü. Çözüm: tepkiyi bir sonraki eyleme bağla ("right away he sets the knife down while already turning toward her, breaks into a laugh").
32. **Duygunun yönünü (olumlu/olumsuz) belirleyen işareti mutlaka yaz.** "a small crease forms between her eyebrows" → iyi haber okuyan kadın endişeli/üzgün göründü. Olumlu şaşkınlık için: "the corners of her mouth start to rise in a smile she is trying to hold back, lips pressed together". Ayrıca SCENE satırına ortamın havasını yaz ("The mood is warm and happy").
33. **Yasak listesine nesne adı yazma.** AVOID'e "an envelope" yazınca kâğıt zarfa dönüştü (kural 27'nin nesne versiyonu: modele adını verdiğin şeyi getiriyor). İstediğini olumlu tarif et: "one flat sheet of white paper".
34. **Bakış yönünü kadraj kenarıyla yaz.** "over his shoulder" / "toward her" yetmedi; 3. ve 4.-5. çekimlerde yön ters döndü (180° kuralı bozuldu). Yaz: "she is always on the left… when he looks at her he looks toward the left edge of the frame".
35. Çekim sınırına yakın replikler bir önceki çekime taşabiliyor ("Hey" 5,7 sn'de, kesme 6,0 sn'de) — J-cut gibi duruyor, genelde sorun değil; kesin olması gerekiyorsa repliği çekimin ortasına koy.

## İki kişili test (v2) — düzeltilmiş kurallarla tek seferde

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

## Kalan hataların onarımı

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
