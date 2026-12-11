// İndirim Avcısı — çok mağazalı fiyat araması.
// Her mağaza paralel taranır; sonuçlar geldikçe olay olarak bildirilir.

import { fillTemplate } from './stores.js';
import { scoreTitle, markOutliers } from './relevance.js';
import { convert } from './currency.js';
import { limiter } from './fetcher.js';

let seq = 0;

/**
 * Tek bir mağazayı tarar.
 * @returns {Promise<{status:string, listings:object[], strategy?:string, error?:string, searchUrl:string}>}
 */
export async function searchStore(store, query, deps, opts = {}) {
  const X = globalThis.IA.extract;
  const searchUrl = fillTemplate(store.search, query);
  const extractOpts = { currency: store.currency, parser: store.parser, max: opts.maxPerStore || 40, urlBase: store.urlBase, imageBase: store.imageBase };
  let blocked = false;
  let lastError = null;

  // 1) JSON uç noktası
  if (store.api && store.api.url) {
    try {
      const r = await deps.fetchText(fillTemplate(store.api.url, query), { timeoutMs: opts.timeoutMs, accept: 'application/json', signal: opts.signal });
      if (r.ok && /^\s*[{[]/.test(r.text)) {
        const json = JSON.parse(r.text);
        const res = X.extractListingsFromJson(json, store.urlBase || searchUrl, { ...extractOpts, urlBase: store.urlBase || searchUrl });
        if (res.listings.length) return { status: 'done', listings: res.listings, strategy: 'api', searchUrl };
      }
    } catch (e) { lastError = e; }
  }

  // 2) Arama sayfasının HTML'i
  try {
    const r = await deps.fetchText(searchUrl, { timeoutMs: opts.timeoutMs, signal: opts.signal, lang: store.country === 'TR' ? 'tr-TR,tr;q=0.9,en;q=0.6' : 'en-US,en;q=0.9,tr;q=0.6' });
    blocked = X.detectBlock(r.text, r.status);
    if (!blocked && r.text) {
      if (/^\s*[{[]/.test(r.text)) {
        const res = X.extractListingsFromJson(JSON.parse(r.text), r.url, extractOpts);
        if (res.listings.length) return { status: 'done', listings: res.listings, strategy: res.strategy, searchUrl };
      } else {
        const doc = deps.parseHTML(r.text);
        const res = X.extractListings(doc, r.url || searchUrl, extractOpts);
        if (res.listings.length) return { status: 'done', listings: res.listings, strategy: res.strategy, searchUrl };
      }
    }
    if (!r.ok && !blocked) lastError = new Error('HTTP ' + r.status);
  } catch (e) {
    if (opts.signal && opts.signal.aborted) return { status: 'cancelled', listings: [], searchUrl };
    lastError = e;
  }

  // 3) Derin tarama: gerçek sekmede aç
  if (deps.scrapeInTab && opts.deepScan && store.deep !== false) {
    if (opts.onDeep) opts.onDeep();
    try {
      const r = await deps.scrapeInTab(searchUrl, extractOpts);
      if (r.listings && r.listings.length) return { status: 'done', listings: r.listings, strategy: r.strategy, searchUrl };
      if (r.blocked) blocked = true;
    } catch (e) { lastError = lastError || e; }
  }

  if (blocked) return { status: 'blocked', listings: [], searchUrl, error: 'Site otomatik erişimi engelledi' };
  if (lastError) return { status: 'error', listings: [], searchUrl, error: String(lastError.message || lastError) };
  return { status: 'empty', listings: [], searchUrl };
}

/** Ham ilanı mağaza, kur ve eşleşme bilgisiyle zenginleştirir. */
export function annotate(listing, store, query, fx, settings) {
  const cur = listing.currency || store.currency;
  const priceBase = convert(listing.price, cur, fx);
  const oldBase = listing.oldPrice ? convert(listing.oldPrice, cur, fx) : null;
  const rel = scoreTitle(query, listing.title);
  const foreign = store.country !== 'TR';
  const extra = foreign ? (settings.foreignExtraPct || 0) / 100 : 0;
  const tags = [...(listing.tags || [])];
  const USED_TAG = /ikinci el|2\. el|yenilen|used|refurb|renewed|pre-?owned|open box|kullanılmış|teşhir/i;
  const used = rel.used || tags.some((t) => USED_TAG.test(t) && !/brand new|sıfır|new with/i.test(t));
  if (used && !tags.some((t) => USED_TAG.test(t))) tags.push('İkinci el / yenilenmiş');
  if (listing.outOfStock && !tags.includes('Stokta yok')) tags.push('Stokta yok');
  if (store.note) tags.push(store.note);
  const viaSeller = store.id === 'bingshop' && listing.seller;
  return {
    id: 'r' + ++seq,
    storeId: store.id,
    storeName: viaSeller ? listing.seller : store.name,
    via: viaSeller ? store.name : store.kind === 'aggregator' ? store.name : null,
    seller: viaSeller ? null : listing.seller || null,
    country: store.country,
    kind: store.kind,
    foreign,
    title: listing.title,
    url: listing.url,
    image: listing.image,
    price: listing.price,
    currency: cur,
    oldPrice: listing.oldPrice || null,
    discountPct: listing.oldPrice ? Math.round((1 - listing.price / listing.oldPrice) * 100) : null,
    priceBase,
    oldPriceBase: oldBase,
    totalBase: priceBase != null ? priceBase * (1 + extra) : null,
    baseCurrency: fx.base,
    score: rel.score,
    level: rel.level,
    accessory: rel.accessory,
    used,
    suspicious: false,
    tags: tags.slice(0, 6),
  };
}

/**
 * Tüm mağazalarda arar.
 * @param {object} p
 * @param {string} p.query
 * @param {object[]} p.stores
 * @param {object} p.settings
 * @param {object} p.fx
 * @param {object} p.deps  { fetchText, parseHTML, scrapeInTab? }
 * @param {(storeId:string, state:object)=>void} [p.onStore]
 * @param {(items:object[])=>void} [p.onResults] tüm sonuçların güncel hali
 * @param {AbortSignal} [p.signal]
 */
export async function searchAll({ query, stores, settings, fx, deps, onStore, onResults, signal }) {
  const all = [];
  const run = limiter(settings.concurrency || 6);
  const deepRun = limiter(settings.deepScanConcurrency || 2);
  const states = {};
  const emitStore = (id, st) => { states[id] = { ...(states[id] || {}), ...st }; if (onStore) onStore(id, states[id]); };

  // Derin tarama sınırlı sayıda paralel yürüsün diye scrapeInTab'ı sarmalıyoruz
  const wrappedDeps = { ...deps };
  if (deps.scrapeInTab) wrappedDeps.scrapeInTab = (url, o) => deepRun(() => deps.scrapeInTab(url, o));

  stores.forEach((s) => emitStore(s.id, { status: 'queued', count: 0, searchUrl: fillTemplate(s.search, query) }));

  await Promise.all(stores.map((store) => run(async () => {
    if (signal && signal.aborted) { emitStore(store.id, { status: 'cancelled' }); return; }
    emitStore(store.id, { status: 'running' });
    const t0 = Date.now();
    let res;
    try {
      res = await searchStore(store, query, wrappedDeps, {
        timeoutMs: settings.timeoutMs,
        maxPerStore: settings.maxPerStore,
        deepScan: settings.deepScan,
        signal,
        onDeep: () => emitStore(store.id, { status: 'deep' }),
      });
    } catch (e) {
      res = { status: 'error', listings: [], error: String(e && e.message || e) };
    }
    const items = res.listings.map((l) => annotate(l, store, query, fx, settings));
    all.push(...items);
    markOutliers(all);
    emitStore(store.id, { status: res.status, count: items.length, strategy: res.strategy, error: res.error, ms: Date.now() - t0 });
    if (onResults) onResults(all.slice());
  })));
  return { items: all, states };
}

/** Görünür sonuçları filtreler ve sıralar. */
export function filterAndSort(items, { minScore = 0.55, hideAccessories = true, hideUsed = false, scope = 'all', sort = 'price', text = '' } = {}) {
  const tx = text ? (globalThis.IA ? globalThis.IA.util.normalize(text) : text.toLowerCase()) : '';
  const list = items.filter((i) => {
    if (i.priceBase == null) return false;
    if (i.score < minScore) return false;
    if (hideAccessories && (i.accessory || i.suspicious)) return false;
    if (hideUsed && i.used) return false;
    if (scope === 'tr' && i.foreign) return false;
    if (scope === 'foreign' && !i.foreign) return false;
    if (tx && !(globalThis.IA ? globalThis.IA.util.normalize(i.title + ' ' + i.storeName) : i.title.toLowerCase()).includes(tx)) return false;
    return true;
  });
  const byPrice = (a, b) => a.totalBase - b.totalBase;
  if (sort === 'price') list.sort(byPrice);
  else if (sort === 'discount') list.sort((a, b) => (b.discountPct || 0) - (a.discountPct || 0) || byPrice(a, b));
  else if (sort === 'score') list.sort((a, b) => b.score - a.score || byPrice(a, b));
  else if (sort === 'store') list.sort((a, b) => a.storeName.localeCompare(b.storeName, 'tr') || byPrice(a, b));
  return list;
}

/** Özet: en ucuz (genel / Türkiye / yurt dışı), mağaza başına en ucuz. */
export function summarize(items) {
  const good = items.filter((i) => i.priceBase != null && i.level === 'tam' && !i.accessory && !i.suspicious && !i.used);
  const min = (arr) => arr.reduce((m, i) => (!m || i.totalBase < m.totalBase ? i : m), null);
  const perStore = new Map();
  for (const i of good) {
    const k = i.storeName;
    if (!perStore.has(k) || perStore.get(k).totalBase > i.totalBase) perStore.set(k, i);
  }
  const prices = good.map((i) => i.totalBase).sort((a, b) => a - b);
  return {
    best: min(good),
    bestTR: min(good.filter((i) => !i.foreign)),
    bestForeign: min(good.filter((i) => i.foreign)),
    median: prices.length ? prices[Math.floor(prices.length / 2)] : null,
    perStore: [...perStore.values()].sort((a, b) => a.totalBase - b.totalBase),
    count: good.length,
  };
}
