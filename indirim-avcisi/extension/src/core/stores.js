// İndirim Avcısı — taranan mağazalar ve karşılaştırma siteleri.
//
// Alanlar:
//   search    : arama adresi. {q} = URL kodlu sorgu, {q+} = boşluklar "+" ile, {qDash} = boşluklar "-" ile
//   api       : (isteğe bağlı) önce denenecek JSON uç noktası
//   parser    : siteye özel ayrıştırıcı (amazon | ebay | bingshop); yoksa genel motor kullanılır
//   kind      : market (pazaryeri) | retail (mağaza) | aggregator (fiyat karşılaştırma) | secondhand (ikinci el)
//   enabled   : varsayılan olarak açık mı
//   deep      : engellenirse/boş dönerse gizli sekmede gerçek tarayıcıyla denensin mi
//
// Siteler yapılarını sık değiştirir; bir mağaza sonuç vermezse "Mağaza linkleri" sekmesinden
// doğrudan aramaya gidebilirsiniz. Ayarlar sayfasından kendi mağazanızı da ekleyebilirsiniz.

export const STORES = [
  // ---------------------------------------------------------------- Türkiye: pazaryerleri
  {
    id: 'trendyol', name: 'Trendyol', country: 'TR', currency: 'TRY', kind: 'market', domain: 'trendyol.com',
    search: 'https://www.trendyol.com/sr?q={q}',
    api: { url: 'https://public.trendyol.com/discovery-web-searchgw-service/v2/api/infinite-scroll/sr?q={q}&qt={q}&st={q}&os=1&pi=1&culture=tr-TR&storefrontId=1&channelId=1' },
    urlBase: 'https://www.trendyol.com', imageBase: 'https://cdn.dsmcdn.com', enabled: true,
  },
  { id: 'hepsiburada', name: 'Hepsiburada', country: 'TR', currency: 'TRY', kind: 'market', domain: 'hepsiburada.com', search: 'https://www.hepsiburada.com/ara?q={q}', enabled: true },
  { id: 'amazontr', name: 'Amazon Türkiye', country: 'TR', currency: 'TRY', kind: 'market', domain: 'amazon.com.tr', search: 'https://www.amazon.com.tr/s?k={q+}', parser: 'amazon', enabled: true },
  { id: 'n11', name: 'n11', country: 'TR', currency: 'TRY', kind: 'market', domain: 'n11.com', search: 'https://www.n11.com/arama?q={q}', enabled: true },
  { id: 'ciceksepeti', name: 'Çiçeksepeti', country: 'TR', currency: 'TRY', kind: 'market', domain: 'ciceksepeti.com', search: 'https://www.ciceksepeti.com/arama?query={q}', enabled: true },
  { id: 'pazarama', name: 'Pazarama', country: 'TR', currency: 'TRY', kind: 'market', domain: 'pazarama.com', search: 'https://www.pazarama.com/arama?q={q}', enabled: true },
  { id: 'pttavm', name: 'PttAVM', country: 'TR', currency: 'TRY', kind: 'market', domain: 'pttavm.com', search: 'https://www.pttavm.com/arama?q={q}', enabled: true },

  // ---------------------------------------------------------------- Türkiye: mağazalar
  { id: 'teknosa', name: 'Teknosa', country: 'TR', currency: 'TRY', kind: 'retail', domain: 'teknosa.com', search: 'https://www.teknosa.com/arama/?s={q}', enabled: true },
  { id: 'mediamarkt', name: 'MediaMarkt', country: 'TR', currency: 'TRY', kind: 'retail', domain: 'mediamarkt.com.tr', search: 'https://www.mediamarkt.com.tr/tr/search.html?query={q}', enabled: true },
  { id: 'vatan', name: 'Vatan Bilgisayar', country: 'TR', currency: 'TRY', kind: 'retail', domain: 'vatanbilgisayar.com', search: 'https://www.vatanbilgisayar.com/arama/{q}/', enabled: true },

  // ---------------------------------------------------------------- Türkiye: fiyat karşılaştırma
  { id: 'akakce', name: 'Akakçe', country: 'TR', currency: 'TRY', kind: 'aggregator', domain: 'akakce.com', search: 'https://www.akakce.com/arama/?q={q}', enabled: true },
  { id: 'cimri', name: 'Cimri', country: 'TR', currency: 'TRY', kind: 'aggregator', domain: 'cimri.com', search: 'https://www.cimri.com/arama?q={q}', enabled: true },
  { id: 'epey', name: 'Epey', country: 'TR', currency: 'TRY', kind: 'aggregator', domain: 'epey.com', search: 'https://www.epey.com/ara/{q}', enabled: false },

  // ---------------------------------------------------------------- Türkiye: ikinci el
  { id: 'sahibinden', name: 'Sahibinden', country: 'TR', currency: 'TRY', kind: 'secondhand', domain: 'sahibinden.com', search: 'https://www.sahibinden.com/arama?query_text={q}', enabled: false },
  { id: 'dolap', name: 'Dolap', country: 'TR', currency: 'TRY', kind: 'secondhand', domain: 'dolap.com', search: 'https://dolap.com/ara?q={q}', enabled: false },

  // ---------------------------------------------------------------- Yurt dışı
  { id: 'bingshop', name: 'Bing Alışveriş', country: 'US', currency: 'USD', kind: 'aggregator', domain: 'bing.com', search: 'https://www.bing.com/shop?q={q}&cc=us&setlang=en', parser: 'bingshop', enabled: true, deep: false },
  { id: 'amazoncom', name: 'Amazon.com (ABD)', country: 'US', currency: 'USD', kind: 'market', domain: 'amazon.com', search: 'https://www.amazon.com/s?k={q+}', parser: 'amazon', enabled: true },
  { id: 'amazonde', name: 'Amazon.de (Almanya)', country: 'DE', currency: 'EUR', kind: 'market', domain: 'amazon.de', search: 'https://www.amazon.de/s?k={q+}', parser: 'amazon', enabled: true },
  { id: 'amazonuk', name: 'Amazon.co.uk (İngiltere)', country: 'GB', currency: 'GBP', kind: 'market', domain: 'amazon.co.uk', search: 'https://www.amazon.co.uk/s?k={q+}', parser: 'amazon', enabled: false },
  { id: 'ebay', name: 'eBay', country: 'US', currency: 'USD', kind: 'market', domain: 'ebay.com', search: 'https://www.ebay.com/sch/i.html?_nkw={q+}', parser: 'ebay', enabled: true },
  { id: 'aliexpress', name: 'AliExpress', country: 'CN', currency: 'USD', kind: 'market', domain: 'aliexpress.com', search: 'https://www.aliexpress.com/w/wholesale-{qDash}.html', enabled: true },
  { id: 'idealo', name: 'idealo (Almanya)', country: 'DE', currency: 'EUR', kind: 'aggregator', domain: 'idealo.de', search: 'https://www.idealo.de/preisvergleich/MainSearchProductCategory.html?q={q}', enabled: true },
  { id: 'geizhals', name: 'Geizhals (AB)', country: 'DE', currency: 'EUR', kind: 'aggregator', domain: 'geizhals.eu', search: 'https://geizhals.eu/?fs={q}', enabled: false },
  { id: 'newegg', name: 'Newegg (ABD)', country: 'US', currency: 'USD', kind: 'retail', domain: 'newegg.com', search: 'https://www.newegg.com/p/pl?d={q}', enabled: false },
  { id: 'walmart', name: 'Walmart (ABD)', country: 'US', currency: 'USD', kind: 'retail', domain: 'walmart.com', search: 'https://www.walmart.com/search?q={q}', enabled: false, note: "Türkiye'ye gönderim yapmayabilir" },
];

