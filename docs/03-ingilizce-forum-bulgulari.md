# İngilizce Forum ve Topluluk Bulguları (2. tur)

*Tarama tarihi: 29 Kasım 2026. Bu dosya `02-forum-yorum-bulgulari.md`'nin devamıdır. Bu turda İngilizce topluluklar daha derin tarandı:*
- *OpenAI Developer Community: 11 başlık, yaklaşık 120 mesaj*
- *Hacker News: 4 başlık, Seedance 2.5 başlığındaki 248 yorumun tamamı dahil*
- *Bir üretim ekibinin 10 bölümlük AI dizi raporu*
- *Uygulayıcı rehberleri*

*Reddit, Anthropic'in araçlarını engellediği için bu turda da okunamadı.*

---

## 1. En somut veri: 10 bölümlük AI dizisinin hata kaydı
Kaynak: Seedance Review, "The Last Checkout". 10 bölümlük bir gerilim dizisi, tek mekânda geçiyor (gece vardiyasındaki bir market).

**Toplam 158 üretimin 41'i kullanılamadı, yani yaklaşık %26.** Hataların nedenleri:

| Hata | Adet | Çözüm |
|---|---|---|
| **Hızlı hareket** (koşma, kapı çarpma) | 14 | Hareketi göstermek yerine kamera hareketi ve kesmeyle **ima et**. Seedance yavaş ve kasıtlı hareketi çok daha iyi yapıyor. |
| **El ve nesne etkileşimi** (bir şey alma) | 11 | Uzanmayı üret, kes, ardından nesneyi **zaten elinde tutarken** göster. 6 tanesi yerel düzenlemeyle kurtarıldı. |
| **Uç açılarda karakter kayması** (alttan ya da tepeden çekim) | 9 | Kamerayı **göz hizasına yakın** tut. Referansların hepsi göz hizasındaydı, model bunun dışındaki açıları kötü tahmin ediyor. |
| **Rastgele artefakt** | 7 | Belirli bir kalıbı yok, yeniden üretilir. Bütçenin **%5–10'unu** buna ayır. |

**Ekibin uyguladığı kurallar:**
- **Her karakter için 12–15 kilitli referans görsel kullanıldı:** ön, yan ve arka portre, 3 ifade, 2 tam boy poz ve 1 detay yakın planı (yara, gözlük, takı).
  - Ayrıca bir kez üretilip hep tekrar kullanılan **5 saniyelik bir yürüme ve konuşma videosu** hareket referansı olarak verildi.
- **Referans seti 1. bölümden sonra kilitlendi.** Dizinin ortasında yeni referans eklemek karakteri **fark edilmeden kaydırıyor.**
- **Her prompt'a kelimesi kelimesine aynı kısıtlama kartı yapıştırıldı.** Örnek: *"Mara, 28, koyu küt saç, hep omuz üstünde, 1–5. bölümlerde yeşil bomber ceket."* İstisna yapılmadı.
- **Bir sahnede tek eylem ve en fazla iki karakter vardı.** Üç kişilik sahneler çekim-karşı çekime bölündü.
- **Her bölüm statik bir kareyle bitti:** yavaş bir yaklaşma ya da donmuş bir an. Bu hem ucuz hem dramatik, hem de klip sonundaki bozulmayı gizliyor.
- **Kamera dili önceden şablonlandı.** 2. bölümde doğaçlama kamera prompt'ları iki tam yeniden üretim turuna mal oldu, 5–10. bölümlerde şablon kullanıldığı için hiç olmadı.
- **Süreklilik kaydı tutuldu:** her bölümde kimin ne giydiği, elinde ne taşıdığı ve propların nerede durduğu basit bir tabloya yazıldı.
- **Işık kilidi:** her mekân için tek bir ışık tarifi yazılıp her yere aynen yapıştırıldı. *"Işık farklılığı süreklilik hatası olarak her şeyden daha hızlı fark ediliyor."*
- **Kurguda klipler üretilen sürenin %60–80'ine kırpıldı.** AI kliplerinde kalite ilk 2 ve son 2 saniyede oynuyor.
- **Sesler önce kaydedildi, dudak senkronu bu ses kaydına göre üretildi.** Ekibe göre bu, konuşmayı model ürettikten sonra uydurmaktan daha iyi sonuç verdi. *(Türkçe için doğrudan uygulanabilir.)*
- Ekibin açıklamasına göre sonuç şöyle: **20 kişilik kör testte izleyiciler videoların AI olduğunu fark etmedi.** Toplam maliyet 187 dolar kredi ve 2 kişinin yaklaşık 3 haftalık yarı zamanlı emeği. Bölüm başına bir üretim günü.
- *"AI dizilerinin yorum bölümleri 'yüzü değişti' konusunda acımasız."*

