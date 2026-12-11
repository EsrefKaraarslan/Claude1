// Mağaza sayfalarını taklit eden sentetik örnekler (gerçek sitelerin yaygın yapılarına göre).
// Hem birim testlerinde hem de uçtan uca (Playwright) testte sahte yanıt olarak kullanılır.

const esc = (s) => String(s).replace(/&/g, '&amp;').replace(/</g, '&lt;');

/** Trendyol benzeri JSON API yanıtı */
export function trendyolApi() {
  return JSON.stringify({
    isSuccess: true,
    result: {
      totalCount: 3,
      products: [
        { id: 1, name: 'iPhone 15 128 GB Siyah', brand: { id: 101, name: 'Apple' }, url: '/apple/iphone-15-128-gb-siyah-p-1001', images: ['/ty1/product/media/images/1.jpg'], price: { sellingPrice: 52999, originalPrice: 57999, discountedPrice: 51999, currency: 'TRY' }, promotions: [{ name: 'Sepette %5 İndirim' }], freeCargo: true },
        { id: 2, name: 'iPhone 15 128 GB Mavi', brand: { id: 101, name: 'Apple' }, url: '/apple/iphone-15-128-gb-mavi-p-1002', images: ['/ty1/product/media/images/2.jpg'], price: { sellingPrice: 53499, originalPrice: 53499, currency: 'TRY' }, promotions: [] },
        { id: 3, name: 'iPhone 15 Uyumlu Silikon Kılıf', brand: { id: 202, name: 'Kılıfçı' }, url: '/kilifci/iphone-15-kilif-p-1003', images: ['/ty1/product/media/images/3.jpg'], price: { sellingPrice: 149.9, originalPrice: 199.9, currency: 'TRY' } },
      ],
    },
  });
}

/** Next.js (__NEXT_DATA__) kullanan karşılaştırma sitesi (Cimri benzeri) */
export function nextDataPage() {
  const data = {
    props: { pageProps: { searchResult: { products: [
      { title: 'Apple iPhone 15 128 GB', path: '/cep-telefonlari/en-ucuz-apple-iphone-15-128-gb-fiyatlari', imageUrl: 'https://img.example.com/a.jpg', minPrice: 50999.0, offerCount: 24, merchantName: 'En ucuz 24 satıcı' },
      { title: 'Apple iPhone 15 256 GB', path: '/cep-telefonlari/en-ucuz-apple-iphone-15-256-gb-fiyatlari', imageUrl: 'https://img.example.com/b.jpg', minPrice: 58999.0 },
      { title: 'Apple iPhone 15 Plus 128 GB', path: '/cep-telefonlari/en-ucuz-apple-iphone-15-plus-128-gb-fiyatlari', imageUrl: 'https://img.example.com/c.jpg', minPrice: 59999.0 },
    ] }, filters: [{ name: 'Marka', values: [{ name: 'Apple', count: 10 }] }] } },
  };
  return `<!DOCTYPE html><html><head><title>iphone 15 - Cimri</title></head><body><div id="__next"><p>Yükleniyor…</p></div>
<script id="__NEXT_DATA__" type="application/json">${JSON.stringify(data)}</script></body></html>`;
}

/** window.X = {...} ile gömülü durum (Hepsiburada/n11 benzeri) */
export function windowStatePage() {
  const state = { search: { items: [
    { productName: 'Apple iPhone 15 128 GB Pembe', productUrl: 'https://www.n11.com/urun/apple-iphone-15-128-gb-pembe-123', image: 'https://n11scdn.example.com/1.jpg', price: { value: '51.749,00 TL', original: '54.999,00 TL' }, sellerName: 'TeknoMarket' },
    { productName: 'Apple iPhone 15 128 GB Yeşil', productUrl: 'https://www.n11.com/urun/apple-iphone-15-128-gb-yesil-124', image: 'https://n11scdn.example.com/2.jpg', price: { value: '52.100,00 TL' }, sellerName: 'MobilDünyası' },
  ] } };
  return `<!DOCTYPE html><html><head><title>n11</title></head><body><div id="app"></div>
<script>window.__INITIAL_STATE__ = ${JSON.stringify(state)};window.foo = function(){ return {a:1}; };</script></body></html>`;
}

/** JSON-LD ItemList */
export function jsonLdPage() {
  const ld = {
    '@context': 'https://schema.org', '@type': 'ItemList',
    itemListElement: [
      { '@type': 'ListItem', position: 1, item: { '@type': 'Product', name: 'Apple iPhone 15 128GB Siyah', url: 'https://www.teknosa.com/apple-iphone-15-128gb-siyah-p-1', image: 'https://img.teknosa.com/1.jpg', offers: { '@type': 'Offer', price: '53999.00', priceCurrency: 'TRY' } } },
      { '@type': 'ListItem', position: 2, item: { '@type': 'Product', name: 'Apple iPhone 15 Pro 128GB', url: 'https://www.teknosa.com/apple-iphone-15-pro-128gb-p-2', image: 'https://img.teknosa.com/2.jpg', offers: { '@type': 'AggregateOffer', lowPrice: '64999', priceCurrency: 'TRY' } } },
    ],
  };
  return `<!DOCTYPE html><html><head><title>Teknosa</title><script type="application/ld+json">${JSON.stringify(ld)}</script></head><body><h1>Arama</h1></body></html>`;
}

