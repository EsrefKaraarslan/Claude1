# Mobil uygulama: elin tamamını almak ve çizgileri doğru tespit etmek

Bu belge, bugüne kadar yaptığımız el okumasından çıkan dersleri mobil uygulamanın tasarımına çeviriyor. İki soruya cevap veriyor:
1. Kullanıcıdan elin tamamını en sağlıklı nasıl alırız?
2. Çizgileri daha net görmek ve sistemi iyileştirmek için neler yapabiliriz?

---

## 1. Bugünkü deneyimden çıkan dersler

**Video yerine fotoğraf.** Video kareleri sıkıştırılmış ve bulanık. Elle yerleştirilen çizgiler bu yüzden yanlış uzunlukta ve yönde çıktı. Fotoğraf gelince kalp çizgisinin bittiği yer, kader çizgisinin başladığı yer ve Merkür çizgisinin seyri değişti.

**Elin bazı bölgeleri hiç görünmedi.** İki fotoğrafta da parmak uçları kadrajın dışında kaldı; sol fotoğrafta başparmağın bir kısmı da kesik. Avucun dış kenarı (ilişki çizgileri, Ay tepesinin şekli) hiçbir görüntüde yoktu. Başparmağın esnekliği ve elin sertliği görüntüden anlaşılmadı.

**En zor iş, hangi kırışığın hangi çizgi olduğuna karar vermek.** Sağ elde akıl çizgisinin başını kalp çizgisinin devamı sanmıştık. Kırışığı bulmak tek başına yetmiyor; elin geometrisine göre etiketlemek gerekiyor.

**İşe yarayan yöntem.**
1. Işık farkı düzleniyor.
2. Kırışık haritası çıkarılıyor.
3. Ara noktalar arasında en derin kırışıktan geçen yol bulunuyor.
4. Çizginin bittiği yer, kırışığın zayıfladığı noktadan ölçülüyor.

Bu yöntem `araclar/cizgi-izleme/` altında. Uygulamanın çekirdeği bunun otomatikleşmiş hali olacak.

**Yapay zekâ ile görüntü iyileştirme kullanılmamalı.** Üretken süper çözünürlük olmayan çizgiyi "uydurabilir". Netlik yalnızca gerçekten çekilmiş birden çok kareden elde edilmeli.

---

## 2. Elin tamamını almak: çekim akışı

Bir el okuyucusu eli yalnızca avuçtan okumaz. Elin şekli, parmakların boyu ve duruşu, başparmağın açısı ve esnekliği, tırnaklar, tepelerin dolgunluğu, avucun dış kenarı ve bilek çizgileri de okumaya girer. Bunların her biri ancak belirli bir açıdan görünür. Bu yüzden tek fotoğraf yerine, uygulamanın adım adım yönettiği kısa bir çekim akışı gerekiyor. Her el için aynı akış tekrarlanır; önce baskın el çekilir.

| # | Çekim | Ne görünür | Nasıl |
|---|---|---|---|
| 1 | **Avuç, tam** | Elin şekli, parmak boyları, ana çizgiler, tepeler, bilezikler | Avuç düz, parmaklar hafif açık. Parmak uçlarından bileğin 3 cm altına kadar her şey kadrajda. Telefon avuca paralel |
| 2 | **Avuç, yakın seri** | İnce çizgiler, çizgi uçları, işaretler | Avucun ortası kadrajı doldurur. 8–15 karelik seri çekim, sonra birleştirme |
| 3 | **Dış kenar (serçe tarafı)** | İlişki çizgileri, Ay tepesinin şekli, pasif Mars | El yan çevrilir, avucun kenarı kameraya bakar |
| 4 | **Başparmak tarafı** | Başparmağın boğumları, açısı, Venüs tepesinin yüksekliği | El diğer yana çevrilir |
| 5 | **Eğik çekim (45°)** | Tepelerin dolgunluğu. Düz çekimde tepeler görünmez | Avuç hafif yana yatırılır, iki yönden |
| 6 | **El sırtı** | Tırnaklar (şekil, renk, ay), boğumlar, parmak düğümleri | El ters çevrilir, parmaklar düz |
| 7 | **Doğal duruş** | Parmakların kendiliğinden nasıl açıldığı | "Elinizi rahatça kaldırın" denir, poz verdirilmez |
| 8 | **Esneklik videosu (3–4 sn)** | Başparmağın ve parmakların geriye esnemesi | Başparmak ve parmaklar diğer elle hafifçe geriye itilir. Açı, el iskeletinden ölçülür |
| 9 | **Kısa soru formu** | Görüntüden anlaşılmayanlar | Baskın el, yaş, elin sertliği/yumuşaklığı, el sıcaklığı |