> Not: Bu bir satıcı sitesinin raporu ve "@ref:0.85" gibi ağırlık sözdizimleri Higgsfield'da olmayabilir. Yine de hata dağılımı ve çözümleri diğer kaynaklarla tutarlı.

---

## 2. OpenAI forumu: GPT Image kullanıcılarının deneyimi

### 2a. Kalite düşüşü (140 mesajlık başlık, 29 Ekim 2026'dan beri)
- Birçok kullanıcı karakter sheet'lerinin **görmezden gelindiğini** bildiriyor.
- Bir kullanıcı: *"Karakter sheet'leri ekli olmasına rağmen storyboard'da **her çekime sadece tek karakter koyuyor**, hangi çekimde hangi karakterlerin olduğunu anlamıyor."*
- *"Bana 'bunu değiştirme' diyorum, yine değiştiriyor."* Ayrıca şekil ve boyut rastgele bozuluyor, nesneler yanlış gölgeyle ekleniyor.

**Bir kullanıcının işe yarayan çözümü:** kısa prompt yaz ve modelin yeniden yorumlamasını yasakla.
> *"Image 1 is the original background and must be preserved, including location, clothing, lighting, shadows, and color temperature. Image 2 shows the characters who should appear in that scene. Insert the characters into the original background at the indicated positions. Adapt them to the existing lighting and color temperature of the background. COMBINE, DON'T REINTERPRET! Do not independently rewrite or embellish my instructions."*

> *"Referans görseller görsel gerçekliği belirlemeli. Prompt yalnızca işlemi tanımlamalı."*

Bu yöntem bazı kullanıcılarda işe yaradı, bazılarında yaramadı. Yine de denemeye değer, çünkü 2.6'nın prompt'u araya giren bir dil modeliyle yeniden yazdığı biliniyor.

### 2b. Ardışık düzenlemelerde detay kaybı (API, 2.5 Sunburst)
Bir kullanıcı çantayı, kapıyı ve saati sırayla değiştirdi. Üç düzenlemeden sonra **kişinin yüzü ve gömleğin çizgileri değişmişti.** Forumun deneyimli bir üyesinin (`_j`) teknik açıklaması:
1. **Doğrudan kopyalama yok.** Model görseli her seferinde **baştan yeniden çiziyor.** Hiçbir piksel programatik olarak korunmuyor.
2. **Girdi görseli küçültülüyor.** Model referansı kendi görme sınırına indiriyor. Büyük çıktı istendiğinde küçültülmüş girdi büyük çıktıya eşleniyor ve bu detay kaybına yol açıyor.
3. **`medium` kalite aslında düşük kalite.** Sıralama low, medium, high, xhigh, max şeklinde. Düzenlemelerde **`xhigh`, girdi görselinden daha fazla bilgi üreten ilk ayar.**
4. Çıktıya görünmez bir filigran ekleniyor. Bu da görsel verisini biraz bozuyor.

**➜ Bizim için kurallar:**
- **Düzenleme zinciri kurma.** Her düzenlemeyi orijinal anchor'dan başlat.
- Düzenlemelerde **`quality: xhigh`** kullan.
- Bir bölgenin **piksel piksel aynı** kalması gerekiyorsa düzenlenmiş kısmı orijinal görselin üzerine **kompozit** et. OpenAI'nin resmî rehberi de bunu öneriyor.
- Boyutlar 16'nın katı olmalı. Girdi ve çıktı oranlarını aynı tut, sürekli boyut dönüşümünden kaçın.

### 2c. Hücresel desen artefaktları
- Kullanıcılar yakınlaştırınca görülen hücre ya da kafes desenleri bildiriyor. Bunlar görselin AI olduğunu ele veriyor. OpenAI ekibinin bu gürültü sorunu üzerinde çalıştığı söyleniyor.
- Başka bir kullanıcı da referanstaki bir desenin (örneğin desenli çorap) **istenmediği hâlde sonraki görsellere sızdığını** yazıyor.

**➜** 2K karelerde %100 yakınlaştırarak kontrol et. Referans kıyafette karmaşık desen kullanma.

### 2d. Moderasyon: romantik ve dram sahneleri için önemli
- Moderasyon **hem girdi hem çıktı üzerinde** çalışıyor ve **deterministik değil.** Aynı prompt bazen geçiyor, bazen reddediliyor.
- Masum bir öpücük sahnesi bile "cinsel içerik" diye reddedilebiliyor. Bir test iki kadın arasındaki öpücüğün reddedildiğini, iki erkek arasındakinin geçtiğini gösterdi.
- Forumun önerileri:
  - *"Sahneyi süsleyen şiirsel ve uzun dil guardrail'leri daha sık tetikliyor."* Bunun yerine **olgusal görsel tanımlar** kullan.
  - Önce temel görseli al, ayrıntıları sonra ekle.
