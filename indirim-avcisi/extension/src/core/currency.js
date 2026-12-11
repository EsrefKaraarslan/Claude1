// İndirim Avcısı — döviz kurları (6 saat önbellekli).
// Kaynaklar: open.er-api.com, yedek olarak Frankfurter (Avrupa Merkez Bankası).

const TTL = 6 * 60 * 60 * 1000;
const KEY = 'fxCache';

// İnternet yoksa kullanılan yaklaşık değerler (1 TRY karşılığı). Sonuçlarda "yaklaşık kur" uyarısı gösterilir.
const FALLBACK_PER_TRY = { TRY: 1, USD: 1 / 51.2, EUR: 1 / 55.4, GBP: 1 / 66.3, CNY: 1 / 7.66, CHF: 1 / 59.6, JPY: 3.15, CAD: 1 / 35.7, AUD: 1 / 33.5, PLN: 1 / 12.4 };

function rebase(perTry, base) {
  if (base === 'TRY') return { ...perTry };
  const b = perTry[base];
  if (!b) return null;
  const out = {};
  for (const [k, v] of Object.entries(perTry)) out[k] = v / b;
  return out;
}

async function fromErApi(base, fetchImpl) {
  const r = await fetchImpl(`https://open.er-api.com/v6/latest/${base}`, { cache: 'no-store' });
  const j = await r.json();
  if (j && j.result === 'success' && j.rates) return { rates: j.rates, source: 'open.er-api.com' };
  throw new Error('er-api yanıtı geçersiz');
}

async function fromFrankfurter(base, fetchImpl) {
  const r = await fetchImpl(`https://api.frankfurter.app/latest?from=${base}`, { cache: 'no-store' });
  const j = await r.json();
  if (j && j.rates) return { rates: { ...j.rates, [base]: 1 }, source: 'frankfurter.app (ECB)' };
  throw new Error('frankfurter yanıtı geçersiz');
}

/**
 * Seçilen ana para birimine göre kurları döndürür: rates[X] = 1 ana birim kaç X eder.
 */
export async function getRates(base = 'TRY', { fetchImpl = globalThis.fetch, storage } = {}) {
  const store = storage || (globalThis.chrome && chrome.storage && chrome.storage.local);
  if (store) {
    try {
      const c = (await store.get(KEY))[KEY];
      if (c && c.base === base && Date.now() - c.at < TTL) return c;
    } catch (e) { /* yoksay */ }
  }
  for (const fn of [fromErApi, fromFrankfurter]) {
    try {
      const { rates, source } = await fn(base, fetchImpl);
      const val = { base, rates, at: Date.now(), source, approximate: false };
      if (store) store.set({ [KEY]: val }).catch(() => {});
      return val;
    } catch (e) { /* sıradaki kaynağı dene */ }
  }
  return { base, rates: rebase(FALLBACK_PER_TRY, base) || FALLBACK_PER_TRY, at: Date.now(), source: 'yerleşik yaklaşık kur', approximate: true };
}

/** amount'u from biriminden fx.base (veya to) birimine çevirir. Bilinmeyen birimde null döner. */
export function convert(amount, from, fx, to) {
  if (!(amount >= 0) || !fx) return null;
  const target = to || fx.base;
  if (!from || from === target) return amount;
  const rFrom = fx.rates[from];
  const rTo = target === fx.base ? 1 : fx.rates[target];
  if (!rFrom || !rTo) return null;
  return (amount / rFrom) * rTo;
}
