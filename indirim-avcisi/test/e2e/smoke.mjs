// Uçtan uca test: eklentiyi gerçek Chromium'a yükler, mağaza yanıtlarını sahte örneklerle
// karşılar ve sonuç sayfası, ürün tespiti, açılır pencere ve kupon uygulamayı dener.
import { createRequire } from 'node:module';
import { readFileSync, mkdtempSync, mkdirSync } from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import assert from 'node:assert/strict';
import * as F from '../fixtures/pages.mjs';

const require = createRequire(import.meta.url);
const { chromium } = require('playwright');
const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '..', '..');
const ext = path.join(root, 'extension');
const shots = process.env.SHOTS || path.join(root, 'dist', 'screenshots');
mkdirSync(shots, { recursive: true });
const fx = (n) => readFileSync(path.join(root, 'test', 'fixtures', n), 'utf8');
const PNG = Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=', 'base64');

const html = (body, status = 200) => ({ status, contentType: 'text/html; charset=utf-8', body });
const json = (body) => ({ status: 200, contentType: 'application/json', body });

function respond(url, type) {
  const u = new URL(url);
  const h = u.hostname;
  if (type === 'image') return { status: 200, contentType: 'image/png', body: PNG };
  if (h === 'open.er-api.com') return json(JSON.stringify({ result: 'success', base_code: 'TRY', rates: { TRY: 1, USD: 1 / 51.2, EUR: 1 / 55.4, GBP: 1 / 66.3 } }));
  if (h === 'public.trendyol.com') return json(F.trendyolApi());
  if (h.endsWith('hepsiburada.com')) return html(F.domCardsPage());
  if (h.endsWith('amazon.com.tr')) return html(F.amazonPage());
  if (h.endsWith('n11.com')) return html(F.windowStatePage());
  if (h.endsWith('teknosa.com')) return html(F.jsonLdPage());
  if (h.endsWith('cimri.com')) return html(F.nextDataPage());
  if (h === 'korumali-magaza.test') {
    // Doğrudan istek engellenir; gerçek sekmede (derin tarama) açılınca içerik gelir
    if (type === 'document') return html(F.jsonLdPage().replace(/www\.teknosa\.com/g, 'korumali-magaza.test').replace('53999.00', '50749.00').replace('Apple iPhone 15 128GB Siyah', 'Apple iPhone 15 128 GB Gece Yarısı'));
    return html(F.cloudflarePage(), 403);
  }
  if (h === 'www.bing.com' && u.pathname.startsWith('/shop')) return html(fx('bing-shopping.html').replace(/[Aa]irpods [Pp]ro 3/g, 'iPhone 15 128GB').replace(/\$199\.99/, '$579.99').replace(/\$2(\d\d)\.\d\d/g, '$6$1.00').replace('$229', '$629'));
  if (h === 'www.bing.com') return html(F.bingCouponPage());
  if (h.endsWith('amazon.com')) return html(F.amazonPage('$549.00').replace('56.999,00 TL', '$599.00').replace('59.999,00 TL', '$649.00'));
  if (h.endsWith('amazon.de')) return html(F.amazonPage('579,00 €').replace('56.999,00 TL', '629,00 €').replace('59.999,00 TL', '689,00 €'));
  if (h.endsWith('ebay.com')) return html(F.ebayPage());
  if (h === 'slickdeals.net') return { status: 200, contentType: 'application/rss+xml', body: '<rss><channel></channel></rss>' };
  if (h === 'www.reddit.com') return json(F.redditJson());
  if (h === 'www.kuponornek.com') return html(F.couponSitePage());
  if (h === 'forum.donanimhaber.com') return html('<html><body><p>Kupon kodu IPH15FIRSAT ile 1.000 TL indirim</p></body></html>');
  if (h === 'demo-magaza.test' && u.pathname.startsWith('/sepet')) return html(F.checkoutPage());
  if (h === 'demo-magaza.test') return html(F.productPage());
  return html('<html><body>Sonuç yok</body></html>', 404);
}