Parmak uçlarındaki parmak izi desenleri (ilmek, girdap, kemer) da okumaya girer. Ama bunlar en hassas biyometrik veridir (bkz. §5). Uygulama bunları ancak kullanıcı ayrıca izin verirse ve yalnızca cihaz üzerinde işlenecekse almalı.

### Kadraj ve kamera ayarları

- **Mesafe ve lens:** Ana kamerayı 2× yakınlaştırmayla 30–40 cm'den kullanın. Çok yakından geniş açıyla çekmek perspektif bozulması yaratır: avucun ortası büyür, kenarlar küçülür.
- **Netlik ve pozlama:** Avucun ortasına odak ve pozlama kilitlenir. Otomatik makro geçişi kapatılır.
- **Telefonun kendi işlemesi kapatılır.** Güzelleştirme, cilt yumuşatma, agresif gürültü azaltma ve yapay keskinleştirme ince çizgileri siler ya da sahte kenar üretir. Mümkünse RAW alınır: iOS'ta ProRAW/Bayer RAW, Android'de Camera2 RAW (DNG). Değilse en az işlenmiş JPEG/HEIF kullanılır.
- **Flaş kullanılmaz.** Flaş kameranın hemen yanından düz ışık verir ve kırışığın gölgesini yok eder.
- **Renk referansı:** Beyaz dengesi kilitlenir. Avuç rengi de okumaya girdiği için, elin arkasına konan beyaz bir kâğıt basit ama işe yarar bir referanstır.

### Işık

Kırışık bir oluktur; onu görünür yapan, içine düşen gölgedir. Bu yüzden en iyi ışık yandan gelen yumuşak gün ışığıdır: pencere elin bir yanında olmalı, tam önünde ya da tepede olmamalı. Uygulama kullanıcıya şunu söylemeli: "Pencereye yan dönün, eliniz pencere ile aranızda olmasın." Doğrudan güneş ve tavan lambasının tam altı en kötü durumlardır.

İkinci adım olarak, aynı eli ışığın iki farklı yönden geldiği iki çekimle almak çizgiyi çok daha güvenilir yapar. Bir yönde gölgesi zayıf kalan kırışık, diğer yönde belirgin olur. Bunun pratik yolu kullanıcının pencereye göre 90° dönmesidir. Telefon ile el arasındaki açı değişmez; değişen tek şey ışığın yönüdür.

### Çekim sırasında otomatik kalite kontrolü

Kötü fotoğrafı sonradan düzeltmek mümkün değil. Bu yüzden kontrol çekim anında, cihaz üzerinde yapılmalı. Deklanşör yalnızca bütün koşullar yarım saniye boyunca sağlanınca otomatik çalışır. Kullanıcıya eksik olan tek şey söylenir: "Biraz uzaklaşın", "Parmak uçlarınız görünmüyor" gibi.

| Kontrol | Nasıl ölçülür |
|---|---|
| El kadrajın içinde mi? | MediaPipe Hand Landmarker'ın 21 noktasının hepsi, kenardan en az %5 içeride. Bilek noktasının altında da bilezikler için pay var |
| Avuç kameraya dik mi? | El iskeletinin 3B noktalarından (bilek, işaret kökü, serçe kökü) avuç düzleminin normali hesaplanır. Kamera eksenine açısı 15°'nin altında olmalı |
| Parmaklar düz ve hafif açık mı? | Eklem açıları ve parmak arası açılar |
| El yeterince büyük mü? | El kadraj yüksekliğinin en az %70'ini kaplamalı |
| Net mi? | Avuç bölgesinde Laplace varyansı eşik üstünde. Telefonun jiroskobu sabit |
| Pozlama doğru mu? | Avuç bölgesinde patlamış piksel %1'in altında. Ortalama parlaklık belirli bir aralıkta |
| Işık yönü uygun mu? | Avucun bir yanının diğerinden belirgin biçimde aydınlık olması istenir; tam tepeden gelen düz ışık uyarı verir |
| Hangi el? | MediaPipe'ın sağ/sol etiketi, başparmağın konumu ve kullanıcının seçimi birlikte. Ön kamera görüntüyü aynalar; bu kontrol orada ters çevrilir. Bu oturumda tam bu hatayı yaptık |

