// İndirim Avcısı — sonuç sayfası.
import { STORES, QUICK_LINKS, COUNTRY, KIND_LABEL, fillTemplate, activeStores } from '../core/stores.js';
import { loadSettings, saveSettings, pushHistory } from '../core/settings.js';
import { getRates, convert } from '../core/currency.js';
import { fetchText, parseHTML } from '../core/fetcher.js';
import { scrapeInTab, closeScrapeWindow } from '../core/tabscrape.js';
import { searchAll, filterAndSort, summarize } from '../core/search.js';
import { findDeals } from '../core/coupons.js';
import { $, $$, h, toast, copy, fmt, host, confLabel, relTime } from './dom.js';

const STATUS_TEXT = { queued: 'bekliyor', running: 'taranıyor', deep: 'gerçek sekmede', done: 'bulundu', empty: 'sonuç yok', blocked: 'engelledi', error: 'hata', cancelled: 'durduruldu' };
const FINAL = new Set(['done', 'empty', 'blocked', 'error', 'cancelled']);

let settings;
let fx;
let items = [];
let deals = { codes: [], campaigns: [], couponSites: [], log: [] };
let states = {};
let stores = [];
let ctrl = null;
let query = '';
let ctx = null;
let dealsDone = false;
let running = false;
const view = { scope: 'all', sort: 'price', minScore: 0.55, hideAccessories: true, hideUsed: false, text: '' };

// ------------------------------------------------------------------ çizim zamanlayıcı
const dirty = new Set();
let raf = null;
function schedule(kind) {
  dirty.add(kind);
  if (raf) return;
  raf = setTimeout(() => {
    raf = null;
    const d = new Set(dirty);
    dirty.clear();
    if (d.has('stores')) renderStores();
    if (d.has('prices')) { renderPrices(); renderSummary(); }
    if (d.has('deals')) { renderCodes(); renderCampaigns(); renderSummary(); }
  }, 200);
}

// ------------------------------------------------------------------ başlangıç
async function init() {
  settings = await loadSettings();
  Object.assign(view, { minScore: settings.minScore, hideAccessories: settings.hideAccessories, hideUsed: settings.hideUsed });
  $('#minScore').value = String(view.minScore >= 0.8 ? 0.8 : view.minScore >= 0.55 ? 0.55 : 0);
  $('#hideAcc').checked = view.hideAccessories;
  $('#hideUsed').checked = view.hideUsed;
  bindUi();

  const p = new URLSearchParams(location.search);
  const q = p.get('q');
  if (p.get('ref')) ctx = { url: p.get('ref'), price: parseFloat(p.get('price')) || null, currency: p.get('cur') || 'TRY', site: p.get('site') || host(p.get('ref')) };
  if (q) start(q);
  else showEmpty();
}

function showEmpty() {
  $('#empty').classList.remove('hidden');
  const box = $('#history');
  box.replaceChildren(...(settings.history || []).map((hq) => h('button', { class: 'chip', type: 'button', onclick: () => start(hq) }, hq)));
  $('#q').focus();
}

function bindUi() {
  $('#qform').addEventListener('submit', (e) => {
    e.preventDefault();
    const q = $('#q').value.trim();
    if (q) { ctx = null; start(q); }
  });
  $('#stop').addEventListener('click', stop);
  $('#home').addEventListener('click', (e) => { e.preventDefault(); location.href = location.pathname; });
  $$('#tabs button').forEach((b) => b.addEventListener('click', () => selectTab(b.dataset.tab)));
  $$('#scope button').forEach((b) => b.addEventListener('click', () => {
    view.scope = b.dataset.v;
    $$('#scope button').forEach((x) => x.setAttribute('aria-pressed', String(x === b)));
    renderPrices();
  }));
  $('#sort').addEventListener('change', (e) => { view.sort = e.target.value; renderPrices(); });
  $('#minScore').addEventListener('change', (e) => { view.minScore = parseFloat(e.target.value); saveSettings({ minScore: view.minScore }); renderPrices(); });
  $('#hideAcc').addEventListener('change', (e) => { view.hideAccessories = e.target.checked; saveSettings({ hideAccessories: view.hideAccessories }); renderPrices(); });
  $('#hideUsed').addEventListener('change', (e) => { view.hideUsed = e.target.checked; saveSettings({ hideUsed: view.hideUsed }); renderPrices(); });
  $('#filter').addEventListener('input', (e) => { view.text = e.target.value; renderPrices(); });
}

