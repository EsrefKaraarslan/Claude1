// İndirim Avcısı — açılır pencere.
import { STORES } from '../core/stores.js';
import { loadSettings } from '../core/settings.js';
import { fetchText, parseHTML } from '../core/fetcher.js';
import { findDeals, sitePlan } from '../core/coupons.js';
import { $, h, toast, copy, fmt, confLabel } from './dom.js';

let tab = null;
let product = null;
let hasField = false;
let site = null;

function resultsUrl(q, ctx) {
  const p = new URLSearchParams({ q });
  if (ctx) {
    if (ctx.url) p.set('ref', ctx.url);
    if (ctx.price) p.set('price', String(ctx.price));
    if (ctx.currency) p.set('cur', ctx.currency);
    if (ctx.site) p.set('site', ctx.site);
  }
  return chrome.runtime.getURL('src/ui/results.html') + '?' + p.toString();
}

async function openResults(q, ctx) {
  await chrome.tabs.create({ url: resultsUrl(q, ctx), index: tab ? tab.index + 1 : undefined });
  window.close();
}

async function askPage() {
  if (!tab || !/^https?:/.test(tab.url || '')) return null;
  try {
    return await chrome.tabs.sendMessage(tab.id, { type: 'ia:getProduct' });
  } catch (e) {
    // Eklenti yüklenmeden önce açılmış sekme: betikleri şimdi enjekte et
    try {
      await chrome.scripting.executeScript({ target: { tabId: tab.id }, files: ['src/shared/price.js', 'src/shared/extract.js', 'src/content/content.js'] });
      return await chrome.tabs.sendMessage(tab.id, { type: 'ia:getProduct' });
    } catch (e2) {
      return null;
    }
  }
}

function siteStore(info) {
  const hn = (globalThis.IA.util.hostOf(tab.url) || '').toLowerCase();
  const known = STORES.find((s) => s.domain && (hn === s.domain || hn.endsWith('.' + s.domain)));
  if (known) return known;
  let name = (info && info.site) || hn;
  if (name === hn) name = hn.split('.').slice(0, -1).join('.').replace(/^(m|shop|store)\./, '') || hn;
  name = name.charAt(0).toUpperCase() + name.slice(1);
  return { id: 'site', name, domain: hn, country: /\.tr$/.test(hn) ? 'TR' : 'XX' };
}

function renderProduct() {
  if (!product || !product.name) return;
  $('#product').classList.remove('hidden');
  $('#p-name').textContent = product.name;
  $('#p-price').textContent = product.price ? fmt(product.price, product.currency || 'TRY') : '';
  if (product.image) $('#p-img').src = product.image;
  $('#p-search').addEventListener('click', () => openResults(product.query || product.name, { url: product.url, price: product.price, currency: product.currency, site: product.site }));
  if (product.campaigns && product.campaigns.length) {
    $('#pcamp').classList.remove('hidden');
    $('#pc-list').replaceChildren(...product.campaigns.slice(0, 8).map((c) => h('li', null, c)));
  }
}

async function apply(code, btn) {
  btn.disabled = true;
  btn.textContent = '…';
  try {
    const r = await chrome.tabs.sendMessage(tab.id, { type: 'ia:applyCoupon', code });
    if (!r || !r.ok) toast((r && r.message) || 'Uygulanamadı');
    else {
      toast(r.message || 'Denendi');
      btn.textContent = r.applied === true ? '✓' : r.applied === false ? '✗' : 'Denendi';
      btn.title = r.message || '';
      return;
    }
  } catch (e) {
    toast('Sayfaya ulaşılamadı');
  }
  btn.disabled = false;
  btn.textContent = 'Uygula';
}

function renderCodes(snap, done) {
  const box = $('#s-codes');
  const codes = snap.codes || [];
  box.replaceChildren(...codes.slice(0, 15).map((c) => {
    const [lbl, color] = confLabel(c.confidence);
    const applyBtn = hasField ? h('button', { class: 'btn small', type: 'button' }, 'Uygula') : null;
    if (applyBtn) applyBtn.addEventListener('click', () => apply(c.code, applyBtn));
    return h('div', { class: 'crow', title: c.context || '' },
      h('span', { class: 'code' }, c.code),
      h('span', { class: 'd' }, [c.discount, 'güven: ' + lbl].filter(Boolean).join(' · ')),
      h('span', { style: `width:6px;height:6px;border-radius:50%;background:${color}` }),
      h('button', { class: 'btn small', type: 'button', onclick: () => copy(c.code) }, 'Kopyala'),
      applyBtn);
  }));
  const sites = snap.couponSites || [];
  if (done) {
    $('#s-status').replaceChildren(
      codes.length ? `${codes.length} kod bulundu. ` : 'Açıkça yazılmış kod bulunamadı. ',
      sites.length ? h('a', { href: sites[0].url, target: '_blank' }, sites[0].host + ' sayfasına bak') : '');
  }
}

async function scanSite() {
  const btn = $('#s-scan');
  btn.disabled = true;
  btn.replaceChildren(h('span', { class: 'spinner' }), ' Taranıyor');
  $('#s-status').textContent = 'Kupon siteleri ve arama motorları taranıyor…';
  const settings = await loadSettings();
  try {
    const snap = await findDeals({
      query: site.name,
      stores: [site],
      settings: { ...settings, maxCouponQueries: 3 },
      deps: { fetchText, parseHTML },
      plan: sitePlan(site),
      feeds: false,
      onUpdate: (s) => renderCodes(s, false),
    });
    renderCodes(snap, true);
  } catch (e) {
    $('#s-status').textContent = 'Tarama başarısız: ' + (e.message || e);
  }
  btn.disabled = false;
  btn.textContent = 'Tekrar tara';
}

async function init() {
  const forced = new URLSearchParams(location.search).get('tab'); // test ve "yeni sekmede aç" için
  if (forced) tab = await chrome.tabs.get(parseInt(forced, 10)).catch(() => null);
  else [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
  const settings = await loadSettings();
  $('#hist').replaceChildren(...(settings.history || []).slice(0, 6).map((q) => h('button', { type: 'button', onclick: () => openResults(q) }, q)));
  $('#sform').addEventListener('submit', (e) => {
    e.preventDefault();
    const q = $('#sq').value.trim();
    if (q) openResults(q);
  });

  if (!tab || !/^https?:/.test(tab.url || '')) {
    $('#site').classList.add('hidden');
    $('#sq').focus();
    return;
  }
  const res = await askPage();
  product = res && res.info && res.info.name && res.info.confidence > 0 ? res.info : null;
  hasField = !!(res && res.hasCouponField);
  renderProduct();
  site = siteStore(res && res.info);
  $('#s-name').textContent = site.name;
  $('#s-field').classList.toggle('hidden', !hasField);
  $('#s-scan').addEventListener('click', scanSite);
  // Alışveriş sayfası gibi görünüyorsa kodları kendiliğinden tara
  const shopping = product || hasField || /sepet|cart|basket|checkout|odeme|payment/i.test(tab.url);
  if (shopping) scanSite();
  else $('#s-status').textContent = 'Kodları görmek için "Kodları tara"ya basın.';
  if (!product) $('#sq').focus();
}

init();