- Ayrıca `gpt-image-1.5` 1 Aralık 2026'da kapanıyor. OpenAI ekibi 2.6 Sunburst ya da Flare'e geçilmesini öneriyor.

**➜** Romantik ya da gerilimli sahnelerde prompt'u kuru ve görsel tut. "Passionate, sensual, intense" gibi kelimeler kullanma. Bir sahne 3 kez reddedilirse anlatımı değiştir: öpücük yerine alınlarını birbirine yaslamaları, ya da kamerayı uzaklaştırmak gibi.

### 2e. Diğer notlar
- 2.6'da `low` ve `medium` kalite, 2.5'e göre **çok daha pahalı** faturalanıyor. Ucuz taslak üretmenin avantajı kalmamış.
- 2.6 GIF: rehber 64 kare diyor ama API'de sınır 16 kare.
- Gelen istekler arasında "kalıcı yüz kimliği profili" ve "kimlik korumayı fotogerçekçilikten ayırma" var. Bu da şu an böyle bir özelliğin olmadığını gösteriyor.

---

## 3. Hacker News yorumları (Seedance 2.5 başlığı, 248 yorum)
- *"Aksiyon affedicidir: çok hareket var, hızlı kesmeler her çekimi kısa tutuyor ve kare kare biriken halüsinasyonlar dikkat çekmiyor. Mekânlar geneldir, izleyici köşedeki büfenin her çekimde olup olmadığını takip etmez."* **Bunun tersi dram için geçerli.** Mini dizide mekân sürekliliği ön planda.
- Gözlenen genel kusurlar:
  - **"flash cut salad"**: uzun tutulması gereken sahnelerde bile istenmeyen hızlı kesmeler
  - **"unprompted YouTube-face acting"**: istenmemiş abartılı YouTuber mimikleri
  - animasyon gibi görünen doğal olmayan hareket
- **Süreklilik hataları:** bir çekimde paketli olan hediye sonraki çekimde açık ve kutuya sığmayacak boyutta. Arka planda yanlış yönde giden trafik. Konser salonunun ilk saniyelerde boş, sonra dolu olması.
- *"Gözler tam doğru değil, yüzler tuhaf hareket ediyor, hâlâ tekinsiz vadi (uncanny valley) hissi var."*
- Bir yorumcu storyboard'lar için 50 binden fazla görsele ve yaklaşık 1 saatlik videoya 10 bin dolardan fazla inference harcadığını yazıyor. *"Hafta sonu kod yazmak kadar ölçeklenmiyor."*
- Fiyat: API'de 30 saniyelik 720p video yaklaşık 7,5 dolar ("Tell HN" başlığı).

**Kusurlara karşı prompt'a eklenecekler:**
- `Single continuous take inside each shot, no extra cuts.` Bu, fazladan kesmelerin önüne geçer.
- `Natural, understated acting, no exaggerated expressions.` Bu, abartılı mimikleri azaltır.
- Prop'un durumunu her çekimde açıkça yaz: `the gift box stays closed and wrapped`.

---

## 4. Okuyucu ve izleyici tepkileri (HN, AI çizgi roman başlıkları)
- Bir AI çizgi roman yapımcısı 24 sayfa ve 4 ana karakterle çalışıyor. Karakterlerin, yan karakterlerin ve propların (ejderha, denizaltı vb.) tutarlılığını **"Herkül'ün işi gibi bir mücadele"** olarak tanımlıyor. Çözümü: **test aşamasını iş akışına baştan dahil etmek.**
- **The Lydian Stone** adlı AI çizgi romanının yapımcısının süreci şöyle: perdeler → sahneler → sayfalar → paneller. Her panel için ayrıntılı görsel tarif yazıyor (kamera açısı, duruş, ışık, mekân), çok sayıda varyasyon üretip **elle seçiyor.** *"İşin büyük kısmı anlatı tasarımı. AI bir eskiz asistanı."*
- İzleyici yorumları:
  - *"Sarıya boyanmış AI çizimleri sevmeyi zorlaştırıyor."* Bu, GPT Image'in bilinen **sıcak ve sarı renk kayması**.
  - **➜** Prompt'a nötr bir renk düzenlemesi yaz ("neutral white balance, no warm yellow cast") ve kurguda renk düzeltmesi yap.
  - *"Yaratıcı içerik baştan AI üretimi diye etiketlenmeli."* YouTube'un AI içerik etiketini (altered/synthetic content) işaretlemek de bu yüzden önemli.

---