function selectTab(name) {
  $$('#tabs button').forEach((b) => b.setAttribute('aria-selected', String(b.dataset.tab === name)));
  $$('.tabpanel').forEach((p) => p.classList.toggle('hidden', p.id !== 'tab-' + name));
}

function stop() {
  if (ctrl) ctrl.abort();
  closeScrapeWindow();
  running = false;
  $('#stop').classList.add('hidden');
  renderStores();
  toast('Tarama durduruldu');
}

async function start(q) {
  if (ctrl) ctrl.abort();
  ctrl = new AbortController();
  const signal = ctrl.signal;
  query = q;
  items = [];
  deals = { codes: [], campaigns: [], couponSites: [], log: [] };
  states = {};
  dealsDone = false;
  running = true;
  $('#q').value = q;
  document.title = q + ' — İndirim Avcısı';
  const params = new URLSearchParams({ q });
  if (ctx) { params.set('ref', ctx.url); if (ctx.price) params.set('price', ctx.price); if (ctx.currency) params.set('cur', ctx.currency); if (ctx.site) params.set('site', ctx.site); }
  history.replaceState(null, '', '?' + params.toString());
  pushHistory(q);

  $('#empty').classList.add('hidden');
  ['#summary', '#progress', '#tabs'].forEach((s) => $(s).classList.remove('hidden'));
  $('#progress').classList.remove('done');
  $('#stop').classList.remove('hidden');
  selectTab('prices');

  settings = await loadSettings();
  fx = await getRates(settings.baseCurrency);
  stores = activeStores(settings);
  renderCtx();
  renderLinks();
  renderStores();
  renderPrices();
  renderCodes();
  renderCampaigns();
  renderSummary();

  const deps = { fetchText, parseHTML, scrapeInTab: settings.deepScan ? scrapeInTab : null };
  const pricesP = searchAll({
    query: q, stores, settings, fx, deps, signal,
    onStore: (id, st) => { if (signal.aborted) return; states[id] = st; schedule('stores'); },
    onResults: (all) => { if (signal.aborted) return; items = all; schedule('prices'); },
  });
  const dealsP = findDeals({
    query: q, stores, settings, deps, signal,
    onUpdate: (snap) => { if (signal.aborted) return; deals = snap; schedule('deals'); },
  }).then((snap) => { if (!signal.aborted) deals = snap; }).finally(() => { dealsDone = true; schedule('stores'); schedule('deals'); });

  await Promise.allSettled([pricesP, dealsP]);
  if (signal.aborted) return;
  running = false;
  $('#stop').classList.add('hidden');
  closeScrapeWindow();
  schedule('stores');
  schedule('prices');
}

// ------------------------------------------------------------------ bölümler
function renderCtx() {
  const box = $('#ctx');
  if (!ctx) { box.classList.add('hidden'); return; }
  box.classList.remove('hidden');
  box.replaceChildren(
    h('div', null,
      h('div', { class: 'muted small' }, 'Baktığınız sayfa'),
      h('div', { class: 't' }, ctx.site || host(ctx.url), ctx.price ? ' — ' + fmt(ctx.price, ctx.currency) : ''),
      h('a', { href: ctx.url, target: '_blank', rel: 'noopener noreferrer', class: 'small' }, 'Sayfaya dön')),
    h('div', { class: 'save', id: 'ctx-save' }));
}

function updateCtxSaving(sum) {
  const el = document.getElementById('ctx-save');
  if (!el || !ctx || !ctx.price || !sum.best) return;
  const cur = convert(ctx.price, ctx.currency, fx);
  if (cur == null) return;
  const diff = cur - sum.best.totalBase;
  if (diff > cur * 0.01) {
    el.replaceChildren(h('div', { class: 'small muted' }, 'Bulunan en ucuz teklifle'), h('strong', null, fmt(diff, fx.base) + ' daha ucuz'), h('div', { class: 'small muted' }, sum.best.storeName));
  } else {
    el.replaceChildren(h('div', { class: 'small muted' }, 'Sonuç'), h('strong', null, 'Bu fiyat zaten en iyiler arasında'));
  }
}