/** Klasik HTML kartlar (Hepsiburada benzeri), eski/yeni fiyat, taksit ve kargo metinleriyle */
export function domCardsPage() {
  const card = (id, title, price, old, extra = '') => `
    <li class="productListContent-item">
      <article class="product-card">
        <a href="/${id}-p-HB${id}" title="${esc(title)}">
          <img src="data:image/gif;base64,R0lGOD" data-src="https://productimages.example.com/${id}.jpg" alt="${esc(title)}">
          <h3 class="product-title"><span>${esc(title)}</span></h3>
        </a>
        <div class="price-container">
          ${old ? `<div class="price-old"><del>${old}</del></div>` : ''}
          <div class="price-value" data-test-id="price-current-price">${price}</div>
          <div class="installment">12 x ${Math.round(parseFloat(price) * 10) / 10} TL</div>
        </div>
        ${extra}
      </article>
    </li>`;
  return `<!DOCTYPE html><html><head><title>Hepsiburada</title></head><body>
  <header><nav><a href="/sepet">Sepetim 0,00 TL</a></nav></header>
  <div class="banner">500 TL ve üzeri kargo bedava</div>
  <ul class="productListContent">
    ${card(1, 'Apple iPhone 15 128 GB Siyah', '51.299,00 TL', '55.999,00 TL', '<span class="badge">Kupon fırsatı: 500 TL</span>')}
    ${card(2, 'Apple iPhone 15 128 GB Mavi', '52.199,00 TL', '')}
    ${card(3, 'iPhone 15 Uyumlu Kamera Lens Koruyucu', '89,90 TL', '149,90 TL')}
  </ul>
  <footer>© Hepsiburada</footer></body></html>`;
}

/** Amazon arama sonucu yapısı */
export function amazonPage(currencyText = '52.499,00 TL') {
  const item = (asin, title, price, old) => `
  <div data-component-type="s-search-result" data-asin="${asin}" class="s-result-item">
    <img class="s-image" src="https://m.media-amazon.com/images/I/${asin}.jpg">
    <h2 aria-label="${esc(title)}" class="a-size-base-plus"><span>${esc(title)}</span></h2>
    <a class="a-link-normal" href="/dp/${asin}/ref=sr_1_1">link</a>
    <span class="a-price"><span class="a-offscreen">${price}</span><span aria-hidden="true">${price}</span></span>
    ${old ? `<span class="a-price a-text-price" data-a-strike="true"><span class="a-offscreen">${old}</span></span>` : ''}
    <span class="s-coupon-unclipped">%5 kupon uygula</span>
  </div>`;
  return `<!DOCTYPE html><html><body><div class="s-main-slot">
    ${item('B0CHX1W1XY', 'Apple iPhone 15 (128 GB) - Siyah', currencyText, '56.999,00 TL')}
    ${item('B0CHX2F5QT', 'Apple iPhone 15 (256 GB) - Mavi', '59.999,00 TL', '')}
  </div></body></html>`;
}

/** eBay arama sonucu yapısı */
export function ebayPage() {
  return `<!DOCTYPE html><html><body><ul class="srp-results">
    <li class="s-item"><div class="s-item__title">Shop on eBay</div><span class="s-item__price">$20.00</span></li>
    <li class="s-item"><a class="s-item__link" href="https://www.ebay.com/itm/1234567890?hash=x"><div class="s-item__title"><span>Apple iPhone 15 128GB Black Unlocked</span></div></a>
      <img src="https://i.ebayimg.com/1.jpg"><span class="SECONDARY_INFO">Pre-Owned</span><span class="s-item__price">$499.99</span><span class="s-item__shipping">+$35.00 shipping</span></li>
    <li class="s-item"><a class="s-item__link" href="https://www.ebay.com/itm/2234567890"><div class="s-item__title"><span>Apple iPhone 15 128GB Blue - Brand New Sealed</span></div></a>
      <img src="https://i.ebayimg.com/2.jpg"><span class="SECONDARY_INFO">Brand New</span><span class="s-item__price">$629.00</span></li>
  </ul></body></html>`;
}

/** Bot koruması sayfası */
export function cloudflarePage() {
  return '<!DOCTYPE html><html><head><title>Just a moment...</title></head><body><div id="cf-chl-widget">Checking your browser</div></body></html>';
}