## 5. Uygulayıcı rehberlerinden ortak dersler
- *"Bütçeyi en hızlı yakmanın yolu, hikâye netleşmeden video üretmek."* Prompt'ları yeniden üretmeden önce bir dil modeliyle düzelt. Bu kuruşlara mal olur, kötü bir video ise gerçek krediye.
- *"Kusurlu görüntü ve güçlü ses, bunun tersinden daha profesyonel görünür."* Ses tasarımına bütçe ve zaman ayır.
- Az diyalog önerisi pratik bir öneri, üslup tercihi değil. Dudak senkronu karmaşıklık ve maliyet ekliyor. **Hikâyeyi mümkün olduğunca görsellerle anlat.**
- Strong ve weak örneği:
  - Zayıf: *"Karanlık bir odada endişeli görünen bir adam."*
  - Güçlü: *"Gri kazaklı bir adam mutfak masasında oturuyor. Tek bir tavan ampulü yüzünü yukarıdan aydınlatıyor. Elleri kahve kupasını sıkıyor. Gergin atmosfer."*
  - Güçlü olanda **"endişeli" kelimesi hiç geçmiyor.** Duyguyu detaylar taşıyor.
- **Bölgesel düzenleme** en büyük kredi tasarrufu. Tüm klibi yeniden üretmek yerine sadece hatalı bölge düzeltilir.

---

## Özet: rehbere eklenen yeni kurallar
1. **Karakter seti:** 12–15 referans (3 ifade dahil) ve 1 adet 5 saniyelik hareket videosu. **1. bölümden sonra kilitlenir.**
2. **Kamera hep göz hizasına yakın.** Alttan ya da tepeden çekim yalnızca referans setinde o açılar varsa yapılır.
3. **Hızlı hareketi ima et, gösterme.** El ve nesne etkileşiminde "uzan, kes, elinde" kalıbını kullan.
4. **Süreklilik tablosu tut:** kıyafet, prop ve konum her bölüm için kaydedilir.
5. **Mekân başına tek ışık tarifi** yaz ve her prompt'a aynen yapıştır.
6. **Klipleri kurguda %60–80'e kırp.** İlk ve son 2 saniyeyi at.
7. **Her bölüm yavaş bir yaklaşmayla ya da donmuş bir kareyle bitsin** (cliffhanger).
8. **Türkçe sesi önce kaydet ya da ElevenLabs ile üret**, sonra dudak senkronunu bu sese göre yaptır.
9. **GPT Image düzenlemeleri:** `xhigh` kalite, düzenleme zinciri yok, kısa ve "COMBINE, DON'T REINTERPRET" tarzı prompt'lar. Piksel birebir korunacaksa kompozit yap.
10. **Moderasyona karşı** kuru, görsel ve olgusal dil kullan. Romantik sahnede şiirsel kelimelerden kaçın.
11. **Renk:** "neutral white balance" yaz ve kurguda sarı kaymayı düzelt.
12. **Bütçe:** üretimlerin yaklaşık %25'inin kullanılamayacağını varsay. Unlimited'da bu zaman olarak, kredide para olarak ödenir.

---

## Kaynaklar
- [Seedance Review: 10 bölümlük AI kısa dizi üretim akışı ve hata kaydı](https://seedancereview.com/blog/seedance-ai-short-drama-workflow/)
- [OpenAI Community: ChatGPT Image Generation Has Gotten Significantly Worse Since October 29th](https://community.openai.com/t/1411701)
- [OpenAI Community: Image detail degrades across successive /v1/images/edits requests](https://community.openai.com/t/1412207)
- [OpenAI Community: AI artifacts in all image generations, cellular patterns](https://community.openai.com/t/1390816)
- [OpenAI Community: Images API repeatedly flags innocent romantic kissing](https://community.openai.com/t/1408741)
- [OpenAI Community: Introducing ChatGPT Images 2.6](https://community.openai.com/t/1412901)
- [OpenAI Community: Improving Precision Image Editing with GPT-Image 2.5 API](https://community.openai.com/t/1398022)
- [OpenAI Community: GPT Image 2.6 GIF frame limit](https://community.openai.com/t/1413021)
- [Hacker News: Seedance 2.5](https://news.ycombinator.com/item?id=49138302)
- [Hacker News: Keeping faces consistent across 24 AI comic pages](https://news.ycombinator.com/item?id=50631791)
- [Hacker News: The Lydian Stone, Vol 2](https://news.ycombinator.com/item?id=47282390)
- [Creatok: Master Seedance 2.5 practical tips](https://www.creatok.ai/blog/master-seedance2-5-practical-tips)
- [MindStudio: AI short film under $200](https://www.mindstudio.ai/blog/how-to-make-ai-short-film-under-200-claude-seedance)
- [Invideo: AI micro-drama cost](https://invideo.io/blog/ai-micro-drama-cost/)
- [Modellix: AI short drama, 60s episodes under $10](https://www.modellix.ai/blog/ai-short-drama)