---

## 3. Çizgileri daha net görmek

Bunlar etkisi en büyükten başlayarak sıralandı.

### 3.1 Seri çekim ve kare birleştirme

8–15 kare arka arkaya çekilir, el iskeletine ve görüntü içeriğine göre hizalanır ve birleştirilir. Bu, gürültüyü ve sıkıştırma bozulmasını azaltır, çözünürlüğü de bir miktar artırır. Bunu videolarda `palmfuse.py` ile zaten yapıyoruz. Uygulamada doğrudan kameranın seri çekiminden yapılırsa sonuç çok daha iyi olur.

### 3.2 Çok yönlü ışık (fotometrik stereo)

Işığın en az üç farklı yönden geldiği çekimlerden yüzeyin eğimi hesaplanabilir. Bu yöntemde kırışıklar renkten ve ten tonundan bağımsız, doğrudan bir oluk olarak çıkar. Tepelerin dolgunluğu da ölçülebilir hale gelir.

Telefonda bunun en ilginç yolu ön kamerayı ve ekranı kullanmak. Ekran sırayla sol, sağ, üst ve alt yarısını beyaz yakarak ışık kaynağı olur; ön kamera her durumu çeker. Bu yöntem üzerinde güncel akademik çalışmalar var (2024–2025). Ama ekran ışığı zayıf: loş bir oda ve yakın mesafe gerekiyor. Bu yüzden avucun tamamı tek karede değil, birkaç parçada alınır.

Bunu ilk sürüme değil, bir "ayrıntılı tarama" modu olarak sonraki aşamaya koymayı öneririm. Önce bir prototiple, ten tonu ve ışık farkı büyük olan ellerde gerçekten fark yaratıp yaratmadığını ölçmek gerekir.

Daha basit bir ara adım da var: flaşlı ve flaşsız iki kare çekmek. Flaşsız karenin flaşlı kareye oranı, ten renginin etkisini büyük ölçüde siler ve geriye ortam ışığının gölgesini bırakır. Bu, koyu tenlerde kırışığı ayırmaya yardım eder.

### 3.3 Eli standart bir şablona oturtmak

El iskeletinin noktalarıyla her el aynı standart avuç şablonuna eğilip bükülerek (homografi ya da ince levha eğrisi) oturtulur. Bunun iki faydası var:
- **Bölgeler otomatik tanımlanır.** "Orta parmağın altı", "Ay tepesi", "işaret–orta aralığı" gibi bölgeler her elde aynı koordinatta olur. Kalp çizgisinin nerede bittiğini söylemek bir koordinat karşılaştırmasına dönüşür.
- **Çizgileri etiketlemek kolaylaşır.** Şablon üzerinde her ana çizginin olası güzergâhı bilinir. Örneğin kalp çizgisi serçe altındaki kenardan başlar, akıl çizgisi işaret altındaki kenardan. Böylece "hangi kırışık hangi çizgi" kararı tahmine değil, konuma dayanır.

### 3.4 Öğrenen kırışık modeli

Şu anki Sato filtresi her koyu oluğu kırışık sayıyor. Parmak izi sırtları ve tepelerdeki ilmek desenleri yer yer sahte çizgi üretiyor. Bir sonraki adım, kırışığı parmak izi dokusundan ve gölgeden ayırmayı öğrenen bir bölütleme modeli. U-Net türü hafif bir ağ telefonda çalışabilir (Core ML / LiteRT).

Modelin çıktısı yalnızca "kırışık var/yok" olmamalı, sınıflı olmalı: kalp, akıl, hayat, kader, Merkür, diğer ince çizgiler, bilezik. Bağlantılılığı koruyan bir kayıp fonksiyonu (örneğin clDice) çizgilerin yer yer kopmasını azaltır. Sonra bizim yol bulma yöntemimiz Sato haritası yerine bu modelin olasılık haritası üzerinde çalışır.

**Veri en kritik kısım.** Hazır veri setleri ya avuç izi kimlik doğrulaması için toplanmış (çizgi etiketi yok) ya da küçük ve lisansı belirsiz. Bu yüzden kendi veri setimizi kurmalıyız:
- Açık rızayla toplanmış eller.
- `cizgi-izleme` araçlarıyla yarı otomatik etiketleme: araç önerir, insan düzeltir. Bu, elle çizime göre çok hızlı.
- Mümkünse her elin birden fazla ışıkta ve açıda çekimi.
- Farklı yaşlar, ten tonları ve el tipleri.