function renderStores() {
  const box = $('#store-chips');
  const chips = stores.map((s) => {
    const st = states[s.id] || { status: 'queued' };
    const status = (!running && !FINAL.has(st.status)) ? 'cancelled' : st.status;
    const label = status === 'done' ? String(st.count) : STATUS_TEXT[status] || status;
    const title = s.name + ' — ' + (STATUS_TEXT[status] || status) + (st.strategy ? ' (' + st.strategy + ')' : '') + (st.error ? ': ' + st.error : '') + (status === 'blocked' ? '. Siteyi bir kez açıp doğrulamayı geçin, sonra tekrar arayın.' : '');
    return h('a', { class: 'schip ' + status, href: st.searchUrl || fillTemplate(s.search, query), target: '_blank', rel: 'noopener noreferrer', title },
      h('span', { class: 'dot' }), (COUNTRY[s.country] || COUNTRY.XX).flag + ' ' + s.name, h('span', { class: 'n' }, label));
  });
  chips.push(h('span', { class: 'schip ' + (dealsDone ? 'done' : running ? 'running' : 'cancelled'), title: 'Kupon siteleri, arama motorları, Slickdeals, Reddit' },
    h('span', { class: 'dot' }), '🏷️ Kod ve kampanya taraması', h('span', { class: 'n' }, dealsDone ? String(deals.codes.length + deals.campaigns.length) : '…')));
  box.replaceChildren(...chips);

  const done = stores.filter((s) => states[s.id] && FINAL.has(states[s.id].status)).length + (dealsDone ? 1 : 0);
  const total = stores.length + 1;
  $('#pg-bar').style.width = Math.round((done / total) * 100) + '%';
  const finished = done >= total || !running;
  $('#progress').classList.toggle('done', finished);
  const found = stores.filter((s) => states[s.id] && states[s.id].status === 'done').length;
  const blocked = stores.filter((s) => states[s.id] && states[s.id].status === 'blocked').length;
  $('#pg-title').textContent = finished ? 'Tarama tamamlandı' : 'Taranıyor…';
  $('#pg-sub').textContent = `${found}/${stores.length} mağazada sonuç` + (blocked ? ` · ${blocked} site engelledi (çipe tıklayıp elle bakabilirsiniz)` : '') + (fx && fx.approximate ? ' · yaklaşık kur kullanılıyor' : fx ? ` · kur: ${fx.source}` : '');
  $('#deep-note').classList.toggle('hidden', !stores.some((s) => states[s.id] && states[s.id].status === 'deep'));
}

function priceCell(i) {
  const main = fmt(i.totalBase, i.baseCurrency);
  const parts = [h('div', { class: 'price-main' }, main)];
  if (i.currency !== i.baseCurrency) parts.push(h('div', { class: 'price-orig' }, fmt(i.price, i.currency)));
  if (i.foreign && i.totalBase !== i.priceBase) parts.push(h('div', { class: 'price-orig' }, 'ürün ' + fmt(i.priceBase, i.baseCurrency) + ' + tahmini ek'));
  if (i.oldPriceBase) parts.push(h('div', { class: 'price-old' }, fmt(i.oldPriceBase, i.baseCurrency)));
  return parts;
}

function rowTags(i) {
  const t = [];
  if (i.accessory) t.push(h('span', { class: 'tag bad' }, 'Aksesuar olabilir'));
  if (i.suspicious) t.push(h('span', { class: 'tag warn', title: 'Benzer ürünlerin fiyatının çok altında' }, 'Fiyat şüpheli'));
  if (i.used && !i.tags.some((x) => /ikinci el/i.test(x))) t.push(h('span', { class: 'tag warn' }, 'İkinci el'));
  if (i.foreign) t.push(h('span', { class: 'tag info' }, 'Yurt dışı'));
  for (const x of i.tags) {
    const cls = /ikinci|yenilen|used|refurb|renewed|pre-?owned|open box|teşhir|stokta yok/i.test(x) ? 'warn' : /kupon|coupon|sepette|indirim|%|kargo bedava|free|sale|deal/i.test(x) ? 'accent' : '';
    t.push(h('span', { class: 'tag ' + cls, title: x }, x));
  }
  return t;
}

