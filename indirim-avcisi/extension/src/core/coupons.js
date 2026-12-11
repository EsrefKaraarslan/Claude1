// İndirim Avcısı — indirim kodu, kupon ve kampanya tarayıcı.
//
// Kaynaklar:
//   • Arama motorları (Bing, yedek DuckDuckGo): "<mağaza> indirim kodu <ay yıl>", "<ürün> kampanya" vb.
//   • Bulunan kupon sitesi / forum sayfaları (kodlar sayfa metninden ve data-code gibi özniteliklerden okunur)
//   • Slickdeals RSS (ABD fırsatları ve promosyon kodları)
//   • Reddit araması (r/deals, r/buildapcsales vb.)
// Her kod kaç farklı kaynakta görüldüğüne göre güven puanı alır.

import { limiter } from './fetcher.js';
import { scoreTitle } from './relevance.js';

const U = () => globalThis.IA.util;
const P = () => globalThis.IA.price;

const AYLAR = ['Ocak', 'Şubat', 'Mart', 'Nisan', 'Mayıs', 'Haziran', 'Temmuz', 'Ağustos', 'Eylül', 'Ekim', 'Kasım', 'Aralık'];
const MONTHS = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];

// ------------------------------------------------------------------ kod çıkarma
const STOP_CODES = new Set(('KOD KODU KODUN KODUNU KODLARI CODE CODES KUPON KUPONU COUPON COUPONS PROMO PROMOS PROMOSYON INDIRIM KAMPANYA SEPET SEPETTE ' +
  'HERE THIS THAT WITH FROM YOUR SAVE FREE SHIPPING ORDER ORDERS DEAL DEALS SALE TODAY VALID EXPIRED VERIFIED CHECKOUT APPLY APPLIED ' +
  'WORKS WORKED USED NEEDED REQUIRED NONE NULL UNDEFINED TRUE FALSE YOK GEREKMEZ GEREKLI GIRIN KULLAN KULLANIN HTTP HTTPS ONLINE ' +
  'DETAILS DETAYLAR SHOW REVEAL COPY KOPYALA GOSTER GET OFFER OFFERS EXCLUSIVE AMAZON TRENDYOL HEPSIBURADA EBAY ALIEXPRESS TEMU ' +
  'BLACK FRIDAY CYBER MONDAY PRIME BONUS WORLD MAXIMUM AXESS PARAF TURKIYE TURKEY ISTANBUL ANKARA STORE STORES SHOP NOW BUY ' +
  'LIMITED NEW ONLY ALL OFF UPTO AVAILABLE SIGNUP SIGN LOGIN REGISTER EMAIL MEMBER MEMBERS STUDENT REFERRAL SITEWIDE ENTIRE').split(/\s+/));