Birkaç yüz etiketli elle başlayıp binlere çıkmak gerçekçi bir hedef.

### 3.5 Doğruluğu ölçmek

"Çizgiyi doğru bulduk mu?" sorusu ölçülebilir olmalı:
- **Uç noktası hatası (mm):** Çizginin başladığı ve bittiği yerin uzman etiketinden sapması. Hedef 3 mm'nin altı. Bu, "orta parmağın altında mı, işaret–orta arasında mı" ayrımını yapabilecek hassasiyet.
- **Çizgi düzeyinde isabet:** Doğru etiketlenen ana çizgi oranı.
- **Tekrarlanabilirlik:** Aynı el, farklı zamanlarda beş kez çekilir. Okumanın her çekimde aynı çıkması gerekir. Kullanıcının güveni için en önemli test bu: Aynı ele iki kez bakıp farklı yorum veren bir uygulama inandırıcı olmaz.

### 3.6 Emin olunmayan yerde kullanıcıya sormak

Model bir çizgide emin değilse tahmin etmek yerine yeniden çekim ister, ya da kullanıcıya iki seçenek gösterir: "Kalp çizginiz şurada mı bitiyor?" Bu, tamamen otomatik ama yanlış bir sonuçtan daha değerlidir.

---

## 4. Uygulamanın uçtan uca hattı

1. **Çekim (cihazda):** Yönlendirmeli çekim akışı, el iskeleti, kalite kontrolleri, seri çekim.
2. **Ön işleme (cihazda):** Kareleri birleştirme, eli şablona oturtma, ışık farkını düzleme.
3. **Çizgi tespiti (cihazda ya da sunucuda):** Kırışık modeli, ardından yol bulma ve etiketleme.
4. **Ölçüm:** Çizgilerin uzunluğu, başlangıç ve bitiş bölgeleri, eğimleri (parmak kökleri çizgisine göre), çizgiler arası mesafeler, parmak oranları, başparmak açısı ve esnekliği, tepe dolgunluğu. Hepsi tek bir yapılandırılmış özellik dosyasına (JSON) yazılır, her birinin yanında bir güven değeri ile.
5. **Yorum kuralları:** Araştırma belgemizdeki (`01-el-cizgileri-arastirmasi.md`) "şu özellik → şu anlam" eşleşmeleri makine tarafından okunabilir bir kural tablosuna çevrilir.
6. **Metin yazımı:** Bir dil modeli (örneğin Claude), yalnızca özellik dosyasını ve kural çıktısını alıp okumayı doğal Türkçe paragraflar halinde yazar. Modele görüntü verilmez; böylece görmediği bir çizgiyi "görüp" uydurma riski ortadan kalkar. Ölüm, ömür, hastalık ve kesin olay tahmini yasağı bu aşamada sabit bir kural olarak uygulanır.
7. **Sonuç ekranı:** Çizgilerin el fotoğrafı üzerinde gösterildiği harita ve okuma. Kullanıcı bir çizgiye dokununca o çizginin yorumu açılır.

Kamera tarafında ince ayar gerekiyor: RAW, odak ve pozlama kilidi, seri çekim, işleme kapatma. Bu yüzden çekim modülünü yerel kodla yazmak gerekecek (iOS'ta AVFoundation, Android'de Camera2/CameraX). Arayüzün geri kalanı ortak bir çatıda (Flutter, React Native) olabilir. MediaPipe Hand Landmarker iOS ve Android'de doğrudan çalışıyor.

---

## 5. Gizlilik ve yasal konular

Avuç izi ve parmak izi **biyometrik veridir**. KVKK'da özel nitelikli kişisel veri, GDPR'da özel kategori veri sayılır. Bunun pratik sonuçları:
- **Açık ve ayrı bir rıza alınmalı.** Kullanıcıya ne toplandığı, ne için kullanıldığı ve ne kadar saklandığı açıkça söylenmeli.
- **İşleme mümkün olduğunca cihazda yapılmalı.** Sunucuya ham fotoğraf değil, çıkarılmış özellikler gönderilmeli.
- **Ham fotoğraflar okuma bittikten sonra silinmeli** (kullanıcı saklamayı ayrıca seçmedikçe). Saklanan veri şifrelenmeli.
- **Görüntüler kimlik tanıma için kullanılmamalı.** Veri seti için kullanılacaksa ayrı bir rıza alınmalı.
- Yayından önce bir hukukçuyla KVKK/GDPR uyumu kontrol edilmeli.