function renderPrices() {
  const tbody = $('#results tbody');
  const list = filterAndSort(items, view);
  // Kupa yalnızca güvenilir en ucuz teklife: tam eşleşen, aksesuar/ikinci el/şüpheli olmayan
  const top = view.sort === 'price' ? list.find((i) => i.level === 'tam' && !i.accessory && !i.used && !i.suspicious) : null;
  const bestId = top ? top.id : null;
  const rows = list.slice(0, 300).map((i, idx) => {
    const img = i.image ? h('img', { class: 'thumb', src: i.image, loading: 'lazy', referrerpolicy: 'no-referrer', alt: '' }) : h('div', { class: 'thumb none' }, '🛒');
    if (i.image) img.addEventListener('error', () => img.replaceWith(h('div', { class: 'thumb none' }, '🛒')), { once: true });
    const link = i.url || (states[i.storeId] && states[i.storeId].searchUrl);
    const flag = (COUNTRY[i.country] || COUNTRY.XX).flag;
    const sub = i.via ? i.via + ' üzerinden' : i.seller ? 'Satıcı: ' + i.seller : KIND_LABEL[i.kind] || '';
    return h('tr', { class: i.id === bestId ? 'best' : '' },
      h('td', { class: 'c-rank' }, i.id === bestId ? '🏆' : String(idx + 1)),
      h('td', { class: 'c-prod' }, h('div', { class: 'prod' }, img, h('div', { style: 'min-width:0' },
        h('a', { class: 'ti', href: link, target: '_blank', rel: 'noopener noreferrer', title: i.title }, i.title),
        h('div', { class: 'tags' }, rowTags(i))))),
      h('td', { class: 'c-store store-cell' }, h('div', { class: 'nm' }, flag + ' ' + i.storeName), h('div', { class: 'sub' }, sub)),
      h('td', { class: 'c-price' }, priceCell(i)),
      h('td', { class: 'c-disc' }, i.discountPct ? h('span', { class: 'disc' }, '-%' + i.discountPct) : h('span', { class: 'faint' }, '—')),
      h('td', { class: 'c-match' }, h('div', { class: 'match ' + i.level, title: 'Eşleşme puanı ' + Math.round(i.score * 100) + '/100' },
        h('div', { class: 'm' }, h('i', { style: 'width:' + Math.round(i.score * 100) + '%' })), i.level === 'tam' ? 'Tam' : i.level === 'yakin' ? 'Yakın' : 'Zayıf')),
      h('td', { class: 'c-go' }, link ? h('a', { class: 'btn small', href: link, target: '_blank', rel: 'noopener noreferrer' }, 'Git') : ''));
  });
  tbody.replaceChildren(...rows);
  $('#c-prices').textContent = String(list.length);
  const hidden = items.length - list.length;
  const nr = $('#no-results');
  if (!list.length) {
    nr.classList.remove('hidden');
    nr.textContent = running ? 'Sonuçlar geliyor…' : items.length ? 'Filtrelere uyan sonuç yok. "Eşleşme" ayarını "Hepsi" yapmayı veya aksesuar filtresini kapatmayı deneyin.' : 'Hiçbir mağazadan sonuç alınamadı. Daha kısa bir ürün adı deneyin ya da "Mağaza linkleri" sekmesinden elle bakın.';
  } else nr.classList.add('hidden');
  $('#price-foot').textContent = (hidden > 0 ? `${hidden} sonuç filtrelendi (düşük eşleşme, aksesuar, ikinci el ya da kur bilinmiyor). ` : '') +
    `Fiyatlar ${fx ? fx.base : ''} cinsine ${fx ? fx.source : ''} kurlarıyla çevrildi.` +
    (settings.foreignExtraPct ? ` Yurt dışı fiyatlarına tahmini %${settings.foreignExtraPct} gümrük/kargo eklendi.` : ' Yurt dışı fiyatlarına kargo ve gümrük dahil değildir.');
}

