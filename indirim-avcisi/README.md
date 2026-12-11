# İndirim Avcısı

Bir ürünü aradığınızda **yerli ve yabancı mağazalardaki fiyatları tarayıp en ucuzdan pahalıya sıralayan**, aynı anda **indirim kodlarını, kuponları ve kampanyaları** bulan bir tarayıcı eklentisi (Chrome, Edge, Brave, Opera ve diğer Chromium tabanlı tarayıcılar).

Her şey **sizin tarayıcınızda** çalışır: arada sunucu yok, hesap yok, verileriniz hiçbir yere gönderilmez. Mağazalara sizin normal ziyaretinizmiş gibi bağlanır; bu yüzden sunuculardan yapılan taramaları engelleyen siteleri de çoğunlukla okuyabilir.

![Fiyat karşılaştırma ekranı](docs/ekran-fiyatlar.png)

> Ekran görüntüleri otomatik testten alınmıştır; içindeki ürün, fiyat ve kodlar test için hazırlanmış örnek verilerdir.

## Neler yapar?

**En ucuz fiyatı bulur**
- 12 Türk ve 6 yabancı mağazada aynı anda arama yapar (listesi aşağıda; ayarlardan açıp kapatabilir, kendi mağazanızı ekleyebilirsiniz).
- Yabancı fiyatları güncel kurla **TL'ye çevirir** (istenirse kargo/gümrük için yüzde ekler).
- Sonuçları fiyata göre sıralar; **en ucuz**, **Türkiye'de en ucuz** ve **yurt dışında en ucuz** teklifi ayrı kartlarda gösterir.
- Aranan ürünle eşleşmeyenleri ayıklar: kılıf, kablo, ekran koruyucu gibi **aksesuarları**, farklı model/kapasiteleri, **ikinci el / yenilenmiş** ilanları ve piyasanın çok altındaki **şüpheli fiyatları** işaretler veya gizler.
- Mağaza sayfasındaki eski fiyatı ve indirim yüzdesini, "Sepette %10", "Kargo bedava", "Kupon uygula" gibi etiketleri de gösterir.

**İndirim kodlarını ve kampanyaları tarar**
- Bing ve DuckDuckGo'da "mağaza + indirim kodu", "promo code", banka/kredi kartı kampanyası aramaları yapar.
- Bulunan kupon sitelerini, DonanımHaber gibi forumları, **Slickdeals** ve **Reddit** fırsat paylaşımlarını açıp içlerindeki kodları çıkarır.
- Her kod için mağaza, indirim tutarı, son kullanma tarihi ve **güven puanı** (kaç farklı kaynakta görüldüğü) gösterilir; tek tıkla kopyalanır.

**Alışveriş yaparken yanınızda**
- Bir ürün sayfasına girdiğinizde eklenti simgesinde turuncu **₺** rozeti çıkar; simgeye tıklayıp "En ucuzunu ve indirimleri bul" demeniz yeterli.
- Sepet/ödeme sayfasındayken, o site için bulunan kodları **"Uygula"** düğmesiyle kod alanına yazar ve "Uygula" butonuna basar, sonucu (kabul edildi/geçersiz) size söyler. Siparişi onaylayan veya ödeme yapan hiçbir düğmeye dokunmaz.

![Açılır pencere](docs/ekran-acilir-pencere.png) ![İndirim kodları](docs/ekran-kodlar.png)

## Kurulum (2 dakika)

1. **İndirin:** `indirim-avcisi.zip` dosyasını indirip bir klasöre çıkarın. (Ya da bu depodaki `indirim-avcisi/extension` klasörünü kullanın.)
2. Tarayıcıda adres çubuğuna yazın:
   - Chrome / Brave: `chrome://extensions`
   - Edge: `edge://extensions`
   - Opera: `opera://extensions`