## 6. Mağaza riski

Apple, App Store yönergelerinde (madde 4.3(b)) fal uygulamalarını doymuş kategori sayıyor. Geliştiricilerin aktardığı ret gerekçelerinde el falı açıkça geçiyor. Haziran 2026 güncellemesiyle bu kural daha da sıkılaştı: Mevcut uygulamalardan "anlamlı biçimde farklı" olmayan fal uygulaması kabul edilmiyor.

Bizim farkımız tam olarak bu sistemde: elin gerçekten ölçülmesi, çizgilerin kullanıcının kendi fotoğrafı üzerinde gösterilmesi, araştırmaya dayalı ve tutarlı yorum. Bu fark ilk ekrandan itibaren görünür olmalı. Uygulama açıklamasında ve içinde "eğlence ve kişisel farkındalık amaçlıdır" notu bulunmalı.

---

## 7. Önerilen sıra

1. **Çekim modülü prototipi:** Yönlendirmeli çekim akışı, el iskeleti ile canlı kalite kontrolü, otomatik deklanşör, seri çekim. En hızlı ve en büyük kazanç burada: iyi fotoğraf, iyi çizgi demek.
2. **Şablon ve ölçüm:** Eli standart şablona oturtma; bölgelerin ve ölçümlerin otomatik hesaplanması; özellik dosyası.
3. **Kural tablosu ve metin yazımı:** Araştırma belgesinden kurallar; dil modeliyle paragraf üretimi; etik kurallar.
4. **Veri toplama ve etiketleme aracı:** Rızalı veri; yarı otomatik etiketleme.
5. **Kırışık modeli:** İlk eğitim; doğruluk ve tekrarlanabilirlik testleri.
6. **Ayrıntılı tarama modu:** Ekran ışığıyla fotometrik stereo prototipi ve gerçek kazancın ölçülmesi.

---

## Kaynaklar

- [Efficient Palm-Line Segmentation with U-Net Context Fusion Module (2021)](https://arxiv.org/pdf/2102.12127). Avuç çizgisi bölütlemesi; kendi el ile etiketlenmiş veri setleri. Veri kıtlığını vurguluyor.
- [Akıllı telefon avuç izi veri seti (MPD), 2020](https://arxiv.org/pdf/2003.13266.pdf). Kimlik doğrulama için; çizgi etiketi yok.
- [Mobil avuç izi veri seti ve ışığa dayanıklı mimari, MDPI 2025](https://www.mdpi.com/2076-3417/15/21/11368)
- [Differentiable Mobile Display Photometric Stereo (2025)](https://arxiv.org/pdf/2502.05055). Telefon ekranı ışık kaynağı, ön kamera ile fotometrik stereo.
- [Differentiable Display Photometric Stereo, CVPR 2024](https://openaccess.thecvf.com/content/CVPR2024/papers/Choi_Differentiable_Display_Photometric_Stereo_CVPR_2024_paper.pdf)
- [High-Res Facial Appearance Capture from Polarized Smartphone Images, CVPR 2023](https://openaccess.thecvf.com/content/CVPR2023/papers/Azinovic_High-Res_Facial_Appearance_Capture_From_Polarized_Smartphone_Images_CVPR_2023_paper.pdf). Telefonla yüksek çözünürlüklü cilt yüzeyi.
- [Telefon kamerası ve flaşıyla fotometrik stereo, CVPR 2012 çalıştayı](https://projet.liris.cnrs.fr/imagine/pub/proceedings/CVPR2012/data/papers/workshops/W11_05.pdf). Ekran ışığının zayıflığına dikkat çekiyor.
- [App Store yönergeleri 4.3(b) ve fal uygulamaları, Apple geliştirici forumu](https://developer.apple.com/forums/thread/855260)
- [Apple'ın düşük kaliteli uygulamalara yönelik sıkılaştırılmış yönergeleri, MacRumors, Haziran 2026](https://macrumors.com/2026/06/09/app-store-guidelines-low-quality-apps/)
- [Astroloji uygulaması reddi örneği, Apple geliştirici forumu](https://developer.apple.com/forums/thread/852875)