const userDir = mkdtempSync(path.join(os.tmpdir(), 'ia-e2e-'));
const context = await chromium.launchPersistentContext(userDir, {
  channel: 'chromium',
  headless: true,
  viewport: { width: 1360, height: 900 },
  deviceScaleFactor: 2,
  locale: 'tr-TR',
  // Dış ağa hiç çıkılmasın: yönlendirilmeyen her istek başarısız olur
  proxy: { server: 'http://127.0.0.1:9' },
  args: [`--disable-extensions-except=${ext}`, `--load-extension=${ext}`, '--host-resolver-rules=MAP * ~NOTFOUND'],
});
const requests = [];
const leaked = [];
context.on('requestfailed', (r) => { if (!/^chrome/.test(r.url())) leaked.push(r.url() + ' ' + (r.failure() || {}).errorText); });
await context.route(/^https?:\/\//, async (route) => {
  const req = route.request();
  requests.push(req.url());
  await route.fulfill(respond(req.url(), req.resourceType()));
});

let [sw] = context.serviceWorkers();
if (!sw) sw = await context.waitForEvent('serviceworker');
const id = new URL(sw.url()).host;
console.log('eklenti kimliği', id);

const errors = [];
const watch = (p, name) => {
  p.on('pageerror', (e) => errors.push(name + ': ' + e.message));
  p.on('console', (m) => { if (m.type() === 'error' && !/Failed to load resource/.test(m.text())) errors.push(name + ' console: ' + m.text()); });
};

// Kurulumda açılan hoş geldin sayfası
await new Promise((r) => setTimeout(r, 1500));
for (const p of context.pages()) if (p.url().includes('options.html')) { watch(p, 'options'); await p.screenshot({ path: path.join(shots, '4-ayarlar.png'), fullPage: false }); }

// Ayarlar: test edilen mağazalar dışındakileri kapat
const setup = await context.newPage();
await setup.goto(`chrome-extension://${id}/src/ui/options.html`);
await setup.evaluate(async () => {
  const off = ['ciceksepeti', 'pazarama', 'pttavm', 'mediamarkt', 'vatan', 'aliexpress', 'idealo', 'akakce'];
  const { settings = {} } = await chrome.storage.local.get('settings');
  settings.storeState = Object.fromEntries(off.map((k) => [k, false]));
  settings.storeState.teknosa = true;
  // Doğrudan isteği engelleyen sahte mağaza: derin tarama (gerçek sekme) yolunu dener
  settings.customStores = [{ name: 'Korumalı Mağaza', search: 'https://korumali-magaza.test/ara?q={q}', currency: 'TRY', country: 'TR', enabled: true }];
  await chrome.storage.local.set({ settings });
});

// ---------------------------------------------------------------- 1) sonuç sayfası
const page = await context.newPage();
watch(page, 'results');
const t0 = Date.now();
await page.goto(`chrome-extension://${id}/src/ui/results.html?q=${encodeURIComponent('iPhone 15 128 GB')}`);
await page.waitForFunction(() => document.querySelector('#pg-title')?.textContent === 'Tarama tamamlandı', null, { timeout: 90000 });
console.log('tarama süresi', Date.now() - t0, 'ms');

const rows = await page.$$eval('#results tbody tr', (trs) => trs.map((tr) => ({
  store: tr.querySelector('.store-cell .nm')?.textContent,
  price: tr.querySelector('.price-main')?.textContent,
  title: tr.querySelector('.ti')?.textContent,
})));
console.log('satır sayısı', rows.length);
console.table(rows.slice(0, 12));
assert.ok(rows.length >= 8, 'en az 8 sonuç');
assert.ok(!rows.some((r) => /Kılıf|Lens Koruyucu/.test(r.title)), 'aksesuarlar gizli');
const nums = await page.$$eval('#results tbody tr', (trs) => trs.map((tr) => tr.querySelector('.price-main').textContent.replace(/[^\d,]/g, '').replace(',', '.')).map(Number));
for (let i = 1; i < nums.length; i++) assert.ok(nums[i - 1] <= nums[i], 'fiyata göre artan sıra');
const chips = await page.$$eval('.schip', (c) => c.map((x) => x.className.replace('schip ', '') + ':' + x.textContent));
console.log('mağaza durumları', chips.join(' | '));
assert.equal(requests.filter((u) => u.includes('korumali-magaza')).length, 2, 'önce doğrudan istek, sonra gerçek sekme');
assert.ok(chips.some((c) => /^done:.*Korumalı Mağaza/.test(c)), 'engelleyen mağaza derin taramayla okunmalı');
const trophy = await page.$eval('#results tbody tr.best', (tr) => ({ store: tr.querySelector('.store-cell .nm').textContent, rank: tr.querySelector('.c-rank').textContent }));
assert.equal(trophy.rank, '🏆');
assert.ok(trophy.store.includes((await page.textContent('#st-best .sub')).split(' · ')[0].trim()), 'kupa en ucuz kartındaki teklifte olmalı');
assert.ok(await page.$eval('#results tbody tr:first-child', (tr) => /İkinci el/.test(tr.textContent)), 'ikinci el ilan işaretlenmeli');
const best = await page.textContent('#st-best .val');
console.log('en ucuz kartı', best, '|', await page.textContent('#st-best .sub'));
await page.screenshot({ path: path.join(shots, '1-fiyatlar.png'), fullPage: false });