const KW_BEFORE = /(?:indirim\s*kodu?|kupon\s*kodu?|promosyon\s*kodu?|kampanya\s*kodu?|hediye\s*kodu?|kodu?|kodunu|kupon|promo\s*code|coupon\s*code|discount\s*code|voucher\s*code|promo|coupon|code|voucher)\s*(?:[:：=\-–—]|olarak|ile|is|ise)?\s*["“”'‘’«(\[]?\s*([A-Za-z0-9][A-Za-z0-9_-]{3,24})/gi;
const KW_AFTER = /(?:^|[\s"“'‘(])([A-Z0-9][A-Z0-9_-]{3,24})["”'’)]?\s+(?:[Kk]odu(?:yla|nu|nla|yla)?|[Kk]odunu|[Kk]uponu(?:yla|nu)?|[Kk]oduyla|[Cc]ode)\b/g;
// Sayılar başka bir sayının parçası olamaz ("49.999 TL" içinden "999 TL" çıkmasın)
const AMOUNT = String.raw`(?<![\d.,])(?:\d{1,3}(?:[.,]\d{3})+|\d{1,6})(?:[.,]\d{1,2})?`;
const DISCOUNT_RE = new RegExp(String.raw`(?:%\s?\d{1,2}(?!\d)|(?<![\d.,])\d{1,2}\s?%)(?:\s*(?:indirim|off|discount|daha ucuz))?|(?:${AMOUNT}\s?(?:TL|₺)(?![A-Za-zçğıöşü])|[$€£]\s?${AMOUNT})(?:\s*(?:indirim|off|discount|kupon|değerinde))?`, 'i');
const DISCOUNT_G = new RegExp(DISCOUNT_RE.source, 'gi');
const DISCOUNT_KW = /indirim|off|discount|daha ucuz|kupon|değerinde/i;

/**
 * Metindeki indirim ifadelerinden en uygununu seçer: "indirim/off" sözcüğüyle gelen
 * ve koda (pos) yakın olan tercih edilir; çıplak fiyatlar ancak başka yoksa seçilir.
 */
export function pickDiscount(text, pos = -1) {
  if (!text) return null;
  let best = null;
  for (const m of text.matchAll(DISCOUNT_G)) {
    let score = DISCOUNT_KW.test(m[0]) ? 3 : /%/.test(m[0]) ? 2 : 0;
    if (pos >= 0) score -= Math.min(2.5, Math.abs(m.index - pos) / 50);
    if (!best || score > best.score) best = { text: m[0], score };
  }
  return best ? U().cleanText(best.text) : null;
}
const EXPIRY_RE = /(?:son\s*(?:gün|tarih)|geçerlilik(?:\s*tarihi)?|bitiş(?:\s*tarihi)?|expires?|expiry|valid\s*(?:until|through|thru)|ends?)\s*:?\s*([0-3]?\d[./-][01]?\d[./-](?:20)?\d{2}|[0-3]?\d\s+[A-Za-zçğıöşüÇĞİÖŞÜ]+(?:\s+20\d{2})?|[A-Za-z]+\s+[0-3]?\d(?:,\s*20\d{2})?)/i;

export function isLikelyCode(code, blockWords) {
  if (!code) return false;
  const c = code.replace(/[-_]+$/, '');
  if (c.length < 4 || c.length > 25) return false;
  if (/^\d+$/.test(c)) return false;
  const hasDigit = /\d/.test(c);
  const hasLetter = /[A-Za-z]/.test(c);
  if (!hasLetter) return false;
  if (!hasDigit && (c !== c.toUpperCase() || c.length < 5)) return false;
  const up = c.toUpperCase();
  if (STOP_CODES.has(up)) return false;
  if (blockWords && blockWords.has(up)) return false;
  if (/^(HTTP|WWW)/.test(up)) return false;
  if (/^\d+(TL|USD|EUR|GBP|GB|TB|MB|MAH|W|HZ|ML|KG|GR|CM|MM|X|K|M|ST|ND|RD|TH|PCS|ADET)$/.test(up)) return false;
  if (/^(19|20)\d{2}$/.test(up)) return false;
  if (/^[A-F0-9]{20,}$/.test(up)) return false; // izleme kimlikleri
  if (/^(UTF|ISO|HTML|JSON|UTM|GTM|UA)\d*/.test(up)) return false;
  return true;
}

function around(text, idx, len, span) {
  const s = Math.max(0, idx - span);
  const e = Math.min(text.length, idx + len + span);
  return text.slice(s, e);
}

function sentenceAround(text, idx, len) {
  const win = around(text, idx, len, 140);
  const rel = idx - Math.max(0, idx - 140);
  let s = win.lastIndexOf('. ', rel);
  s = s < 0 ? 0 : s + 2;
  let e = win.indexOf('. ', rel + len);
  e = e < 0 ? win.length : e + 1;
  return U().cleanText(win.slice(s, e), 180);
}

/**
 * Metinden indirim kodlarını çıkarır.
 * @returns {{code:string, discount:string|null, expiry:string|null, context:string, strength:'pattern'|'attr'}[]}
 */
export function extractCodes(text, blockWords) {
  const out = [];
  if (!text) return out;
  const seen = new Set();
  const push = (code, idx) => {
    code = code.replace(/[-_.]+$/, '');
    if (!isLikelyCode(code, blockWords)) return;
    const key = code.toUpperCase();
    if (seen.has(key)) return;
    seen.add(key);
    const win = around(text, idx, code.length, 120);
    const sentence = sentenceAround(text, idx, code.length);
    const x = win.match(EXPIRY_RE);
    // Önce kodun geçtiği cümle, yoksa çevresindeki pencere
    const discount = pickDiscount(sentence, sentence.indexOf(code)) || pickDiscount(win, win.indexOf(code));
    out.push({ code, discount, expiry: x ? U().cleanText(x[1]) : null, context: sentence, strength: 'pattern' });
  };
  let m;
  const re1 = new RegExp(KW_BEFORE.source, 'gi');
  while ((m = re1.exec(text))) push(m[1], m.index + m[0].length - m[1].length);
  const re2 = new RegExp(KW_AFTER.source, 'g');
  while ((m = re2.exec(text))) push(m[1], m.index + m[0].indexOf(m[1]));
  return out;
}

/** Belgenin görünür metnini (öğeler arasında boşlukla) çıkarır. */
export function docText(doc, max = 400000) {
  const parts = [];
  let len = 0;
  const walk = (node) => {
    if (len > max) return;
    for (const ch of node.childNodes || []) {
      if (ch.nodeType === 3) {
        const t = ch.nodeValue;
        if (t && t.trim()) { parts.push(t.trim()); len += t.length; }
      } else if (ch.nodeType === 1) {
        const tag = ch.tagName;
        if (tag === 'SCRIPT' || tag === 'STYLE' || tag === 'NOSCRIPT' || tag === 'SVG' || tag === 'TEMPLATE') continue;
        walk(ch);
      }
    }
  };
  walk(doc.body || doc);
  return parts.join(' ');
}

const CODE_ATTRS = ['data-code', 'data-clipboard-text', 'data-coupon', 'data-coupon-code', 'data-promo-code', 'data-promocode', 'data-voucher', 'data-copy', 'data-kod', 'data-couponcode'];
const CODE_CLASS_SEL = '[class*="coupon-code" i],[class*="couponcode" i],[class*="coupon__code" i],[class*="promo-code" i],[class*="promocode" i],[class*="kupon-kod" i],[class*="kuponkod" i],[class*="indirim-kod" i],[class*="code-text" i],[class*="voucher-code" i],[data-role="couponCode"]';

/** Sayfadan (kupon sitesi, forum) kodları çıkarır: öznitelikler + metin. */
export function extractCodesFromDoc(doc, blockWords) {
  const out = [];
  const seen = new Set();
  const codeSel = CODE_ATTRS.map((a) => '[' + a + ']').join(',') + ',' + CODE_CLASS_SEL;
  const codeCount = (n) => { try { return n.querySelectorAll(codeSel).length; } catch (e) { return 0; } };
  // Kodun kendi kartını bulur: yukarı çıkarken başka bir kodu da içeren kapsayıcıda durur
  const ctxOf = (el) => {
    let n = el;
    for (let i = 0; i < 4 && n.parentElement; i++) {
      const p = n.parentElement;
      if (p === doc.body || codeCount(p) > 1) break;
      n = p;
      if ((n.textContent || '').length > 60) break;
    }
    return U().cleanText(docText(n, 4000), 300);
  };
  const add = (code, el) => {
    code = String(code || '').trim();
    if (!isLikelyCode(code, blockWords) || seen.has(code.toUpperCase())) return;
    seen.add(code.toUpperCase());
    const ctx = ctxOf(el);
    const x = ctx.match(EXPIRY_RE);
    out.push({ code, discount: pickDiscount(ctx, ctx.indexOf(code)), expiry: x ? x[1] : null, context: U().cleanText(ctx, 180), strength: 'attr' });
  };
  try {
    for (const a of CODE_ATTRS) doc.querySelectorAll('[' + a + ']').forEach((el) => add(el.getAttribute(a), el));
    doc.querySelectorAll(CODE_CLASS_SEL).forEach((el) => { const t = (el.textContent || '').trim(); if (t.length <= 25) add(t, el); });
  } catch (e) { /* seçici desteklenmiyorsa geç */ }
  for (const c of extractCodes(docText(doc), blockWords)) {
    if (!seen.has(c.code.toUpperCase())) { seen.add(c.code.toUpperCase()); out.push(c); }
  }
  return out;
}

// ------------------------------------------------------------------ arama motoru ayrıştırıcıları
export function parseBing(doc) {
  const out = [];
  for (const li of doc.querySelectorAll('li.b_algo')) {
    const a = li.querySelector('h2 a');
    if (!a) continue;
    const url = U().decodeBingUrl(a.getAttribute('href'));
    if (!url || /bing\.com\/(ck|search)/.test(url)) continue;
    const sn = li.querySelector('.b_caption p, .b_lineclamp2, .b_lineclamp3, .b_lineclamp4, .b_algoSlug, .b_caption');
    out.push({ title: U().cleanText(a.textContent, 200), url, snippet: U().cleanText(sn ? sn.textContent : '', 400) });
  }
  return out;
}

export function parseDuckDuckGo(doc) {
  const out = [];
  for (const r of doc.querySelectorAll('.result, .web-result')) {
    const a = r.querySelector('a.result__a, a.result-link');
    if (!a) continue;
    let href = a.getAttribute('href') || '';
    try {
      const u = new URL(href, 'https://duckduckgo.com');
      if (u.searchParams.get('uddg')) href = u.searchParams.get('uddg');
      else href = u.href;
    } catch (e) { continue; }
    if (/duckduckgo\.com\/y\.js|ad_provider/.test(href)) continue; // reklam
    const sn = r.querySelector('.result__snippet, .result-snippet');
    out.push({ title: U().cleanText(a.textContent, 200), url: href, snippet: U().cleanText(sn ? sn.textContent : '', 400) });
  }
  return out;
}

function decodeEntities(s) {
  return String(s || '')
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, '$1')
    .replace(/&#(\d+);/g, (m, d) => String.fromCharCode(+d))
    .replace(/&#x([0-9a-f]+);/gi, (m, h) => String.fromCharCode(parseInt(h, 16)))
    .replace(/&quot;/g, '"').replace(/&apos;|&#039;/g, "'").replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
}

/** Slickdeals arama RSS'i. */
export function parseSlickdealsRss(xml) {
  const out = [];
  const items = String(xml || '').split(/<item>/i).slice(1);
  for (const it of items) {
    const get = (tag) => {
      const m = it.match(new RegExp('<' + tag + '[^>]*>([\\s\\S]*?)</' + tag + '>', 'i'));
      return m ? decodeEntities(m[1]).trim() : '';
    };
    const title = get('title');
    const link = get('link');
    const html = get('content:encoded') || get('description');
    const text = U().cleanText(html.replace(/<[^>]+>/g, ' '));
    const thumbs = (html.match(/Thumb Score:\s*([+-]?\d+)/i) || [])[1];
    out.push({ title: U().cleanText(title, 200), url: link, text, pubDate: get('pubDate'), score: thumbs ? +thumbs : null });
  }
  return out;
}

export function parseRedditJson(json) {
  const out = [];
  const kids = json && json.data && json.data.children;
  if (!Array.isArray(kids)) return out;
  for (const k of kids) {
    const d = k && k.data;
    if (!d || !d.title) continue;
    out.push({
      title: U().cleanText(d.title, 200),
      url: 'https://www.reddit.com' + d.permalink,
      outUrl: d.url_overridden_by_dest || d.url || null,
      text: U().cleanText(d.selftext || '', 600),
      sub: d.subreddit_name_prefixed || ('r/' + d.subreddit),
      created: d.created_utc ? new Date(d.created_utc * 1000).toISOString() : null,
      score: d.score,
    });
  }
  return out;
}

// ------------------------------------------------------------------ sınıflandırma
const COUPON_SITE_RE = /(kupon|coupon|promo|indirim-?kod|indirimkod|voucher|discount-?code|\bkod\b|codes|retailmenot|couponfollow|dealspotr|knoji|wethrift|offers\.com|groupon|joinhoney|rakuten|savings\.com|dealseek|couponbirds|promopro)/i;
const FORUM_RE = /(forum|technopat|donanimhaber|shiftdelete|reddit\.com|slickdeals|hotukdeals|mydealz|dealabs|eksisozluk|kizlarsoruyor|r\/\w+)/i;
const BANK_RE = /(bonus\.com\.tr|maximum\.com\.tr|axess|worldcard|world\.com\.tr|paraf|cardfinans|bankkart|qnb|garanti|isbank|akbank|yapikredi|ziraat|halkbank|vakifbank|denizbank|enpara|teb\.com|kuveytturk|albaraka|sekerbank|fibabanka|odeabank|hsbc|getirfinans|papara|tosla|ininal)/i;
const CAMP_RE = /(indirim|kampanya|fırsat|firsat|kupon|\bkod|%\s?\d|\d\s?%|sepette|black friday|efsane|kasım|yılbaşı|bayram|outlet|\bdeal|\bsale\b|coupon|promo|\boff\b|save|clearance|cashback|taksit|bonus|puan|chip ?para|hediye|ücretsiz kargo|free shipping|lightning|price drop|lowest)/i;

function classify(r, stores) {
  const host = U().hostOf(r.url);
  const hay = host + ' ' + r.url + ' ' + r.title;
  const store = stores.find((s) => s.domain && (host === s.domain || host.endsWith('.' + s.domain)));
  if (store) return { kind: 'official', store };
  if (BANK_RE.test(host)) return { kind: 'bank' };
  if (FORUM_RE.test(hay)) return { kind: 'forum' };
  if (COUPON_SITE_RE.test(hay)) return { kind: 'coupon-site' };
  return { kind: 'web' };
}

function guessStore(text, stores) {
  const n = U().normalize(text);
  for (const s of stores) {
    const sn = U().normalize(s.name).split(' ')[0];
    if (sn.length >= 3 && new RegExp('\\b' + sn + '\\b').test(n)) return s;
    const dn = (s.domain || '').split('.')[0];
    if (dn.length >= 3 && n.includes(dn)) return s;
  }
  return null;
}

// ------------------------------------------------------------------ plan
export function buildPlan(query, stores, settings, now = new Date()) {
  const ay = AYLAR[now.getMonth()] + ' ' + now.getFullYear();
  const month = MONTHS[now.getMonth()] + ' ' + now.getFullYear();
  const plan = [];
  const q = query.trim();
  plan.push({ q: `${q} indirim kodu`, lang: 'tr', purpose: 'code' });
  plan.push({ q: `${q} kampanya indirim`, lang: 'tr', purpose: 'campaign' });
  plan.push({ q: `${q} fırsat forum`, lang: 'tr', purpose: 'campaign' });
  if (settings.includeForeign !== false) {
    plan.push({ q: `${q} deal coupon`, lang: 'en', purpose: 'campaign' });
  }
  const tr = stores.filter((s) => s.country === 'TR' && s.kind !== 'aggregator').slice(0, 5);
  const foreign = settings.includeForeign === false ? [] : stores.filter((s) => s.country !== 'TR' && s.kind !== 'aggregator').slice(0, 3);
  for (const s of tr) plan.push({ q: `${s.name} indirim kodu ${ay}`, lang: 'tr', purpose: 'code', store: s });
  for (const s of tr.slice(0, 2)) plan.push({ q: `${s.name} kredi kartı kampanyası ${ay}`, lang: 'tr', purpose: 'bank', store: s });
  for (const s of foreign) plan.push({ q: `${s.name.replace(/\s*\(.*\)/, '')} promo code ${month}`, lang: 'en', purpose: 'code', store: s });
  return plan.slice(0, settings.maxCouponQueries || 12);
}

/** Yalnızca tek bir site için kupon araması planı (açılır pencerede kullanılır). */
export function sitePlan(store, now = new Date()) {
  const ay = AYLAR[now.getMonth()] + ' ' + now.getFullYear();
  const month = MONTHS[now.getMonth()] + ' ' + now.getFullYear();
  const name = store.name.replace(/\s*\(.*\)/, '');
  if (store.country === 'TR') {
    return [
      { q: `${name} indirim kodu ${ay}`, lang: 'tr', purpose: 'code', store },
      { q: `${name} kupon kodu`, lang: 'tr', purpose: 'code', store },
      { q: `${name} kampanya ${ay}`, lang: 'tr', purpose: 'campaign', store },
    ];
  }
  return [
    { q: `${name} promo code ${month}`, lang: 'en', purpose: 'code', store },
    { q: `${name} coupon code`, lang: 'en', purpose: 'code', store },
    { q: `${name} indirim kodu`, lang: 'tr', purpose: 'code', store },
  ];
}

// ------------------------------------------------------------------ ana akış
async function webSearch(q, lang, deps, settings, signal) {
  const enc = encodeURIComponent(q);
  const engines = [];
  if (!settings.coupons || settings.coupons.bing !== false) {
    engines.push({
      name: 'Bing',
      url: `https://www.bing.com/search?q=${enc}` + (lang === 'tr' ? '&setlang=tr&cc=TR&mkt=tr-TR' : '&setlang=en&cc=US'),
      parse: parseBing,
    });
  }
  if (!settings.coupons || settings.coupons.duckduckgo !== false) {
    engines.push({ name: 'DuckDuckGo', url: `https://html.duckduckgo.com/html/?q=${enc}&kl=${lang === 'tr' ? 'tr-tr' : 'us-en'}`, parse: parseDuckDuckGo });
  }
  for (const e of engines) {
    try {
      const r = await deps.fetchText(e.url, { timeoutMs: settings.timeoutMs || 15000, lang: lang === 'tr' ? 'tr-TR,tr;q=0.9' : 'en-US,en;q=0.9', signal });
      if (!r.ok || !r.text) continue;
      const res = e.parse(deps.parseHTML(r.text));
      if (res.length) return { engine: e.name, results: res };
    } catch (e2) { /* sıradaki motor */ }
  }
  return { engine: null, results: [] };
}

function confidence(c) {
  const n = c.sources.length;
  let v = 0.2 + 0.25 * Math.min(n, 3) + (c.strength === 'attr' ? 0.2 : 0) + (c.discount ? 0.05 : 0);
  return Math.min(1, Math.round(v * 100) / 100);
}

/**
 * @param {object} p
 * @param {string} p.query
 * @param {object[]} p.stores  sonuç veren mağazalar (öncelik sırasıyla)
 * @param {object} p.settings
 * @param {object} p.deps  { fetchText, parseHTML }
 * @param {(snap:object)=>void} [p.onUpdate]
 */
export async function findDeals({ query, stores, settings, deps, onUpdate, signal, plan: planOverride, feeds = true }) {
  const codes = new Map();
  const campaigns = new Map();
  const couponSites = new Map();
  const pages = new Map();
  const log = [];
  const block = new Set();
  for (const s of stores) {
    U().normalize(s.name).split(' ').forEach((w) => w.length >= 4 && block.add(w.toUpperCase()));
    if (s.domain) block.add(s.domain.split('.')[0].toUpperCase());
  }
  U().normalize(query).split(' ').forEach((w) => w.length >= 4 && !/\d/.test(w) && block.add(w.toUpperCase()));

  const snapshot = () => {
    const codeList = [...codes.values()].map((c) => ({ ...c, confidence: confidence(c) }))
      .sort((a, b) => b.confidence - a.confidence || b.sources.length - a.sources.length);
    const order = { official: 0, deal: 1, forum: 2, bank: 3, 'coupon-site': 4, web: 5 };
    const campList = [...campaigns.values()].sort((a, b) => (order[a.kind] ?? 9) - (order[b.kind] ?? 9) || (b.relevance || 0) - (a.relevance || 0));
    return { codes: codeList, campaigns: campList.slice(0, 80), couponSites: [...couponSites.values()].slice(0, 30), log: log.slice() };
  };
  const emit = () => onUpdate && onUpdate(snapshot());

  const addCode = (c, storeName, source) => {
    const key = c.code.toUpperCase();
    let e = codes.get(key);
    if (!e) {
      e = { code: c.code, storeName: storeName || 'Genel', discount: c.discount, expiry: c.expiry, context: c.context, strength: c.strength, sources: [] };
      codes.set(key, e);
    } else if (e.storeName === 'Genel' && storeName) e.storeName = storeName;
    if (!e.discount && c.discount) e.discount = c.discount;
    if (!e.expiry && c.expiry) e.expiry = c.expiry;
    if (c.strength === 'attr') e.strength = 'attr';
    const host = U().hostOf(source.url);
    if (!e.sources.some((s) => U().hostOf(s.url) === host)) e.sources.push(source);
  };

  const addCampaign = (item) => {
    if (!item.url || campaigns.has(item.url)) return;
    campaigns.set(item.url, item);
  };

  const run = limiter(3);
  const plan = planOverride || buildPlan(query, stores, settings);

  const searchTasks = plan.map((p) => run(async () => {
    if (signal && signal.aborted) return;
    const { engine, results } = await webSearch(p.q, p.lang, deps, settings, signal);
    log.push({ q: p.q, engine, count: results.length });
    for (const r of results.slice(0, 10)) {
      const cls = classify(r, stores);
      const text = r.title + ' — ' + r.snippet;
      const store = guessStore(text, stores) || cls.store || p.store;
      const storeName = store ? store.name : null;
      for (const c of extractCodes(text, block)) addCode(c, storeName, { title: r.title, url: r.url, via: engine });
      if (cls.kind === 'coupon-site' && (p.purpose === 'code')) {
        const key = U().hostOf(r.url) + '|' + (storeName || '');
        if (!couponSites.has(key)) couponSites.set(key, { title: r.title, url: r.url, snippet: r.snippet, storeName: storeName || 'Genel', host: U().hostOf(r.url) });
      }
      if ((cls.kind === 'coupon-site' || cls.kind === 'forum') && pages.size < 30 && !pages.has(r.url)) pages.set(r.url, { url: r.url, title: r.title, storeName, kind: cls.kind, purpose: p.purpose });
      const rel = scoreTitle(query, text).score;
      if (CAMP_RE.test(text) && (p.purpose !== 'code' || cls.kind !== 'coupon-site')) {
        if (p.purpose === 'campaign' && rel < 0.45 && cls.kind !== 'official') continue;
        addCampaign({ title: r.title, url: r.url, snippet: r.snippet, kind: p.purpose === 'bank' ? 'bank' : cls.kind, storeName: storeName || null, discount: pickDiscount(text), source: engine, relevance: rel });
      }
    }
    emit();
  }));

  const feedTasks = [];
  if (feeds && settings.includeForeign !== false && (!settings.coupons || settings.coupons.slickdeals !== false)) {
    feedTasks.push(run(async () => {
      try {
        const r = await deps.fetchText(`https://slickdeals.net/newsearch.php?q=${encodeURIComponent(query)}&searcharea=deals&searchin=first&rss=1`, { timeoutMs: settings.timeoutMs, accept: 'application/rss+xml,text/xml', signal });
        const items = parseSlickdealsRss(r.text);
        log.push({ q: 'Slickdeals RSS', engine: 'Slickdeals', count: items.length });
        for (const it of items) {
          const rel = scoreTitle(query, it.title).score;
          if (rel < 0.5) continue;
          const store = guessStore(it.title + ' ' + it.text, stores);
          const atStore = (it.title.match(/@\s?([A-Za-z0-9 .&'-]{2,30})$/) || [])[1];
          const storeName = store ? store.name : atStore ? atStore.trim() : null;
          for (const c of extractCodes(it.text, block)) addCode(c, storeName, { title: it.title, url: it.url, via: 'Slickdeals' });
          const pr = P().findPrices(it.title, 'USD');
          addCampaign({ title: it.title, url: it.url, snippet: it.text.slice(0, 220), kind: 'deal', storeName, discount: pr.length ? pr[pr.length - 1].raw : null, source: 'Slickdeals', date: it.pubDate, relevance: rel, votes: it.score });
        }
        emit();
      } catch (e) { log.push({ q: 'Slickdeals RSS', engine: 'Slickdeals', error: String(e.message || e) }); }
    }));
  }
  if (feeds && (!settings.coupons || settings.coupons.reddit !== false)) {
    feedTasks.push(run(async () => {
      try {
        const q = `${query} (deal OR sale OR coupon OR "promo code" OR indirim)`;
        const r = await deps.fetchText(`https://www.reddit.com/search.json?q=${encodeURIComponent(q)}&sort=new&t=month&limit=25`, { timeoutMs: settings.timeoutMs, accept: 'application/json', signal });
        const posts = parseRedditJson(JSON.parse(r.text));
        log.push({ q: 'Reddit', engine: 'Reddit', count: posts.length });
        for (const p of posts) {
          const rel = scoreTitle(query, p.title).score;
          if (rel < 0.5 || !CAMP_RE.test(p.title + ' ' + p.sub)) continue;
          const store = guessStore(p.title + ' ' + (p.outUrl || ''), stores);
          const storeName = store ? store.name : (p.outUrl ? U().hostOf(p.outUrl) : null);
          for (const c of extractCodes(p.title + ' ' + p.text, block)) addCode(c, storeName, { title: p.title, url: p.url, via: 'Reddit ' + p.sub });
          const pr = P().findPrices(p.title, 'USD');
          addCampaign({ title: p.title, url: p.url, snippet: p.sub + (p.text ? ' — ' + p.text.slice(0, 180) : ''), kind: 'deal', storeName, discount: pr.length ? pr[0].raw : null, source: 'Reddit', date: p.created, relevance: rel, votes: p.score });
        }
        emit();
      } catch (e) { log.push({ q: 'Reddit', engine: 'Reddit', error: String(e.message || e) }); }
    }));
  }

  await Promise.all(searchTasks.concat(feedTasks));

  // Kupon sitesi / forum sayfalarının içine bak
  if (!settings.coupons || settings.coupons.fetchPages !== false) {
    const list = [...pages.values()]
      .sort((a, b) => (a.purpose === 'code' ? 0 : 1) - (b.purpose === 'code' ? 0 : 1))
      .slice(0, 8);
    await Promise.all(list.map((pg) => run(async () => {
      if (signal && signal.aborted) return;
      try {
        const r = await deps.fetchText(pg.url, { timeoutMs: settings.timeoutMs, signal });
        if (!r.ok || globalThis.IA.extract.detectBlock(r.text, r.status)) return;
        const doc = deps.parseHTML(r.text);
        const found = extractCodesFromDoc(doc, block).slice(0, 25);
        for (const c of found) addCode(c, pg.storeName || (guessStore(c.context, stores) || {}).name || null, { title: pg.title, url: pg.url, via: 'sayfa' });
        log.push({ q: pg.url, engine: 'sayfa', count: found.length });
        emit();
      } catch (e) { /* sayfa açılamadı */ }
    })));
  }
  emit();
  return snapshot();
}
