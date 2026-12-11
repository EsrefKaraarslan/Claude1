// İndirim Avcısı — ayarlar sayfası.
import { STORES, COUNTRY, KIND_LABEL } from '../core/stores.js';
import { loadSettings, saveSettings, DEFAULTS } from '../core/settings.js';
import { $, h, toast } from './dom.js';

let settings;
let savedTimer = null;

function flashSaved() {
  const s = $('#saved');
  s.classList.remove('hidden');
  clearTimeout(savedTimer);
  savedTimer = setTimeout(() => s.classList.add('hidden'), 1200);
}

async function save(partial) {
  settings = await saveSettings(partial);
  flashSaved();
}

function bindCheck(id, get, set) {
  const el = document.getElementById(id);
  el.checked = !!get();
  el.addEventListener('change', () => save(set(el.checked)));
}

function bindNumber(id, get, set) {
  const el = document.getElementById(id);
  el.value = get();
  el.addEventListener('change', () => {
    const v = parseFloat(el.value);
    if (Number.isFinite(v)) save(set(v));
  });
}

function renderStores() {
  const groups = [
    ['Türkiye — pazaryerleri ve mağazalar', (s) => s.country === 'TR' && (s.kind === 'market' || s.kind === 'retail')],
    ['Türkiye — fiyat karşılaştırma', (s) => s.country === 'TR' && s.kind === 'aggregator'],
    ['Türkiye — ikinci el', (s) => s.country === 'TR' && s.kind === 'secondhand'],
    ['Yurt dışı', (s) => s.country !== 'TR'],
  ];
  const state = settings.storeState || {};
  $('#stores').replaceChildren(...groups.map(([title, f]) => {
    const list = STORES.filter(f);
    return h('div', { class: 'sgroup' }, h('h3', null, title), h('div', { class: 'sgrid' }, list.map((s) => {
      const cb = h('input', { type: 'checkbox' });
      cb.checked = s.id in state ? state[s.id] : s.enabled;
      cb.addEventListener('change', () => save({ storeState: { ...(settings.storeState || {}), [s.id]: cb.checked } }));
      return h('label', { title: s.note || '' }, cb, (COUNTRY[s.country] || COUNTRY.XX).flag + ' ' + s.name, h('span', { class: 'k' }, KIND_LABEL[s.kind] || ''));
    })));
  }));
}

function renderCustom() {
  const list = settings.customStores || [];
  $('#custom').replaceChildren(...list.map((c, i) => {
    const cb = h('input', { type: 'checkbox' });
    cb.checked = c.enabled !== false;
    cb.addEventListener('change', () => {
      const next = list.slice();
      next[i] = { ...c, enabled: cb.checked };
      save({ customStores: next });
    });
    return h('div', { class: 'crow' }, cb, h('strong', null, (COUNTRY[c.country] || COUNTRY.XX).flag + ' ' + c.name), h('span', { class: 'u' }, c.search), h('span', { class: 'tag' }, c.currency),
      h('button', { class: 'btn small', type: 'button', onclick: async () => { const next = list.slice(); next.splice(i, 1); await save({ customStores: next }); renderCustom(); } }, 'Sil'));
  }));
}

async function init() {
  settings = await loadSettings();
  if (new URLSearchParams(location.search).get('welcome')) $('#welcome').classList.remove('hidden');

  const base = $('#baseCurrency');
  base.value = settings.baseCurrency;
  base.addEventListener('change', () => save({ baseCurrency: base.value }));
  bindNumber('foreignExtraPct', () => settings.foreignExtraPct, (v) => ({ foreignExtraPct: Math.max(0, v) }));
  bindNumber('maxPerStore', () => settings.maxPerStore, (v) => ({ maxPerStore: Math.round(v) }));
  bindNumber('timeoutSec', () => Math.round(settings.timeoutMs / 1000), (v) => ({ timeoutMs: Math.round(v * 1000) }));
  bindNumber('maxCouponQueries', () => settings.maxCouponQueries, (v) => ({ maxCouponQueries: Math.round(v) }));
  bindCheck('includeForeign', () => settings.includeForeign, (v) => ({ includeForeign: v }));
  bindCheck('deepScan', () => settings.deepScan, (v) => ({ deepScan: v }));
  bindCheck('hideAccessories', () => settings.hideAccessories, (v) => ({ hideAccessories: v }));
  bindCheck('hideUsed', () => settings.hideUsed, (v) => ({ hideUsed: v }));
  for (const k of ['bing', 'duckduckgo', 'slickdeals', 'reddit', 'fetchPages']) {
    bindCheck('c-' + k, () => settings.coupons[k], (v) => ({ coupons: { ...settings.coupons, [k]: v } }));
  }
  renderStores();
  renderCustom();

  $('#addCustom').addEventListener('submit', async (e) => {
    e.preventDefault();
    const url = $('#cUrl').value.trim();
    if (!/^https?:\/\//.test(url) || !url.includes('{q}')) { toast('Adres http ile başlamalı ve {q} içermeli'); return; }
    const next = (settings.customStores || []).concat([{ name: $('#cName').value.trim(), search: url, currency: $('#cCur').value, country: $('#cCountry').value, enabled: true }]);
    await save({ customStores: next });
    $('#cName').value = '';
    $('#cUrl').value = '';
    renderCustom();
  });
  $('#clearHistory').addEventListener('click', async () => { await save({ history: [] }); toast('Geçmiş temizlendi'); });
  $('#reset').addEventListener('click', async () => {
    await chrome.storage.local.set({ settings: { ...DEFAULTS, history: settings.history } });
    location.reload();
  });
}

init();
