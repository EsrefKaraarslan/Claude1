import { test } from 'node:test';
import assert from 'node:assert/strict';
import { IA, parse, fixture } from './helpers.mjs';
import * as F from './fixtures/pages.mjs';

const P = IA.price;
const X = IA.extract;

test('fiyat metinleri: TR, ABD, AB, İngiltere biçimleri', () => {
  const cases = [
    ['1.299,99 TL', 1299.99, 'TRY'], ['₺1.299', 1299, 'TRY'], ['$1,299.99', 1299.99, 'USD'], ['1 299,99 €', 1299.99, 'EUR'],
    ['1 299,99 €', 1299.99, 'EUR'], ['£12.5', 12.5, 'GBP'], ['12,5 TL', 12.5, 'TRY'], ['TRY 45,678.90', 45678.9, 'TRY'],
    ['US $12.00', 12, 'USD'], ['1.299.999 TL', 1299999, 'TRY'], ['49.999 TL', 49999, 'TRY'], ['EUR 89,00', 89, 'EUR'],
  ];
  for (const [s, amount, cur] of cases) {
    const p = P.parsePrice(s);
    assert.ok(p, s);
    assert.equal(p.amount, amount, s);
    assert.equal(p.currency, cur, s);
  }
  assert.equal(P.parsePrice('128 GB'), null);
  assert.equal(P.parsePrice('BTL 50'), null);
  assert.equal(P.parseNumber('1.299'), 1299);
  assert.equal(P.parseNumber('12.99'), 12.99);
  assert.equal(P.parseNumber('0,500'), 0.5);
});

test('Bing yönlendirme linki çözülür', () => {
  const u = IA.util.decodeBingUrl('https://www.bing.com/ck/a?!&&p=x&u=a1aHR0cHM6Ly93d3cudHJlbmR5b2wuY29tLw&ntb=1');
  assert.equal(u, 'https://www.trendyol.com/');
});

test('JSON API (Trendyol benzeri) ürünleri, eski fiyat ve kampanya etiketi', () => {
  const r = X.extractListingsFromJson(JSON.parse(F.trendyolApi()), 'https://www.trendyol.com', { urlBase: 'https://www.trendyol.com', imageBase: 'https://cdn.dsmcdn.com', currency: 'TRY' });
  assert.equal(r.listings.length, 3);
  const a = r.listings[0];
  assert.equal(a.title, 'Apple iPhone 15 128 GB Siyah');
  assert.equal(a.price, 51999);
  assert.equal(a.oldPrice, 57999);
  assert.equal(a.url, 'https://www.trendyol.com/apple/iphone-15-128-gb-siyah-p-1001');
  assert.equal(a.image, 'https://cdn.dsmcdn.com/ty1/product/media/images/1.jpg');
  assert.ok(a.tags.includes('Sepette %5 İndirim'));
  assert.ok(a.tags.includes('Kargo bedava'));
});

test('__NEXT_DATA__ içindeki ürün dizisi bulunur', () => {
  const r = X.extractListings(parse(F.nextDataPage()), 'https://www.cimri.com/arama?q=iphone', { currency: 'TRY' });
  assert.equal(r.strategy, 'json');
  assert.equal(r.listings.length, 3);
  assert.equal(r.listings[0].price, 50999);
  assert.equal(r.listings[0].url, 'https://www.cimri.com/cep-telefonlari/en-ucuz-apple-iphone-15-128-gb-fiyatlari');
});

test('window.__INITIAL_STATE__ = {...} gömülü durumu okunur', () => {
  const r = X.extractListings(parse(F.windowStatePage()), 'https://www.n11.com/arama?q=iphone', { currency: 'TRY' });
  assert.equal(r.listings.length, 2);
  assert.equal(r.listings[0].price, 51749);
  assert.equal(r.listings[0].oldPrice, 54999);
  assert.equal(r.listings[0].seller, 'TeknoMarket');
});

test('JSON-LD ItemList okunur (AggregateOffer dahil)', () => {
  const r = X.extractListings(parse(F.jsonLdPage()), 'https://www.teknosa.com/arama/?s=iphone', { currency: 'TRY' });
  assert.equal(r.listings.length, 2);
  assert.equal(r.listings[0].price, 53999);
  assert.equal(r.listings[1].price, 64999);
});