/** Taranmayan ama tek tıkla açılabilen ek kaynaklar. */
export const QUICK_LINKS = [
  { name: 'Google Alışveriş (TR)', url: 'https://www.google.com/search?tbm=shop&hl=tr&gl=tr&q={q}' },
  { name: 'Google Alışveriş (Global)', url: 'https://www.google.com/search?tbm=shop&hl=en&gl=us&q={q}' },
  { name: 'Akakçe', url: 'https://www.akakce.com/arama/?q={q}' },
  { name: 'Cimri', url: 'https://www.cimri.com/arama?q={q}' },
  { name: 'Epey', url: 'https://www.epey.com/ara/{q}' },
  { name: 'Temu', url: 'https://www.temu.com/search_result.html?search_key={q}' },
  { name: 'CamelCamelCamel (Amazon fiyat geçmişi)', url: 'https://camelcamelcamel.com/search?sq={q}' },
  { name: 'Keepa (Amazon fiyat geçmişi)', url: 'https://keepa.com/#!search/1-{q}' },
  { name: 'DonanımHaber Sıcak Fırsatlar', url: 'https://www.bing.com/search?q=site%3Aforum.donanimhaber.com+{q}+f%C4%B1rsat' },
  { name: 'Slickdeals', url: 'https://slickdeals.net/newsearch.php?q={q}&searcharea=deals&searchin=first' },
  { name: 'Reddit fırsatları', url: 'https://www.reddit.com/search/?q={q}%20deal&sort=new' },
  { name: 'Google: kupon kodu', url: 'https://www.google.com/search?q={q}+kupon+kodu' },
];

export const COUNTRY = {
  TR: { flag: '🇹🇷', name: 'Türkiye' },
  US: { flag: '🇺🇸', name: 'ABD' },
  DE: { flag: '🇩🇪', name: 'Almanya' },
  GB: { flag: '🇬🇧', name: 'İngiltere' },
  CN: { flag: '🇨🇳', name: 'Çin' },
  EU: { flag: '🇪🇺', name: 'Avrupa' },
  XX: { flag: '🌐', name: 'Diğer' },
};

export const KIND_LABEL = {
  market: 'Pazaryeri',
  retail: 'Mağaza',
  aggregator: 'Fiyat karşılaştırma',
  secondhand: 'İkinci el',
  custom: 'Özel',
};

export function fillTemplate(tpl, q) {
  const enc = encodeURIComponent(q.trim());
  return tpl
    .replace(/\{q\+\}/g, enc.replace(/%20/g, '+'))
    .replace(/\{qDash\}/g, encodeURIComponent(q.trim().replace(/\s+/g, '-')))
    .replace(/\{q\}/g, enc);
}

/** Ayarlara göre etkin mağazaları (özel mağazalar dahil) döndürür. */
export function activeStores(settings) {
  const state = (settings && settings.storeState) || {};
  const list = STORES.filter((s) => (s.id in state ? state[s.id] : s.enabled));
  const custom = ((settings && settings.customStores) || [])
    .filter((c) => c && c.search && c.enabled !== false)
    .map((c, i) => ({
      id: 'custom' + i,
      name: c.name || 'Özel mağaza',
      country: c.country || 'TR',
      currency: c.currency || 'TRY',
      kind: 'custom',
      domain: (() => { try { return new URL(c.search.replace(/\{[^}]+\}/g, 'x')).hostname.replace(/^www\./, ''); } catch (e) { return ''; } })(),
      search: c.search,
      enabled: true,
    }));
  const withForeign = settings && settings.includeForeign === false ? list.filter((s) => s.country === 'TR') : list;
  return withForeign.concat(custom);
}
