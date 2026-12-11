import { test } from 'node:test';
import assert from 'node:assert/strict';
import { parse } from './helpers.mjs';
import * as F from './fixtures/pages.mjs';
import { searchAll, filterAndSort, summarize } from '../extension/src/core/search.js';
import { convert } from '../extension/src/core/currency.js';
import { fillTemplate, activeStores, STORES } from '../extension/src/core/stores.js';

const fx = { base: 'TRY', rates: { TRY: 1, USD: 1 / 50, EUR: 1 / 55 }, source: 'test' };

test('kur çevirisi', () => {
  assert.equal(convert(10, 'USD', fx), 500);
  assert.equal(convert(10, 'TRY', fx), 10);
  assert.equal(convert(10, 'XYZ', fx), null);
});

test('arama adresi şablonları', () => {
  assert.equal(fillTemplate('https://x.com/s?k={q+}', 'iphone 15 çanta'), 'https://x.com/s?k=iphone+15+%C3%A7anta');
  assert.equal(fillTemplate('https://x.com/w/wholesale-{qDash}.html', 'iphone 15'), 'https://x.com/w/wholesale-iphone-15.html');
  assert.equal(fillTemplate('https://x.com/?q={q}', 'a&b'), 'https://x.com/?q=a%26b');
});

test('etkin mağazalar: varsayılanlar, kapatılanlar, özel mağaza, yalnız Türkiye', () => {
  const def = activeStores({});
  assert.ok(def.some((s) => s.id === 'trendyol'));
  assert.ok(!def.some((s) => s.id === 'sahibinden'));
  const custom = activeStores({ storeState: { trendyol: false }, customStores: [{ name: 'Benim', search: 'https://www.benim.com/ara?q={q}', currency: 'TRY', country: 'TR' }] });
  assert.ok(!custom.some((s) => s.id === 'trendyol'));
  assert.equal(custom[custom.length - 1].domain, 'benim.com');
  assert.ok(activeStores({ includeForeign: false }).every((s) => s.country === 'TR'));
  assert.equal(new Set(STORES.map((s) => s.id)).size, STORES.length, 'mağaza kimlikleri benzersiz');
});

test('searchAll: API, HTML, engel ve derin tarama akışı; sıralama ve özet', async () => {
  const stores = [
    { id: 'ty', name: 'Trendyol', country: 'TR', currency: 'TRY', kind: 'market', search: 'https://www.trendyol.com/sr?q={q}', api: { url: 'https://api.trendyol.test/sr?q={q}' }, urlBase: 'https://www.trendyol.com', imageBase: 'https://cdn.dsmcdn.com' },
    { id: 'hb', name: 'Hepsiburada', country: 'TR', currency: 'TRY', kind: 'market', search: 'https://www.hepsiburada.com/ara?q={q}' },
    { id: 'amz', name: 'Amazon.com', country: 'US', currency: 'USD', kind: 'market', search: 'https://www.amazon.com/s?k={q+}', parser: 'amazon' },
    { id: 'cf', name: 'Korumalı', country: 'TR', currency: 'TRY', kind: 'retail', search: 'https://korumali.test/?q={q}' },
    { id: 'bos', name: 'Boş', country: 'TR', currency: 'TRY', kind: 'retail', search: 'https://bos.test/?q={q}', deep: false },
    { id: 'eb', name: 'eBay', country: 'US', currency: 'USD', kind: 'market', search: 'https://www.ebay.com/sch/i.html?_nkw={q+}', parser: 'ebay' },
  ];
  const fetchText = async (url) => {
    if (url.includes('api.trendyol.test')) return { ok: true, status: 200, url, text: F.trendyolApi() };
    if (url.includes('hepsiburada')) return { ok: true, status: 200, url, text: F.domCardsPage() };
    if (url.includes('amazon.com')) return { ok: true, status: 200, url, text: F.amazonPage('$549.00').replace('56.999,00 TL', '$599.00').replace('59.999,00 TL', '$649.00') };
    if (url.includes('ebay.com')) return { ok: true, status: 200, url, text: F.ebayPage() };
    if (url.includes('korumali')) return { ok: false, status: 403, url, text: F.cloudflarePage() };
    return { ok: true, status: 200, url, text: '<html><body>Sonuç bulunamadı</body></html>' };
  };
  let deepCalls = 0;
  const scrapeInTab = async (url, opts) => {
    deepCalls++;
    const r = globalThis.IA.extract.extractListings(parse(F.jsonLdPage()), url, opts);
    return { listings: r.listings, strategy: 'tab-' + r.strategy };
  };
  const seen = {};
  const { items, states } = await searchAll({
    query: 'iphone 15 128 gb', stores, fx, deps: { fetchText, parseHTML: parse, scrapeInTab },
    settings: { concurrency: 3, deepScan: true, timeoutMs: 1000, maxPerStore: 40, foreignExtraPct: 0 },
    onStore: (id, st) => { seen[id] = st.status; },
  });
  assert.equal(states.ty.status, 'done');
  assert.equal(states.ty.strategy, 'api');
  assert.equal(states.hb.strategy, 'dom');
  assert.equal(states.amz.strategy, 'site');
  assert.equal(states.cf.status, 'done', 'engellenen site derin taramayla okunur');
  assert.equal(states.cf.strategy, 'tab-jsonld');
  assert.equal(states.bos.status, 'empty');
  assert.equal(deepCalls, 1);

  const usedEbayLike = items.filter((i) => i.tags.some((t) => /Pre-Owned/.test(t)));
  assert.ok(usedEbayLike.length > 0 && usedEbayLike.every((i) => i.used), 'eBay "Pre-Owned" ikinci el sayılır');
  const amz = items.find((i) => i.storeId === 'amz' && /128/.test(i.title));
  assert.equal(amz.priceBase, 549 * 50);
  assert.equal(amz.foreign, true);

  const list = filterAndSort(items, { minScore: 0.8, hideAccessories: true, sort: 'price' });
  assert.ok(list.length >= 4);
  for (let i = 1; i < list.length; i++) assert.ok(list[i - 1].totalBase <= list[i].totalBase);
  assert.ok(list.every((i) => !i.accessory));
  assert.ok(!list.some((i) => /Kılıf|Lens Koruyucu/.test(i.title)));
  assert.equal(filterAndSort(items, { minScore: 0.8, scope: 'foreign' }).every((i) => i.foreign), true);

  const s = summarize(items);
  // test kurunda 549 $ = 27.450 ₺, yani genel en ucuz yurt dışı; Türkiye'de en ucuz Hepsiburada
  assert.equal(s.best.storeId, 'amz', 'daha ucuz ama ikinci el eBay ilanı "en ucuz" sayılmaz');
  assert.equal(s.bestTR.storeName, 'Hepsiburada');
  assert.equal(s.bestTR.price, 51299);
  assert.equal(s.bestForeign.storeId, 'amz');
});

test('yurt dışı ek maliyet yüzdesi toplam fiyata eklenir', async () => {
  const stores = [{ id: 'amz', name: 'Amazon.com', country: 'US', currency: 'USD', kind: 'market', search: 'https://www.amazon.com/s?k={q+}', parser: 'amazon' }];
  const fetchText = async (url) => ({ ok: true, status: 200, url, text: F.amazonPage('$500.00') });
  const { items } = await searchAll({ query: 'iphone 15', stores, fx, deps: { fetchText, parseHTML: parse }, settings: { concurrency: 1, foreignExtraPct: 30 } });
  assert.equal(items[0].priceBase, 25000);
  assert.equal(items[0].totalBase, 32500);
});