3. Sağ üstteki (Edge'de sol alttaki) **Geliştirici modu** anahtarını açın.
4. **"Paketlenmemiş öğe yükle"** (Load unpacked) düğmesine basın ve zip'ten çıkan **`indirim-avcisi`** klasörünü seçin (içinde `manifest.json` olan klasör).
5. Yapboz simgesinden **İndirim Avcısı**'nı araç çubuğuna sabitleyin. Kurulumda açılan hoş geldin sayfasından ayarları gözden geçirebilirsiniz.

> Geliştirici modunda yüklenen eklentiler için tarayıcı ara sıra "geliştirici modu eklentilerini devre dışı bırak" uyarısı gösterebilir; "Kapat"/"Yoksay" demeniz yeterli.

## Kullanım

| Nasıl | Ne olur |
|---|---|
| Eklenti simgesine tıklayın | Açık sayfadaki ürün algılanır; "En ucuzunu ve indirimleri bul" ile tarama başlar. Ayrıca istediğiniz ürünü yazıp arayabilirsiniz. |
| Bir sayfada metni seçip **sağ tıklayın** → *“…” için en ucuzunu ve indirimleri bul* | Seçili metin aranır. Ürün sayfasında boş bir yere sağ tıklayıp *Bu ürünün en ucuzunu bul* da diyebilirsiniz. |
| Adres çubuğuna **`ind`** yazıp boşluk bırakın, ürün adını yazın | Doğrudan sonuç sayfası açılır. |
| **Alt + Shift + I** | Eklenti penceresini açar. |

Sonuç sayfasında dört sekme var:
- **Fiyatlar** — tüm teklifler; Türkiye / yurt dışı, sıralama, eşleşme düzeyi, aksesuar ve ikinci el filtreleri.
- **İndirim kodları** — bulunan kodlar ve kodlarını kendiniz görmeniz gereken kupon siteleri.
- **Kampanyalar** — mağaza sonuçlarındaki kampanya etiketleri, banka/kart kampanyaları, fırsat paylaşımları.
- **Mağaza linkleri** — tarayamadığımız ya da bakmak isteyebileceğiniz yerler için hazır arama linkleri (Google Alışveriş, Temu, Akakçe, Epey, fiyat geçmişi için CamelCamelCamel ve Keepa vb.).

## Taranan mağazalar

**Türkiye:** Trendyol, Hepsiburada, Amazon Türkiye, n11, Çiçeksepeti, Pazarama, PttAVM, Teknosa, MediaMarkt, Vatan Bilgisayar, Akakçe, Cimri *(Epey, Sahibinden, Dolap ayarlardan açılabilir)*

**Yurt dışı:** Bing Alışveriş (ABD'deki yüzlerce satıcıyı tek seferde getirir), Amazon.com, Amazon.de, eBay, AliExpress, idealo *(Amazon.co.uk, Geizhals, Newegg, Walmart ayarlardan açılabilir)*

**Kendi mağazanızı ekleyin:** Ayarlar → Özel mağazalar bölümüne sitenin arama adresini, aranan kelimenin yerine `{q}` yazarak girin. Örnek: `https://www.ornekmagaza.com/arama?q={q}`. Eklenti sayfadaki ürün kartlarını, gömülü ürün verisini veya yapılandırılmış veriyi (JSON-LD) otomatik tanımaya çalışır.

## Nasıl çalışır?

1. Her mağazanın arama sayfası (varsa herkese açık arama servisi) arka planda açılır.
2. Ürünler sırasıyla şu yollarla okunur: mağazaya özel ayrıştırıcı → sayfaya gömülü ürün verisi (`__NEXT_DATA__`, `window.__STATE__` vb.) → JSON-LD → genel sayfa yapısı tahmini.
3. Doğrudan isteği engelleyen ya da içeriği sonradan çizen sitelerde **derin tarama** devreye girer: sayfa küçültülmüş bir pencerede gerçek sekme olarak açılır, sadece okunur ve kapatılır. (Taramada kısa süreliğine küçültülmüş bir pencere görürseniz sebebi budur; ayarlardan kapatabilirsiniz.)
4. Başlıklar aradığınız ürünle karşılaştırılıp puanlanır; kur çevrilir, sıralanır.
5. Kod/kampanya taraması paralel yürür ve sonuçlar geldikçe ekrana düşer.

## Bilinmesi gerekenler

- **Siteler değişir.** Mağazalar sayfa yapılarını sık değiştirir veya otomatik erişimi engeller. Bir mağaza "engelledi" ya da "sonuç yok" görünürse, mağaza çipine tıklayıp o sitenin arama sayfasını kendiniz açabilirsiniz.
- **Kodların hepsi çalışmayabilir.** Kodlar internetteki paylaşımlardan toplanır; süresi dolmuş, kişiye özel veya belirli ürünlerde geçerli kodlar da çıkabilir. Güven puanı yüksek olanları önce deneyin.
- **Yurt dışı fiyatlarına kargo ve gümrük dahil değildir.** Ayarlar → "Yurt dışı ürünlere tahmini gümrük + kargo ekle (%)" ile bir pay ekleyebilirsiniz.
- **Kur bilgisi** açık kaynaklı kur servislerinden (open.er-api.com, frankfurter.app) alınır ve 6 saat saklanır; ulaşılamazsa yaklaşık kur kullanılır ve bu belirtilir.
- **Eşleşme puanı** bir tahmindir. "Tam + yakın" varsayılanıyla bazı yakın modeller görünebilir; filtreden "Sadece tam eşleşme"yi seçebilirsiniz.

## Gizlilik ve izinler

- Arama geçmişi ve ayarlar yalnızca tarayıcınızda (`chrome.storage.local`) tutulur; istediğiniz zaman Ayarlar'dan silebilirsiniz.
- Eklenti bir sunucuya veri göndermez; yalnızca mağazalara, arama motorlarına, kupon/fırsat sitelerine ve kur servisine sizin tarayıcınızdan istek atar.
- **Tüm sitelere erişim** izni, mağaza sayfalarını okuyabilmek, ürün sayfasını tanıyabilmek ve ödeme sayfasında kod alanını doldurabilmek için gereklidir.

## Geliştiriciler için

```bash
cd indirim-avcisi
npm install          # yalnızca test bağımlılığı (linkedom)
npm test             # birim testleri (fiyat ayrıştırma, ürün çıkarma, eşleşme, kodlar, arama)
npm run e2e          # eklentiyi gerçek Chromium'a yükleyip uçtan uca dener (Playwright gerekir)
npm run zip          # dist/indirim-avcisi.zip paketini oluşturur
```

Uçtan uca test internete çıkmaz: tüm mağaza ve servis yanıtları `test/fixtures` altındaki örneklerle karşılanır.

Klasör yapısı:

```
extension/
  manifest.json
  src/background.js        sağ tık menüsü, adres çubuğu komutu, ₺ rozeti
  src/content/content.js   ürün sayfası tanıma, kupon alanını doldurma
  src/shared/              fiyat ayrıştırma ve ürün çıkarma (sayfada ve testte ortak)
  src/core/                mağazalar, arama, eşleşme puanı, kur, kod/kampanya tarama, derin tarama
  src/ui/                  açılır pencere, sonuç sayfası, ayarlar
test/                      birim testleri, örnek sayfalar, uçtan uca test
tools/                     simge üretimi ve zip paketleme
```
