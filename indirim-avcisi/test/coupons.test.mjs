import { test } from 'node:test';
import assert from 'node:assert/strict';
import { parse, fixture } from './helpers.mjs';
import * as F from './fixtures/pages.mjs';
import * as C from '../extension/src/core/coupons.js';

test('metinden kod çıkarma (TR ve EN kalıplar, indirim ve son tarih)', () => {
  const r = C.extractCodes('Trendyol indirim kodu: YILBASI25 ile sepette %25 indirim! Son gün 31.12.2026');
  assert.equal(r.length, 1);
  assert.equal(r[0].code, 'YILBASI25');
  assert.equal(r[0].discount, '%25 indirim');
  assert.equal(r[0].expiry, '31.12.2026');
  assert.deepEqual(C.extractCodes('Hepsiburada KASIM150 koduyla 150 TL indirim kazanın.').map((c) => c.code), ['KASIM150']);
  assert.deepEqual(C.extractCodes('apply promo code F3Y6NPHS at checkout = $10.99').map((c) => c.code), ['F3Y6NPHS']);
  assert.deepEqual(C.extractCodes('Get 20% off with coupon code SAVE20NOW valid until Dec 31, 2026').map((c) => c.code), ['SAVE20NOW']);
});

test('kod sanılabilecek sözcükler elenir', () => {
  assert.deepEqual(C.extractCodes('Use code Earn rewards. CODE See details SAVE WITH CODE'), []);
  assert.deepEqual(C.extractCodes('Kupon kodu gerekmez, sepette otomatik uygulanır.'), []);
  assert.deepEqual(C.extractCodes('Trendyol kodu TRENDYOL ile', new Set(['TRENDYOL'])), []);
  assert.equal(C.isLikelyCode('2026'), false);
  assert.equal(C.isLikelyCode('128GB'), false);
  assert.equal(C.isLikelyCode('BLACK25'), true);
});

test('kupon sitesi sayfasından öznitelik ve sınıf ile kod okunur', () => {
  const r = C.extractCodesFromDoc(parse(F.couponSitePage()));
  const codes = r.map((c) => c.code);
  assert.ok(codes.includes('YILBASI25'));
  assert.ok(codes.includes('SEPET200'));
  assert.equal(r.find((c) => c.code === 'YILBASI25').strength, 'attr');
});

test('indirim tutarı doğru ifadeden seçilir, fiyat parçası indirim sanılmaz', () => {
  assert.equal(C.pickDiscount('iPhone 15 128 GB 49.999 TL, kupon kodu IPH15FIRSAT ile ekstra 1.000 TL indirim.'), '1.000 TL indirim');
  assert.equal(C.pickDiscount('Fiyat 49.999 TL'), '49.999 TL');
  assert.equal(C.pickDiscount('Use code SAVE20 for 20% off'), '20% off');
  const codes = C.extractCodes('Trendyol indirim kodu: YILBASI25 ile sepette %25 indirim. Ayrıca KASIM150 koduyla 150 TL indirim.');
  const by = Object.fromEntries(codes.map((c) => [c.code, c]));
  assert.equal(by.YILBASI25.discount, '%25 indirim');
  assert.equal(by.KASIM150.discount, '150 TL indirim');
});

test('kupon kartının bağlamı yalnızca o kartı kapsar', () => {
  const codes = C.extractCodesFromDoc(parse(F.couponSitePage()));
  const sepet = codes.find((c) => c.code === 'SEPET200');
  assert.equal(sepet.discount, '200 TL indirim');
  assert.ok(!/%25/.test(sepet.context), sepet.context);
  assert.match(codes.find((c) => c.code === 'YILBASI25').context, /indirim Kodu göster/);
});

test('Bing sonuç sayfası (gerçek kesit) ayrıştırılır', () => {
  const r = C.parseBing(parse(fixture('bing-web.html')));
  assert.ok(r.length >= 8);
  assert.equal(r[0].url, 'https://www.retailmenot.com/view/amazon.com');
  assert.ok(r[0].snippet.length > 20);
});

test('Slickdeals RSS (gerçek kesit) ayrıştırılır ve koddan haberdar olunur', () => {
  const items = C.parseSlickdealsRss(fixture('slickdeals.xml'));
  assert.equal(items.length, 4);
  assert.match(items[0].title, /AirPods Pro 3/);
  const codes = items.flatMap((i) => C.extractCodes(i.text).map((c) => c.code));
  assert.ok(codes.includes('F3Y6NPHS'));
});

test('findDeals: arama + sayfa + Reddit birleşir, kaynak sayısına göre güven', async () => {
  const routes = [
    [/bing\.com\/search/, () => F.bingCouponPage()],
    [/kuponornek\.com/, () => F.couponSitePage()],
    [/forum\.donanimhaber/, () => '<html><body><p>Kupon kodu IPH15FIRSAT ile 1.000 TL indirim</p></body></html>'],
    [/reddit\.com\/search\.json/, () => F.redditJson()],
    [/slickdeals/, () => '<rss></rss>'],
  ];
  const fetchText = async (url) => {
    const hit = routes.find(([re]) => re.test(url));
    return hit ? { ok: true, status: 200, url, text: hit[1]() } : { ok: false, status: 404, url, text: '' };
  };
  const stores = [{ id: 'trendyol', name: 'Trendyol', domain: 'trendyol.com', country: 'TR', kind: 'market' }];
  const snap = await C.findDeals({ query: 'iphone 15 128 gb', stores, settings: { includeForeign: true, coupons: {}, maxCouponQueries: 4, timeoutMs: 1000 }, deps: { fetchText, parseHTML: parse } });
  const y = snap.codes.find((c) => c.code === 'YILBASI25');
  assert.ok(y, 'YILBASI25 bulunmalı');
  assert.equal(y.storeName, 'Trendyol');
  assert.equal(y.strength, 'attr', 'kupon sitesi sayfasında data-code ile doğrulandı');
  const snippetOnly = snap.codes.find((c) => c.code === 'KASIM150');
  assert.ok(snippetOnly && y.confidence > snippetOnly.confidence, 'sayfada doğrulanan kodun güveni daha yüksek');
  assert.ok(snap.codes.some((c) => c.code === 'SAVE50NOW'), 'Reddit gönderisindeki kod');
  assert.ok(snap.campaigns.some((c) => c.kind === 'official' && /trendyol\.com/.test(c.url)));
  assert.ok(snap.campaigns.some((c) => c.kind === 'deal' && c.source === 'Reddit'));
  assert.ok(snap.couponSites.some((s) => s.host === 'kuponornek.com'));
  // aynı kod farklı sorgularda görünse de tek kart olur
  const codes = snap.codes.map((c) => c.code.toUpperCase());
  assert.equal(new Set(codes).size, codes.length);
  // en güvenilir kod en üstte
  assert.ok(snap.codes[0].confidence >= snap.codes[snap.codes.length - 1].confidence);
});
