// İndirim Avcısı — kullanıcı ayarları (chrome.storage.local).

export const DEFAULTS = {
  baseCurrency: 'TRY',
  includeForeign: true,
  storeState: {}, // { storeId: true/false } varsayılanları ezer
  customStores: [], // [{ name, search, currency, country, enabled }]
  deepScan: true, // engellenen/boş dönen siteleri küçültülmüş pencerede gerçek sekmeyle dene
  deepScanConcurrency: 2,
  concurrency: 6,
  timeoutMs: 15000,
  maxPerStore: 40,
  foreignExtraPct: 0, // yurt dışı ürünlere eklenecek tahmini gümrük+kargo yüzdesi
  minScore: 0.55,
  hideAccessories: true,
  hideUsed: false,
  coupons: { bing: true, duckduckgo: true, slickdeals: true, reddit: true, fetchPages: true },
  maxCouponQueries: 12,
  history: [],
};

function merge(base, over) {
  const out = { ...base };
  for (const [k, v] of Object.entries(over || {})) {
    if (v && typeof v === 'object' && !Array.isArray(v) && base[k] && typeof base[k] === 'object' && !Array.isArray(base[k])) out[k] = merge(base[k], v);
    else if (v !== undefined) out[k] = v;
  }
  return out;
}

export async function loadSettings() {
  try {
    const { settings } = await chrome.storage.local.get('settings');
    return merge(DEFAULTS, settings);
  } catch (e) {
    return merge(DEFAULTS, {});
  }
}

export async function saveSettings(partial) {
  const cur = await loadSettings();
  const next = merge(cur, partial);
  await chrome.storage.local.set({ settings: next });
  return next;
}

export async function pushHistory(query) {
  const s = await loadSettings();
  const q = String(query || '').trim();
  if (!q) return;
  const hist = [q, ...(s.history || []).filter((h) => h.toLowerCase() !== q.toLowerCase())].slice(0, 12);
  await saveSettings({ history: hist });
}
