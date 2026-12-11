# SEEDANCE 2.5 TOPLULUK VE FORUM TARAMASI
**Tarih:** 11 Aralık 2026. **Amaç:** `docs/04` rehberini forumlar, kullanıcı yorumları ve uygulayıcı testleriyle doğrulamak ve tamamlamak. Odak: ses referansı, dudak senkronu, Türkçe, aksan, şarkı, düzenleme ve uzatma, filtreler.

Bu belge taramanın raporudur. Bulguların uygulanabilir hâli `docs/04-SEEDANCE-2.5-EKSIKSIZ-REHBER.md` içine **[TOPLULUK]** etiketiyle işlendi.

---

## 1. Kapsam: neler tarandı, neler taranamadı

| Kaynak | Durum | Ne bulundu |
|---|---|---|
| **Hacker News** | Tarandı | Algolia ile 710 Seedance hikâyesi listelendi. Ana Seedance 2.5 başlığı (248 yorum) dahil 11 başlık bütünüyle okundu. Haziran sonrası "seedance" geçen 103 yorum ayrıca tarandı. Bağlantılı test yazıları (Vidney, HumanSignal, videoall, seevido, Atlas, CineD) indirildi. |
| **Uygulayıcı test yazıları (İngilizce)** | Tarandı | Yaklaşık 30 yazı okundu: Tonpit, GenHQ, Wireflow, Zoya Anywhere, MindStudio, WaveSpeed, Seedance.tv, Oakgen, Yovid, Artflo, docs.seedance.tv, seedance2prompts, Creatok, Luma, Picsart, 8frame, OceanToken, AutoHustle, SceneMixer, Together AI ve diğerleri. |
| **GitHub** | Kısmen | `dawndrain/movie-gen` (Higgsfield ile 10 film çeken ekibin oyun kitabı) ham dosyalardan okundu. `Evolink-AI/awesome-seedance-2.5-guides` ses bölümü okundu (Türkçe çevirisi de var). github.com sayfaları ve bir griptape issue'su 403 verdi. |
| **Çince kaynaklar** | Tarandı | XiaoHu.AI'nin Dreamina resmî kullanıcı kılavuzu özeti, 302.AI kıyaslama testi (Zhihu'da da yayımlandı), Xiaoyunque (ByteDance'in kendi ajan uygulaması) incelemesi. Xiaohongshu ve Bilibili'de 2.5'e özel bir "hata deneyimi" paylaşımına arama sonuçlarında rastlanmadı. |
| **Japonca kaynaklar** | Tarandı | Suggesco (15 kliplik Japonca dizi, 4 bozulma tipi), SceneMixer (Flash dudak senkronu), Nikkei xTECH ve diğer arama sonuçları. |
| **Türkçe kaynaklar** | Tarandı | Bağımsız bir Türkçe konuşma testi bulunamadı. Bulunanlar Dreamina'nın Türkçe sayfaları, Morphic Türkçe rehber, dijikocum ve satış sayfaları. "Seedance 2.5 Nasıl Kullanılır? Türkçe Video, Fiyatlar ve Gerçek Testler" adlı bir YouTube videosu var, ama içeriği okunamadı (aşağıda). Önceki Bilhaber testi (`docs/04`, 7.10) hâlâ tek somut Türkçe test. |
| **Şikâyet ve yorum siteleri** | Arama özetleriyle | Trustpilot'ta Dreamina yorumları: kredi kaybı, açıklamasız ret, destek ve iade sorunları. Doğrulanmamış kullanıcı yorumlarıdır. |
| **X (Twitter)** | Yalnız arama özetleri | Doğrudan erişilemedi. Özetlerde uygulanabilir yeni bir kural çıkmadı. |
| **Reddit** | Arşiv üzerinden tarandı | reddit.com doğrudan 403 verdi. Onayınızla Arctic Shift arşivi kullanıldı: 20 Haziran 2026 sonrası r/HiggsfieldAI, r/aivideo, r/SeedanceAI, r/singularity'de "seedance" geçen 220 gönderi ve yaklaşık 200 yorum okundu. r/singularity yorumları ve r/aivideo'nun metin içi araması arşivde zaman aşımına düştü. Bulgular Bölüm 3.9'da. |
| **YouTube yorumları ve transkriptleri** | **Taranamadı** | YouTube sayfası 429 (çok fazla istek) verdi. vidIQ bağlantısında kredi kalmadığı için transkript ve yorum araçları çalışmadı. Hiçbir ücret alınmadı. |

**Güvenilirlik notu:** Uygulayıcı yazılarının çoğu Seedance'i satan ya da barındıran sitelere ait. Bu yüzden şu üç türü ayırdık:
- **Çok kaynaklı:** birbirinden bağımsız iki ya da daha fazla kaynakta aynı çıkan bulgu.
- **Ölçümlü tek kaynak:** tek kaynak ama deneme sayısı, kare sayısı gibi somut veri veriyor.
- **Tek kaynak:** yalnız bir yazarın gözlemi. Rehberde "tek kaynaklı" diye belirtildi.

---

## 2. En önemli 12 bulgu

1. **Ses referansı bir kayıt değil, bir tariftir.** Model sesi dinleyip yeniden üretir. Kelimeler ve zamanlama birebir garanti değildir. *(Çok kaynaklı: Tonpit, Wireflow, GenHQ, WaveSpeed ve resmî rehberin "Audio 1'deki tını" ifadesi.)*
2. **Birebir senkron için siyah video taşıyıcı.** Kaydı siyah ekranlı bir videonun ses izi olarak verip "yalnız ses için, orijinal ses değişmeden" bağlamak senkronu tutturuyor. *(İki bağımsız uygulayıcı: Tonpit 7 denemelik kayıtla, GenHQ kendi iş akışıyla.)*
3. **Sahne konuşmayı belirliyor.** Yakın plan ve az hareketli bir anda ses referansı 3 denemenin 3'ünde neredeyse birebir çıktı. Geniş ve hareketli bir sahnede 3'ünde de yeniden yazıldı. *(Ölçümlü tek kaynak: Wireflow.)*
4. **Ses referansı aksanı sabitlemez.** Model dramatik repliklerde İngiliz aksanına kayıyor. Her çekimde aksan kilidi gerekli. "American English" yerine "American" yazmak bir testte düzeltti. *(Çok kaynaklı: movie-gen ve MindStudio.)*
5. **Seedance'in tipik diyalog hatası eklemedir:** uydurma giriş sözleri, iki kez söylenen cümleler. Whisper ile **iki yönlü** kontrol şart. *(Ölçümlü tek kaynak: movie-gen. Japonca deneyimle uyumlu.)*
6. **Şarkıda tam miks değil, yalnız vokal.** Enstrüman çalarken model ağız uyduruyor. Milisaniye zamanları yazmak işi bozuyor. Klip 2–3 sn'lik çekimlerle kuruluyor. *(Tek kaynak, ayrıntılı: Zoya Anywhere.)*
7. **Japonca dizi deneyimi Türkçeye yol gösteriyor.** 15 klipten 3'ü bozuldu. Dört bozulma tipi var: kısa kelimenin yapışması, nadir kelime, baştaki ünlem ya da nefes, çok kısa replik. Hepsinin basit bir çözümü var. *(Ölçümlü tek kaynak: Suggesco.)*
8. **Yeniden üretim geriler.** Bir hatayı düzeltirken başka bir şeyi bozar. Önce kırpma, dublaj ve eski çekime dönüş denenmeli. *(10 filmlik kayıt: movie-gen.)*
9. **Uzatmada görünüşü yeniden tarif etme.** Kostüm değişikliği gibi okunuyor. Son iki saniyeyi tarif et, bitiş durumunu ve ses kilidini yaz. *(Çok kaynaklı: seedance2prompts, Artflo, Dreamina kılavuzu.)*
10. **Referans videodaki kişi de kopyalanır.** Video referanslarının sesini de kapat, yoksa eski konuşma sızıyor. *(HN'deki trend sitesi ve Wireflow.)*
11. **Filtrede bisect yap.** Referansları tek tek test et, aynı dosyayı tekrar gönderme, ünlüye kaymış yüzü ayırt edici özelliklerle yeniden üret. *(Çok kaynaklı: movie-gen, 8frame, OceanToken.)*
12. **Platform sınırları çok farklı.** Together AI'da 720p tavanı var ve ses kapatılamıyor. Higgsfield'da Eylül'de 1080p tavan ölçülmüştü, Aralık kataloğunda 4K var ve 480p her zaman taslak üretiyor. Dreamina'da Extend düğmesi yalnız 30 sn ve altındaki videolarda çıkıyor. Vidney Flash'ta video ve ses referansı yok. Higgsfield'da sınırsız üretim yalnız web arayüzünde geçerli, MCP kredi harcıyor. *(Platform belgeleri ve uygulayıcı ölçümleri.)*

---

## 3. Konu konu bulgular

### 3.1 Ses referansı ve dudak senkronu
- **Tonpit (13 Eylül 2026, 7 deneme, tek proje):** Bir basçının şarkısı ses referansı olarak 6 kez verildi. Her seferinde melodi ve zamanlama yeniden yazıldı. Sözleri prompt'a yazmak, sesi 10 sn'ye kırpmak ve süreyi 10 sn yapmak işe yaramadı. 7. denemede aynı ses siyah bir videonun içinde verildi ve senkron tuttu. Sonraki bir projede yöntem ilk denemede çalıştı. Kurallar: zaman çizelgesini (duraklamalar dahil) yaz, süreyi tam saniyede eşitle, performansı asla uzatma, ağız ilk kareden görünsün, kurguda orijinali alta koy. Replik başına 5–10 kelime, parça başına tek dil.
- **Wireflow (Ağustos 2026, yaklaşık 1500 kredi):**
  - Ses referansının sadakati **konuma bağlı**, süreye değil. Yakın plan ve az hareketli anda 3/3 neredeyse birebir. Geniş ve aksiyonlu anda 0/3.
  - Hazır ses klonu ve sonradan lip-sync zinciri "dublajlı" gibi duruyor. Profesyonel klon için 30 dakikadan fazla temiz konuşma gerekiyor.
  - Çözüm: sesi önce kaydet, her repliği yakın plan yap, kaosu repliklerin arasına koy. Storyboard'u tek bir görselde 15 panel olarak ver, panellerde yazı olmasın.
  - Video referanslarının sesini kapat (`ffmpeg -an`).
  - Renk düzeltmesini lip-sync'ten önce yap.
- **GenHQ:** Sesi tutarlı tutmanın üç yolu: (1) sesi Seedance'e ürettirip referans yap, (2) gerçek ses için siyah video ve 6 yerine yaklaşık 30 sn materyal, (3) sonradan lip-sync (sync.so). Kayıtta geçmeyen kelime genel aksanla okunuyor. Bu yüzden zor kelimeleri ve bir pangramı kayda ekle. Aksanı her prompt'ta aynı kelimelerle yaz.
- **Zoya Anywhere (şarkı):** Yalnız vokal stem ver (Resolve'da Voice Isolation). Milisaniye zamanları "iki saat" yaratıyor. Dört panelli karakter sayfası kullan. Ağzın göründüğü çekimler sabit, enerji çekimlerinde ağız görünmesin. Vokali vuruşlardan kesip her çekime ayrı parça ver. Kurguda model sesini kapatıp masterı koy.
- **WaveSpeed:** Tek konuşmacı, repliğe bir saniye fazladan süre (son kelimenin kesilmesi en sık hata), "no subtitles" ve "no music" yaz. Kayıtlı uzun repliği ayrı bir "Seedance 2.5 Talking Avatar" uç noktasıyla yap (portre + ses, 120 sn'ye kadar).
- **Seedance.tv:** Dudak kontrolü (m/b/p kapanışı, f/v), sessiz ve yarım hızda izleme. Belirtiye göre düzeltme listesi. Tek seferde tek değişken.
- **Seedancereview ("47 başarısız deneme"):** "5 kelime kuralı", açık ünlülü kelimeler, kısa klip. **Uyarı:** Aynı yazı resmî listeyle uyuşmayan bir 11 dil listesi veriyor ve "tam kelimeleri söyletemezsin" diyor. Bu ifade 2.5 belgeleriyle çelişiyor. Güvenilirliği düşük.

### 3.2 Aksan, ses seçimi ve çoklu konuşmacı
- **MindStudio (Ağustos 2026, kısa film):** Model sesi referans görselden tahmin ediyor. İstenmeden İngiliz aksanı geldi. "American" yazmak düzeltti, "American English" düzeltmedi.
- **movie-gen:**
  - Ses referansı tınıyı ve kimliği sabitler, aksanı sabitlemez. Dramatik ya da kendinden emin repliklerde İngiliz aksanına kayma eğilimi var. Üç kişilik bir çekimin her yeniden üretiminde farklı bir karakter İngiliz aksanına kaydı. Kilit örneği: `relaxed dry modern AMERICAN accent, never British`.
  - Birden fazla konuşmacıda her birine ayrı ses referansı verip sırayla eşle: "FIRST audio reference", "SECOND audio reference".
  - Duygusal doruk anlarında Seedance'in kendi sesi daha iyi. Ses dönüştürme varsayılan olmamalı.
  - Kör testte Seedance'in ses referansı, seyircinin tanıdığı bir sesi yeterince yakın taşımadı.
- **Yovid:** Her replikte dili ve aksanı yaz, İngilizce için bile. Repliği hedef dilin yazısıyla yaz, çeviriyi paranteze ekleme (model okuyabilir).

### 3.3 Dil deneyimleri (Japonca ve Türkçe)
- **Suggesco (Japonca dizi, 15 klip):** 2.0'da 4 heceli bir replik üç denemede de bozuldu. 2.5'te 15 klipten 3'ü yeniden üretildikten sonra tüm replikler senaryoyla birebir tuttu (Whisper ile doğrulandı). Dört bozulma tipi ve çözümleri `docs/04` Bölüm 7.10'da. Whisper `small` ile `medium` farklı kelime veriyorsa ses bozuk. Sessiz kliplerde Whisper uydurma metin verebiliyor. Tek kelime bozuksa yeniden üretmek yerine Seed Audio ile yeniden söyletip Sync Lipsync 3 ile ağzı düzeltmek çok daha ucuz.
- **movie-gen (Japonca kısa film):** Japonca ilk denemede tuttu. Ses referansları ana dili Japonca olan seslendirmen seslerinden üretilmiş Japonca TTS'ten kesildi. Prompt'a "every word in the Japanese language, never English" kilidi yazıldı. Zor okunan kanjiler kana ile yazıldı.
- **Vidney (Flash):** Japonca replikte ilk kelime değişti ("へい" → "はい").
- **Japonca diğer yazılar:** Telaffuz ve tonlama sorunları ile zor kanjilerde hatalı okuma bildirildi. Doğru tonlamayı ayrı bir ses aracıyla üretip referans veren bir yöntem paylaşıldı.
- **Türkçe:** Yeni bağımsız bir test bulunamadı. Türkçe resmî listede yok. Japonca deneyimleri Türkçeye uyarlanarak `docs/04` Bölüm 7.10'a öneri olarak eklendi. Bu öneriler Türkçede test edilmedi.

### 3.4 Düzenleme ve uzatma
- **Artflo:** "Referans video" ile "kaynak video" farkı. Kıyafet değişikliği isteyip yeni karakter ve oda gelirse görev yanlışlıkla referans olarak kurulmuştur.
- **docs.seedance.tv:** Birden fazla video varsa "Edit Video 1" ya da "Extend Video 2" diye başla. Kaynak Seedance 2.5 çıktısıysa ve girdi ile çıktı MOV ise uzatma birleşimi daha düzgün.
- **Arama özeti (birden fazla rehber):** Görev tipini Auto'da bırakma. Uzatma fiili ile düzenleme fiili aynı prompt'taysa uzatma kazanıyor, işleri ayır.
- **seedance2prompts:** Önceki klibin son iki saniyesini tarif et (poz, el, ışık, kamera, hız). Görünüşü yeniden yazma. Bitiş durumu cümlesi yaz. Ses kilidi koy. Yalnız kullanılabilir bir sondan uzat. Aksiyon uzatmayı sever, duygusal yakın plan yeniden üretimi.
- **movie-gen:** 2.5 düzenleme çıktısı sabit gecikme yerine kayabiliyor (328 kare yerine 321, 7 kareye kadar önde). Beğenilen çekime yeni vuruş eklemek için uzatma, tek şeyi değiştirmek için düzenleme.
- **Dreamina kılavuzu (XiaoHu.AI özeti):** Tek seferde 4–30 sn uzatma. Extend düğmesi yalnız 30 sn ve altındaki videolarda, iç içe uzatma ile en fazla 60 sn. "Long Video" modu 30–180 sn. 12 geçiş türü listesi. Kaba beyaz model şu an ince modelden daha iyi. Maya ve Blender eklentisi var. Düzenleme formülü: nesne + değişim + zaman.

### 3.5 Referans ve tutarlılık
- **HumanSignal:** Karakter sayfası ve mekânın 3/4 ile karşıdan görünüşü verilince karakter tutarlılığı "en kolay kısım" oldu. Asıl zorluk kasıtlı başarısızlık (su saksıyı ıskalasın) ve kamera dönüşü. Çözüm: 3D kil önizleme videosunu yalnız hareket ve kamera referansı olarak vermek. Daha az ayrıntı daha iyi. Fizik testinde (su aktarma) Seedance, Veo ve Kling'in üçü de hacmi doğru taşıyamadı.
- **MindStudio:** İki portre ve bir mekân görseli iki dakikalık bir filmi taşıdı. Bir gardırop referans setiyle karakter kıyafet değiştirirken tanınır kaldı. İlk kare seti omni referansla birlikte verilince çekimler yanlış sırada geldi. 2.0 prompt'ları 2.5'te bozuk sonuç verdi. 2.5 hızlı kesmelere direniyor. 30 sn'lik kusurlu çekimden de kullanılabilir parçalar çıkıyor.
- **HN (trend sitesi):** Referans moddaki klipteki kişi yeni videoya taşınıyor. Evcil hayvan için ayrı prompt gerekiyor (kediye insan eli ekleniyordu).
- **Luma:** 15 sn'ye 3–4 anlamlı vuruş. Arayüzde zaten seçilen ayarları prompt'ta tekrarlama. Dev negatif listeler yerine her kısıtı belirli bir hataya bağla.
- **Picsart:** 50 referans bir hedef değil. 5 güçlü ve net etiketli referans, 40 çelişkili referanstan iyi. Önemli rengi hem özne satırında hem süreklilik satırında tekrarla.

### 3.6 Filtreler ve gerçek yüz
- Resmî kural değişmedi: gerçek insan yüzü içeren referans kabul edilmiyor. Filtre ByteDance'in çıkarım katmanında çalışıyor, bütün platformlarda geçerli. Yayımlanan bypass yöntemleri birkaç haftada kapatılmış. *(AutoHustle, OceanToken, 8frame)*
- **8frame (Ağustos 2026):** `E005` tetikleyicisi referanstaki yakın plan yüz. Stilize 3D yakın plan da reddedildi. Belden yukarı ve tam boy geçti. Referanslı işler referanssız işlerden iki kat fazla başarısız oldu. "Copyright restrictions" hatası ayrı bir kontrol. Bu bulgu rehberde yalnız uydurma karakterlerin yanlışlıkla reddedilmesi için kullanıldı. Gerçek kişiler için tek yol resmî yollardır.
- **movie-gen:** Aynı dosya defalarca gönderilince otomatik reddedilmeye başladı. Ünlüye benzeyen bir karakter yüzü, onu taşıyan bütün işleri düşürdü. Siyah zeminde tek figür ünlü sanıldı (`ip_detected`). Önce referanssız dene, sonra referansları tek tek test et. Ucuz test: taslak, sessiz, 5 sn.
- **OceanToken:** Ret bazen ses izinden gelebiliyor. Bir kez ses kapalı denemeyi öneriyor. Tek kaynak.
- **302.AI:** Uydurma bir AI yüzü bile bazen reddedildi.
- **Trustpilot (Dreamina):** Reddedilen üretimlerde kredi kaybı, açıklamasız hesap kısıtlaması, ödeme sonrası gelmeyen kredi, yanıtsız destek şikâyetleri. Doğrulanmamış kullanıcı yorumlarıdır.

### 3.7 Kalite ve zayıf yönler
- **302.AI kıyaslaması (MiniMax H3'e karşı):**
  - Güçlü yönler: ses-görüntü uyumu, gerçekçilik, müzik.
  - Zayıf yönler: küçük yazı (arayüz, harita) bozuk; duygu talimatı bazen ters okunuyor ("soğuk bakış" → gülümseme); havada süzülen kişiler donuk; referans videonun kamerasından yalnız belirgin dönüş alınıyor.
- **MindStudio:** Hızlı aksiyonda yüz ve vücut erimesi ("morphing") sürüyor, upscale düzeltmiyor.
- **HN:** Sahte görünüm, "YouTuber yüzü" oyunculuğu, hızlı kesme salatası eleştirileri. Çinli izleyici ve aksiyon odaklı demo seçimi tartışması. Dreamina'da 30 sn ≈ 1440 kredi, BytePlus'ta 2.0'ın yaklaşık 1,5 katı fiyat.
- **ByteDance'in kendi duyurusu (Suggesco'nun aktarımı):** 2.5'in gelişmeye açık yönleri karmaşık hareketin fiziksel inandırıcılığı ve çok özneli sahnelerin kararlılığı. Bu yüzden aksiyonu ve kalabalığı 30 sn'ye tek seferde doldurmak risklidir.

### 3.8 İş akışı yasaları (movie-gen, Higgsfield ve Claude Code ile 10 film)
Bu depodaki yapım hattına (`docs/00`) en yakın kaynak budur: Higgsfield CLI, Claude Code ve ElevenLabs.
- Önce karakter görselleri, sonra başlangıç kareleri, sesler ve TTS, sonra **animatik** (sabit kare + TTS, neredeyse ücretsiz), en son Seedance klipleri.
- Sesleri çekimden önce seç. ElevenLabs'te tasarlanan sesler yaklaşık altı prototip sese benziyor. Kütüphanedeki gerçek seslendirmenleri kullan. Kütüphane seslerinin yaklaşık %40'ında oda gürültüsü var, klon bunu her replikte taşıyor.
- Yeniden üretim geriler. İyileştirmelerin yaklaşık %80'i eski çekime dönmek ya da silmekti. En ucuz çözümü seç. İki başarısız yeniden yazımdan sonra olayı değiştir. Kare prompt'u yener.
- Dinleyene tepki ver. Yüzler 4 sn içinde nötre döner. Kişi çağıran kelimelere dikkat et. "Painting", "torch" gibi kelimeler nesneye dönüşüyor.
- Ses: LUFS ile seviye; müzik konuşmanın yaklaşık 15 dB altında; sidechain kısma; birleştirmeden önce örnekleme hızı ve kanal sayısını eşitle (mono/stereo karışıklığı yarım hız hatası yapıyor).
- Ses kontrolü: iki yönlü Whisper, −45 dBFS altını at, isimleri fonetik yaz, rakamları yazıyla yaz.

### 3.9 Reddit (r/HiggsfieldAI, r/aivideo, r/SeedanceAI, r/singularity)
Bu depodaki iş akışı Higgsfield ve Claude MCP üzerine kurulu olduğu için r/HiggsfieldAI bulguları doğrudan işe yarıyor.
- **Higgsfield Sınırsız ve MCP (çok kaynaklı, Kasım–Aralık 2026):**
  - Sınırsız işler normal kuyrukta çalışıyor. Çok sayıda kullanıcı iş başına 3 saat ve üzeri bekleme yazdı. Biri ilk ~100 görselden sonra her işin tam 3 saat sonra başladığını, günde 3–5 klip alabildiğini ölçtü.
  - Aynı anda yalnız 1 iş çalışıyor. MCP denemesinde takılan video işi için iptal aracı olmadığı, işin web sitesinde de görünmediği bildirildi.
  - Bir MCP deneme kullanıcısı 35 planlı çekimden bir buçuk günde 19 kullanılabilir klip aldı.
  - Kampanya koşulları sık değişiyor. Aralık cashback kredileri Draft, Flash, Edit, Extend, 4K ve sınırsız videolarda harcanamıyor.
- **Ses referansı ret tetikledi:** Kendi şarkısıyla yapılan bir bar sahnesi tekrar tekrar "NSFW" reddi aldı, sessiz hâli geçti. Şarkı yalnız lip-sync referansı olarak verilip ses üretimi kapatılınca geçti. OceanToken'ın "ret ses izinden gelebilir" notunu destekliyor. Aynı kullanıcıda Seedance bazı kliplerde şarkıyı yok sayıp kendi sesini üretti. Bu da "ses referansı bir tariftir" bulgusunu destekliyor.
- **Seedance 2.5 ile elle kurulmuş çizgi film reklam (42 sn, 4 klip):** Başlangıç karesi yok, yalnız 3 karakter sayfası, 3 mekân plakası ve 1 nesne sayfası. Sayfalar önce, plakalar sonra. Prompt sırası sabit: stil cümlesi, karakter başına bir cümle, nesneler, mekân (hangi plaka hangi yön, kim nerede), sahnenin bütün kliplerinde aynı ışık cümlesi, zamanlı çekimler, karakter başına bir ses tarifi, ses listesi. Her replik eylemiyle birlikte saniyeli bir pencerede yazıldı ve kelimesi kelimesine söylendi. Marka adı ancak her prompt'a `Paidly is pronounced PAYD-lee` eklenince doğru çıktı. Sorunlar: telefon ekranı bembeyaz çıktı, yakın planlarda arka plan kayboldu.
- **"Yalnız izinli sesler" listesi:** Her sesi adıyla say, `No other sounds occur: no music, no soundtrack. Audio plays at normal real-time speed.` ile kapat. Müzik yalnız kurguda.
- **Bir ayın dersleri (günlük kullanıcı):** 15 sn taslak 480p 45 kredi, 1080p son hâli 240. Upscale 32–38 kredi. 480p klip son kurguda fark ediliyor. `static camera` neredeyse donuk kare veriyor, hedefi olan yavaş hareket yazılmalı.
- **Tutarlılık:** Çok görünümlü sayfalar kolaj ve çift yüz üretti, "bir kişi, bir açı" çözdü. Kilitli metin tarifi her prompt'a aynen yapıştırıldı. Kare zinciri 20–30 çekimde kaymayı biriktiriyor, her üretimi 2–3 ana referansa bağla. 3 kişilik sahnede 2 konuşmacılı ses çalıştı (tek kullanıcı). Bir kullanıcı ailesi için GPT Image ile tek karakter sayfası üretip her kareye ekledi ve kareleri animasyondan önce denetledi.
- **Müzik klibi:** Kare hızı uyuşmazlığı (24/30) sonlara doğru senkronu bozuyor. Dudak çekimleri 3–5 sn, araya dudak görünmeyen çekimler.
- **Zayıf yönler:** Yoğun ve bağımsız hareketli kalabalık 2.5'te donuyor (Cokau ikilisi). Yeni bir kullanıcı sahte yağmur, yansıma karışıklığı, tek planın ikiye bölünmesi ve eriyen binalar bildirdi. Bir kullanıcıya göre referans görselle belirli bir çizim stili tutmadı, metinden üretimde tuttu.
- **Alternatifler ve fiyat:** Birçok kullanıcı taslakları daha ucuz modellerle (MAGI-2, Happy Wan, Kling) yapıp kesinleşen çekimi Seedance 2.5'e bırakıyor. İki kullanıcı ByteDance API'sine doğrudan bağlanınca 30 sn 1080p'nin ~17 $, Higgsfield'da ~30–32 $ olduğunu yazdı. Fiyatlar haftalık değişiyor.
- **Doğrulanmamış iddia:** Bazı kullanıcılar sınırsız modda kalitenin düştüğünü öne sürdü. Kanıt yok, karşılaştırmalı test yapılmadı.

---

## 4. Çelişkiler ve nasıl çözüldü

| Konu | Kaynak A | Kaynak B | Rehberdeki karar |
|---|---|---|---|
| Ses referansı zamanlamayı korur mu? | Zoya: vokal stem `@Audio1` ile ağız sese oturdu | Tonpit: ses yuvası 6/6 yeniden yazdı | Önce yakın plan ve vokal ile `@Audio1` dene, değişirse siyah video taşıyıcı. Wireflow'un "konum" bulgusu iki sonucu açıklıyor. |
| Önceki rehberdeki "siyah video genelde gerekmez" notu | `docs/04`'ün ilk sürümü | Tonpit ve GenHQ | Not kaldırıldı. Siyah video birebir senkron için önerilen yol oldu. |
| Replik uzunluğu | "5 kelimeyi geçme" | "Saniyede 2–3 kelime" | Kendi dilinle 5–8 sn'lik testte belirle. Türkçede alt sınıra yakın kal. |
| Kaç dil? | Resmî: 11 | Bazı siteler: 15, 20 ya da farklı bir 11 liste | Resmî liste esas. |
| Karakter sayfası tek görselde mi? | Resmî: açıları ayrı görsellere böl | Topluluk: 4 panelli tek sayfa iyi çalıştı | Resmî yol varsayılan. Tek sayfa bir seçenek, ikiz çıkarsa ayrı görsellere dön. |
| 2.5 çözünürlük tavanı | Resmî API: 4K'ya kadar | Together: 720p; Higgsfield: Eylül'de 1080p ölçüldü, 11 Aralık kataloğunda 4K var; Dreamina çıkışta 720p | Platforma göre değişir, başlamadan kontrol et. |
| Taslak kimliği süresi | BytePlus ve fal: 14 gün | Higgsfield: 7 gün | Platformun süresi geçerli. |
| 480p klip son kurguda kullanılır mı? | Bir kullanıcı: 1080p çekimlerin yanında hemen fark ediliyor | Başkaları: 480p üretip iyi çekimleri upscale ediyor | Kendi kurgunda bir kez karşılaştır. Upscale ayrıca kredi ya da yerel donanım ister. |
| Tek seferde 30 sn mi, bölmek mi? | Diyaloglu sahnelerde 30 sn yeniden üretimi azalttı (MindStudio) | Aksiyon ve kalabalıkta risk yüksek (ByteDance'in kendi notu) | Sakin ve diyaloglu sahnede 30 sn, aksiyonda böl. |

---

## 5. `docs/04` rehberinde yapılan değişiklikler

- **Bölüm 1.2:** Birebir ses gerektiğinde siyah video yöntemini önerme ve diyaloglu paketlere iki yönlü kontrol ekleme kuralları (madde 9–10).
- **Bölüm 2.6:** Çelişen dil listeleri uyarısı.
- **Bölüm 2.7:** Ret sonrası adımlar: hata türü, bisect, aynı dosyayı tekrar gönderme, ünlüye kayan yüz, ucuz sınır testi, kredi iadesi.
- **Bölüm 2.9:** Higgsfield kredi ölçümleri (MCP kredi harcar), Dreamina 30 sn maliyeti, bekleme süreleri, replik bozulma payı.
- **Bölüm 3:** Platform sınırları listesi (Together, Higgsfield, Dreamina, Vidney, WaveSpeed Talking Avatar, Xiaoyunque).
- **Bölüm 5.5 ve 5.7:** Karakter sayfası, az referans, referans videodaki kişinin kopyalanması, video referansının sesini kapatma, evcil hayvan, kasıtlı başarısızlık için kil önizleme, Dreamina'nın Maya ve Blender eklentisi.
- **Bölüm 6.6:** Baştan yazıldı. Ses referansının bir tarif olduğu, siyah video taşıyıcı yöntemi (ffmpeg komutuyla), sahneleme kuralı ve ses tutarlılığının üç yolu.
- **Bölüm 6.7:** 9 yeni madde (12–20): aksan kilidi, sesin görselden tahmini, çoklu konuşmacı eşlemesi, dinleyen tepkisi, ifade süresi, durumla oyunculuk talimatı, ekleme hatası, fonetik isimler, replik uzunluğu.
- **Bölüm 6.10:** Tek kelime bozulduğunda ucuz düzeltme, iyi sesi koruma.
- **Yeni 6.11:** Şarkı söyletme.
- **Yeni 6.12:** Diyalog kalite kontrolü.
- **Yeni 6.13:** Kurguda ses.
- **Bölüm 7.10:** Plan A siyah video taşıyıcıyla güncellendi. Plan E (konuşan avatar) eklendi. Dil kilidi ile Türkçe için dört bozulma tipi tablosu eklendi.
- **Bölüm 8.1 ve 8.2:** Düzenleme ve uzatma ekleri (kare kayması, fiil çakışması, uzatma prompt sırası, ses kilidi, Dreamina sınırları).
- **Bölüm 9:** Animatik, revizyon yasaları, 2.0'dan 2.5'e geçiş, toplu izlemede dizi hissini bozan dört tip, kelime tuzakları.
- **Bölüm 10:** T2'ye B planı notu, T4'e yönlendirme. Yeni **T15** (siyah video taşıyıcı ile birebir replik) ve **T16** (şarkı söyleyen karakter).
- **Bölüm 11:** Kontrol listelerine 6 yeni madde.
- **Bölüm 12:** 23 yeni hata satırı.
- **Bölüm 14:** 25 kural 35 oldu. Kural 20 ve 21 güncellendi.
- **Bölüm 15:** Topluluk kaynakları eklendi.
- **Reddit turu:** 2.7'ye ses referansının ret tetiklemesi ve filtre değişkenliği; 2.9'a Higgsfield kredi ölçümleri; Bölüm 3'e Higgsfield Sınırsız ve MCP gerçekleri; 5.5'e paket düzeni; 6.8'e "yalnız izinli sesler" kalıbı; 6.11'e kare hızı ve kısa dudak çekimleri; 7.7'ye yakın planda arka plan, ekranlar, `static camera`, kare zinciri, zamanlı replik penceresi ve deneme defteri; 7.10'a telaffuz cümlesi; Bölüm 12'ye 6 satır.

---

## 6. Açık kalanlar

- **Türkçe:** Bağımsız bir Türkçe konuşma testi hâlâ yok. En değerli sonraki adım: `docs/04` T15 ile 480p, 8 sn'lik bir Türkçe deneme ve iki yönlü Whisper kontrolü.
- **YouTube yorumları ve transkriptleri** okunamadı. vidIQ kredisi yenilenirse tamamlanabilir. Reddit'te r/singularity yorumları arşivde zaman aşımına düştü.
- **Resmî `sd25-pe` prompt optimizasyon skill'i** hâlâ incelenmedi.
- "Seedance 2.5 Talking Avatar" adı yalnız WaveSpeed'de görüldü. ByteDance'in resmî bir ürünü olup olmadığı doğrulanamadı.

---

## 7. Kaynaklar

**Hacker News**
- [Seedance 2.5 ana tartışma (248 yorum)](https://news.ycombinator.com/item?id=49138302)
- [Tell HN: Seedance 2.5 API fiyatı](https://news.ycombinator.com/item?id=49170050)
- [Show HN: Claude Code ve Seedance ile 10 dakikalık film hattı](https://news.ycombinator.com/item?id=48978961)
- [Ask HN: Yapay zekâ seslendirmede en iyisi ne?](https://news.ycombinator.com/item?id=48726190)
- [Show HN: Her TikTok trendine bir site (Seedance 2.5 referans modu notları)](https://news.ycombinator.com/item?id=50316007)
- [Show HN: Local Bakery, yerel ve bulut video üretici](https://news.ycombinator.com/item?id=50701055)

**Ses, dudak senkronu ve aksan**
- [Tonpit: Ses referansı bir iz değildir](https://www.tonpit.com/blog/seedance-2-5-lip-sync-real-recording)
- [GenHQ: Karakter sesini tutarlı tutmak](https://join.genhq.io/post/consistent-ai-voices-seedance-25)
- [Wireflow: Gerçek sesi videoya koymak](https://www.wireflow.ai/blog/real-voice-seedance-2-5)
- [Zoya Anywhere: Karaktere şarkı söyletmek](https://zoyanywhere.com/guides/lip-sync-music-video-seedance.html)
- [WaveSpeed: Diyalog sahneleri ve Talking Avatar](https://wavespeed.ai/blog/ai-guides/ai-lip-sync-dialogue-scenes-with-seedance-2-5/)
- [WaveSpeed: Seedance 2.5 Talking Avatar model sayfası](https://wavespeed.ai/models/bytedance/seedance-2.5/talking-avatar)
- [Seedance.tv: Dudak senkronu sorunları](https://www.seedance.tv/blog/seedance-2-5-lip-sync-issues)
- [Oakgen: Ses ve dudak senkronu rehberi](https://oakgen.ai/blog/seedance-2-5-audio-lip-sync-scene-editing)
- [Yovid: Her dilde diyalog prompt'ları](https://yovid.ai/blog/seedance-2-5-dialogue-prompts)
- [SceneMixer: Flash dudak senkronu (Japonca)](https://scenemixer.com/guides/seedance-2-5-flash-lip-sync/)
- [Seedance Review: 47 başarısız denemeden sonra (güvenilirliği düşük)](https://seedancereview.com/blog/seedance-audio-sync-guide/)

**Testler ve incelemeler**
- [MindStudio: 30 sn'lik çekimler, ses seçimi, morphing](https://www.mindstudio.ai/blog/seedance-2-5-review-guide)
- [Vidney: Flash ile 7 ilk deneme](https://vidney.ai/blog/seedance-2-5-flash-review)
- [HumanSignal: Su dökme testi ve kil önizleme](https://humansignal.com/blog/how-to-teach-a-robot-to-water-the-table/)
- [Suggesco: Japonca repliğin bozulduğu 4 tip (Japonca)](https://suggesco.com/seedance-2-5/)
- [302.AI: Kıyaslama testi (Çince)](https://302.ai/blog/302-ai-benchmark-lab-review-on-seedance-2-5/)
- [Xiaoyunque: 3D yönetmen masası ve bölüm yeniden çekim (Çince)](https://www.xiaoyunque.com/articles/seedance-2-5-review)
- [XiaoHu.AI: Dreamina Seedance 2.5 resmî kullanıcı kılavuzu özeti (Çince)](https://xiaohu.ai/article/dreamina-seedance-25-guide/)

**Düzenleme, uzatma ve prompt**
- [Artflo: Her düzenlemede video neden tuhaflaşıyor?](https://artflo.ai/blog/seedance-2-5-video-editing-extension-prompts)
- [docs.seedance.tv: Düzenleme, uzatma ve montaj](https://docs.seedance.tv/en/seedance-2-5-video-editing-guide)
- [seedance2prompts: Uzatmada süreklilik](https://seedance2prompts.com/blog/extend-continuity)
- [Luma: Seedance 2.5 eksiksiz rehber](https://lumalabs.ai/learning-center/articles/seedance-2-5-complete-guide)
- [Picsart: 30 sn'lik çekimler için prompt rehberi](https://picsart.com/blog/seedance-2-5-prompting-guide/)
- [Creatok: Pratik ipuçları](https://www.creatok.ai/blog/master-seedance2-5-practical-tips)

**Filtreler ve platformlar**
- [8frame: E005 hatası](https://www.8frame.co/blog/seedance-flagged-as-sensitive-e005)
- [OceanToken: Yüz reddi](https://oceantoken.ai/blog/fixes/seedance-content-filters-real-faces)
- [AutoHustle: fal'da Seedance 2.5 ve yüz kuralı](https://autohustle.me/blog/seedance-2-5-guide)
- [Together AI: Seedance 2.5 hızlı başlangıç](https://docs.together.ai/docs/seedance2.5-quickstart)
- [Trustpilot: Dreamina yorumları](https://uk.trustpilot.com/review/dreamina.com)

**Reddit (Arctic Shift arşivi üzerinden)**
- [Higgsfield MCP denemesi: tek iş, 3 saatlik kuyruk, ses referansıyla ret](https://www.reddit.com/r/HiggsfieldAI/comments/1ybvvjn/)
- [Seedance 2.5 ile elle kurulmuş çizgi film reklam](https://www.reddit.com/r/HiggsfieldAI/comments/1yd0uom/)
- [Higgsfield'da bir ayın dersleri](https://www.reddit.com/r/HiggsfieldAI/comments/1ydwsy7/)
- [Sınırsız modda her iş 3 saat](https://www.reddit.com/r/HiggsfieldAI/comments/1yglzi3/)
- [Higgsfield MCP + Claude ile aile tutarlılığı](https://www.reddit.com/r/HiggsfieldAI/comments/1yc7t2h/)
- [Sınırsız plan şikâyetleri](https://www.reddit.com/r/HiggsfieldAI/comments/1xwq1rz/)

**Açık oyun kitapları (GitHub)**
- [dawndrain/movie-gen](https://github.com/dawndrain/movie-gen): MOVIE_LESSONS.md, playbook_detail/voices.md, filters.md, sound.md
- [Evolink-AI/awesome-seedance-2.5-guides](https://github.com/Evolink-AI/awesome-seedance-2.5-guides) (Türkçe çevirisi de var)