/** Tek ürün sayfası (içerik betiği testi) */
export function productPage() {
  const ld = { '@context': 'https://schema.org', '@type': 'Product', name: 'Apple iPhone 15 128 GB Siyah (Apple Türkiye Garantili)', brand: { '@type': 'Brand', name: 'Apple' }, gtin13: '0195949035982', image: '/img/p.jpg', offers: { '@type': 'Offer', price: '54999.00', priceCurrency: 'TRY', availability: 'https://schema.org/InStock' } };
  return `<!DOCTYPE html><html><head><title>Apple iPhone 15 128 GB Siyah Fiyatı - Demo Mağaza</title>
  <meta property="og:site_name" content="Demo Mağaza"><script type="application/ld+json">${JSON.stringify(ld)}</script></head>
  <body><h1>Apple iPhone 15 128 GB Siyah</h1><div class="price">54.999,00 TL</div>
  <div class="campaign">Sepette %10 indirim</div><div>Kargo Bedava</div><div>Peşin fiyatına 6 taksit</div></body></html>`;
}

/** Kupon alanlı ödeme sayfası (kupon uygulama testi) */
export function checkoutPage() {
  return `<!DOCTYPE html><html><head><title>Sepetim - Demo Mağaza</title></head><body>
  <h1>Sepetim</h1>
  <form id="order" onsubmit="document.body.dataset.ordered='1';return false;">
    <div class="summary">Toplam: <span id="total">1.000,00 TL</span></div>
    <div class="coupon-box">
      <a href="#" id="toggle" onclick="document.getElementById('cbox').style.display='block';return false;">İndirim kodunuz var mı?</a>
      <div id="cbox" style="display:none">
        <input type="text" name="couponCode" placeholder="Kupon kodu">
        <button type="button" id="apply" onclick="var v=document.querySelector('[name=couponCode]').value;document.getElementById('msg').textContent = v==='YILBASI25' ? 'Kupon uygulandı: %25 indirim' : 'Geçersiz kupon kodu';if(v==='YILBASI25')document.getElementById('total').textContent='750,00 TL';">Uygula</button>
        <div id="msg"></div>
      </div>
    </div>
    <input type="text" name="zip" placeholder="Posta kodu">
    <button type="submit" id="pay">Siparişi Tamamla</button>
  </form></body></html>`;
}

/** Bing web araması (Türkçe kupon sonuçları) */
export function bingCouponPage() {
  const r = (title, url, snippet) => `<li class="b_algo"><h2><a href="${url}">${esc(title)}</a></h2><div class="b_caption"><p>${esc(snippet)}</p></div></li>`;
  return `<!DOCTYPE html><html><body><ol id="b_results">
    ${r('Trendyol İndirim Kodu Aralık 2026 - Geçerli Kuponlar', 'https://www.kuponornek.com/trendyol-indirim-kodu', 'Trendyol indirim kodu: YILBASI25 ile sepette %25 indirim. Son gün 31.12.2026. Ayrıca KASIM150 koduyla 150 TL indirim.')}
    ${r('Trendyol Kampanyaları', 'https://www.trendyol.com/kampanyalar', 'Trendyol Efsane Aralık kampanyası: seçili ürünlerde %50’ye varan indirim.')}
    ${r('iPhone 15 128 GB indirimde! - DonanımHaber Forum', 'https://forum.donanimhaber.com/iphone-15-firsat--123', 'iPhone 15 128 GB 49.999 TL, kupon kodu IPH15FIRSAT ile ekstra 1.000 TL indirim.')}
    ${r('Bonus kart Trendyol kampanyası', 'https://www.bonus.com.tr/kampanyalar/trendyol', 'Trendyol alışverişlerinize 500 TL bonus fırsatı.')}
  </ol></body></html>`;
}

export function couponSitePage() {
  return `<!DOCTYPE html><html><body>
    <div class="coupon"><h3>%25 indirim</h3><button data-code="YILBASI25">Kodu göster</button><span>Son gün: 31.12.2026</span></div>
    <div class="coupon"><h3>200 TL indirim</h3><span class="coupon-code">SEPET200</span></div>
  </body></html>`;
}

export function redditJson() {
  return JSON.stringify({ data: { children: [
    { data: { title: '[Phone] Apple iPhone 15 128GB $599 (Best Buy)', permalink: '/r/deals/comments/abc/iphone15/', subreddit: 'deals', subreddit_name_prefixed: 'r/deals', url: 'https://www.bestbuy.com/site/iphone-15', created_utc: 1797000000, score: 42, selftext: 'Use code SAVE50NOW at checkout' } },
    { data: { title: 'What phone should I buy?', permalink: '/r/phones/comments/x/', subreddit: 'phones', created_utc: 1797000000, score: 3, selftext: '' } },
  ] } });
}