function setStat(id, item, extra) {
  const box = document.getElementById(id);
  const val = box.querySelector('.val');
  const sub = box.querySelector('.sub');
  if (!item) { val.textContent = running ? '…' : '—'; sub.textContent = running ? 'aranıyor' : 'tam eşleşen sonuç yok'; return; }
  val.textContent = fmt(item.totalBase, item.baseCurrency);
  sub.replaceChildren(h('a', { href: item.url, target: '_blank', rel: 'noopener noreferrer', title: item.title }, item.storeName), extra ? ' · ' + extra : '');
}

function renderSummary() {
  const s = summarize(items);
  setStat('st-best', s.best, s.median && s.best ? `ortalamadan ${fmt(s.median - s.best.totalBase, fx.base)} ucuz` : '');
  setStat('st-tr', s.bestTR, s.bestTR ? s.perStore.filter((x) => !x.foreign).length + ' mağaza' : '');
  setStat('st-foreign', s.bestForeign, s.bestForeign && s.bestForeign.currency !== fx.base ? fmt(s.bestForeign.price, s.bestForeign.currency) + (settings.foreignExtraPct ? '' : ' + kargo/gümrük') : '');
  const d = document.getElementById('st-deals');
  d.querySelector('.val').textContent = deals.codes.length + ' kod';
  d.querySelector('.sub').textContent = deals.campaigns.length + ' kampanya · ' + deals.couponSites.length + ' kupon sitesi' + (dealsDone ? '' : ' · aranıyor');
  updateCtxSaving(s);
}

function renderCodes() {
  const box = $('#codes');
  $('#c-codes').textContent = String(deals.codes.length);
  if (!deals.codes.length) {
    box.replaceChildren(h('div', { class: 'card empty-box' }, dealsDone ? 'Açıkça yazılmış bir indirim kodu bulunamadı. Aşağıdaki kupon sitelerine ve "Kampanyalar" sekmesine göz atın.' : 'Kodlar aranıyor…'));
  } else {
    box.replaceChildren(...deals.codes.slice(0, 60).map((c) => {
      const [lbl, color] = confLabel(c.confidence);
      return h('div', { class: 'card code-card' },
        h('div', { class: 'row' }, h('span', { class: 'code' }, c.code), h('button', { class: 'btn small primary', type: 'button', onclick: () => copy(c.code) }, 'Kopyala')),
        h('div', { class: 'row' },
          h('span', { class: 'st' }, c.storeName),
          h('span', { class: 'conf', title: c.sources.length + ' farklı kaynakta görüldü' }, 'Güven: ' + lbl, h('span', { class: 'm' }, h('i', { style: `width:${Math.round(c.confidence * 100)}%;background:${color}` })))),
        h('div', { class: 'tags' }, c.discount ? h('span', { class: 'tag accent' }, c.discount) : null, c.expiry ? h('span', { class: 'tag' }, 'Son: ' + c.expiry) : null),
        c.context ? h('div', { class: 'ctxt' }, c.context) : null,
        h('div', { class: 'srcs' }, 'Kaynak: ', ...c.sources.slice(0, 4).map((s) => h('a', { href: s.url, target: '_blank', rel: 'noopener noreferrer', title: s.title }, host(s.url)))));
    }));
  }
  const cs = $('#coupon-sites');
  cs.replaceChildren(...(deals.couponSites.length ? deals.couponSites.map((s) => h('a', { class: 'card item', href: s.url, target: '_blank', rel: 'noopener noreferrer' },
    h('div', { class: 'body' }, h('div', { class: 't' }, s.title), h('div', { class: 's' }, s.snippet), h('div', { class: 'meta' }, h('span', { class: 'tag' }, s.storeName), h('span', { class: 'host' }, s.host))))) :
    [h('div', { class: 'card empty-box' }, dealsDone ? 'Kupon sitesi bulunamadı.' : 'Aranıyor…')]));
  $('#coupon-log').replaceChildren(...deals.log.map((l) => h('div', null, (l.engine || '—') + ' · ' + l.q + ' → ' + (l.error ? 'hata: ' + l.error : (l.count || 0) + ' sonuç'))));
}