await page.click('#tabs button[data-tab="codes"]');
await page.waitForSelector('.code-card');
const codes = await page.$$eval('.code-card .code', (c) => c.map((x) => x.textContent));
console.log('kodlar', codes);
assert.ok(codes.includes('YILBASI25'));
await page.screenshot({ path: path.join(shots, '2-kodlar.png'), fullPage: false });

await page.click('#tabs button[data-tab="campaigns"]');
const camps = await page.$$eval('#campaigns .item .t', (c) => c.map((x) => x.textContent));
console.log('kampanyalar', camps.length, camps.slice(0, 6));
assert.ok(camps.length >= 3);
await page.screenshot({ path: path.join(shots, '3-kampanyalar.png'), fullPage: false });

// ---------------------------------------------------------------- 2) ürün sayfası tespiti + açılır pencere
const prod = await context.newPage();
watch(prod, 'product');
await prod.goto('https://demo-magaza.test/urun/apple-iphone-15-128-gb-siyah-p-1');
await prod.waitForTimeout(800);
const prodTabId = await sw.evaluate(async () => (await chrome.tabs.query({ url: 'https://demo-magaza.test/*' }))[0].id);
const badge = await sw.evaluate(async (tabId) => chrome.action.getBadgeText({ tabId }), prodTabId);
console.log('rozet', JSON.stringify(badge));
assert.equal(badge, '₺');

const popup = await context.newPage();
watch(popup, 'popup');
await popup.setViewportSize({ width: 404, height: 640 });
await popup.goto(`chrome-extension://${id}/src/ui/popup.html?tab=${prodTabId}`);
await popup.waitForSelector('#product:not(.hidden)');
await popup.waitForFunction(() => /kod bulundu|bulunamadı/.test(document.querySelector('#s-status')?.textContent || ''), null, { timeout: 30000 });
console.log('popup ürün', await popup.textContent('#p-name'), await popup.textContent('#p-price'));
await popup.screenshot({ path: path.join(shots, '5-acilir-pencere.png') });

// ---------------------------------------------------------------- 3) kupon uygulama (sipariş düğmesine dokunmadan)
const cart = await context.newPage();
watch(cart, 'cart');
await cart.goto('https://demo-magaza.test/sepet');
await cart.waitForTimeout(500);
const cartTabId = await sw.evaluate(async () => (await chrome.tabs.query({ url: 'https://demo-magaza.test/sepet*' }))[0].id);
const applyRes = await sw.evaluate(async (tabId) => chrome.tabs.sendMessage(tabId, { type: 'ia:applyCoupon', code: 'YILBASI25' }), cartTabId);
console.log('kupon uygulama', applyRes);
assert.equal(applyRes.applied, true);
assert.equal(await cart.textContent('#total'), '750,00 TL');
assert.equal(await cart.evaluate(() => document.body.dataset.ordered || ''), '', 'sipariş gönderilmemeli');
const bad = await sw.evaluate(async (tabId) => chrome.tabs.sendMessage(tabId, { type: 'ia:applyCoupon', code: 'YANLIS99' }), cartTabId);
console.log('geçersiz kod', bad);
assert.equal(bad.applied, false);

console.log('sayfa hataları', errors.length ? errors : 'yok');
assert.equal(errors.length, 0);
await context.close();
console.log('yönlendirilmemiş (engellenen) istek sayısı', leaked.length, leaked.slice(0, 5));
console.log('UÇTAN UCA TEST BAŞARILI');