test('DOM sezgisi: kartlar, eski fiyat, taksit/kargo metinleri ayıklanır', () => {
  const r = X.extractListings(parse(F.domCardsPage()), 'https://www.hepsiburada.com/ara?q=iphone', { currency: 'TRY' });
  assert.equal(r.strategy, 'dom');
  assert.equal(r.listings.length, 3);
  const a = r.listings.find((l) => /Siyah/.test(l.title));
  assert.equal(a.price, 51299);
  assert.equal(a.oldPrice, 55999);
  assert.equal(a.url, 'https://www.hepsiburada.com/1-p-HB1');
  assert.equal(a.image, 'https://productimages.example.com/1.jpg');
  assert.ok(a.tags.some((t) => /Kupon/.test(t)));
  // "Sepetim 0,00 TL" ve "500 TL üzeri kargo bedava" ürün sayılmamalı
  assert.ok(r.listings.every((l) => l.price > 50));
});

test('Amazon ayrıştırıcı: fiyat, eski fiyat, kupon ve temiz /dp/ linki', () => {
  const r = X.extractListings(parse(F.amazonPage()), 'https://www.amazon.com.tr/s?k=iphone', { currency: 'TRY', parser: 'amazon' });
  assert.equal(r.strategy, 'site');
  assert.equal(r.listings.length, 2);
  assert.equal(r.listings[0].price, 52499);
  assert.equal(r.listings[0].oldPrice, 56999);
  assert.equal(r.listings[0].url, 'https://www.amazon.com.tr/dp/B0CHX1W1XY');
  assert.ok(r.listings[0].tags.some((t) => /kupon/.test(t)));
});

test('eBay ayrıştırıcı: "Shop on eBay" atlanır, durum etiketi eklenir', () => {
  const r = X.extractListings(parse(F.ebayPage()), 'https://www.ebay.com/sch/i.html?_nkw=iphone', { currency: 'USD', parser: 'ebay' });
  assert.equal(r.listings.length, 2);
  assert.equal(r.listings[0].price, 499.99);
  assert.equal(r.listings[0].currency, 'USD');
  assert.equal(r.listings[0].url, 'https://www.ebay.com/itm/1234567890');
  assert.ok(r.listings[0].tags.includes('Pre-Owned'));
});

test('Bing Alışveriş (gerçek sayfadan kesit): satıcı adlarıyla teklifler', () => {
  const r = X.extractListings(parse(fixture('bing-shopping.html')), 'https://www.bing.com/shop?q=airpods', { currency: 'USD', parser: 'bingshop' });
  assert.equal(r.listings.length, 5);
  assert.equal(r.listings[0].price, 199.99);
  assert.equal(r.listings[0].oldPrice, 249.99);
  assert.ok(r.listings[0].seller);
  assert.ok(!r.listings[0].title.endsWith('…'));
  assert.match(r.listings[0].url, /^https:\/\/www\.bing\.com\/shop\/productdetails/);
});

test('bot koruması sayfası tanınır', () => {
  assert.equal(X.detectBlock(F.cloudflarePage(), 200), true);
  assert.equal(X.detectBlock('<html>ok</html>', 403), true);
  assert.equal(X.detectBlock(F.domCardsPage(), 200), false);
});

test('ürün sayfası tespiti: JSON-LD, temiz ad, sorgu ve sayfa kampanyaları', () => {
  const info = X.extractProductInfo(parse(F.productPage()), 'https://demo.example.com/apple-iphone-15-p-1');
  assert.equal(info.confidence, 3);
  assert.equal(info.price, 54999);
  assert.equal(info.currency, 'TRY');
  assert.equal(info.gtin, '0195949035982');
  assert.equal(info.query, 'Apple iPhone 15 128 GB Siyah');
  assert.ok(info.campaigns.includes('Sepette %10 indirim'));
  assert.equal(info.image, 'https://demo.example.com/img/p.jpg');
});

test('ürün adı temizleme', () => {
  assert.equal(X.cleanProductName('Amazon.com.tr: Apple iPhone 15 (128 GB) - Siyah'), 'Apple iPhone 15 (128 GB) - Siyah');
  assert.equal(X.cleanProductName('Samsung Galaxy S24 Fiyatı, Yorumları - Trendyol'), 'Samsung Galaxy S24');
  assert.equal(X.buildQuery('iPhone 15 128 GB (Apple Türkiye Garantili)', 'Apple'), 'Apple iPhone 15 128 GB');
});