const CAMP_GROUPS = [
  ['official', 'Mağazaların kendi kampanya sayfaları'],
  ['deal', 'Fırsat paylaşımları (Slickdeals, Reddit)'],
  ['forum', 'Forum ve topluluk paylaşımları'],
  ['bank', 'Banka ve kredi kartı kampanyaları'],
  ['web', 'Diğer kaynaklar'],
  ['coupon-site', 'Kupon siteleri'],
];

function renderCampaigns() {
  const box = $('#campaigns');
  $('#c-campaigns').textContent = String(deals.campaigns.length);
  const pageTags = [];
  // Mağaza sonuçlarında görülen kampanya etiketleri (ör. "Sepette %10 indirim")
  const seen = new Set();
  for (const i of items) {
    if (i.score < 0.55) continue;
    for (const t of i.tags) {
      if (!/kupon|coupon|sepette|indirim|%|kargo bedava|ücretsiz kargo|free shipping|al.*öde|2\. ürün|deal|sale/i.test(t)) continue;
      const k = i.storeName + '|' + t;
      if (seen.has(k)) continue;
      seen.add(k);
      pageTags.push({ store: i.storeName, tag: t, url: i.url });
    }
  }
  const sections = [];
  if (pageTags.length) {
    sections.push(h('h3', { class: 'sec' }, 'Mağaza sonuçlarında görülen kampanyalar'));
    sections.push(h('div', { class: 'list' }, pageTags.slice(0, 40).map((p) => h('a', { class: 'card item', href: p.url, target: '_blank', rel: 'noopener noreferrer' },
      h('div', { class: 'body' }, h('div', { class: 't' }, p.tag), h('div', { class: 'meta' }, h('span', { class: 'tag' }, p.store)))))));
  }
  for (const [kind, title] of CAMP_GROUPS) {
    const list = deals.campaigns.filter((c) => c.kind === kind);
    if (!list.length) continue;
    sections.push(h('h3', { class: 'sec' }, title + ' ', h('span', { class: 'muted small' }, '(' + list.length + ')')));
    sections.push(h('div', { class: 'list' }, list.map((c) => h('a', { class: 'card item', href: c.url, target: '_blank', rel: 'noopener noreferrer' },
      h('div', { class: 'body' },
        h('div', { class: 't' }, c.title),
        c.snippet ? h('div', { class: 's' }, c.snippet) : null,
        h('div', { class: 'meta' },
          c.storeName ? h('span', { class: 'tag' }, c.storeName) : null,
          c.discount ? h('span', { class: 'tag accent' }, c.discount) : null,
          c.votes != null ? h('span', null, (c.votes > 0 ? '+' : '') + c.votes + ' oy') : null,
          c.date ? h('span', null, relTime(c.date)) : null,
          h('span', { class: 'host' }, host(c.url) + (c.source ? ' · ' + c.source : ''))))))));
  }
  if (!sections.length) sections.push(h('div', { class: 'card empty-box' }, dealsDone ? 'Kampanya bulunamadı.' : 'Kampanyalar aranıyor…'));
  box.replaceChildren(...sections);
}

function renderLinks() {
  const box = $('#links');
  const activeIds = new Set(stores.map((s) => s.id));
  const all = stores.concat(STORES.filter((s) => !activeIds.has(s.id)));
  const items1 = all.map((s) => h('a', { class: 'card', href: fillTemplate(s.search, query), target: '_blank', rel: 'noopener noreferrer' },
    h('span', null, (COUNTRY[s.country] || COUNTRY.XX).flag + ' ' + s.name), h('span', { class: 'k' }, (KIND_LABEL[s.kind] || '') + (activeIds.has(s.id) ? '' : ' · kapalı'))));
  const items2 = QUICK_LINKS.map((l) => h('a', { class: 'card', href: fillTemplate(l.url, query), target: '_blank', rel: 'noopener noreferrer' }, h('span', null, '🔗 ' + l.name), h('span', { class: 'k' }, 'ek kaynak')));
  box.replaceChildren(...items1, ...items2);
}

init();
