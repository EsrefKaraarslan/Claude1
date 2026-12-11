/*
 * İndirim Avcısı — fiyat ve metin yardımcıları.
 * Klasik script: eklenti sayfalarında, içerik betiğinde, arka plan sekmelerine
 * enjekte edilerek ve Node testlerinde aynı kod çalışır. Her şey globalThis.IA altında.
 */
(function (g) {
  'use strict';
  const IA = (g.IA = g.IA || {});

  // ---------------------------------------------------------------- metin
  const TR_MAP = { 'ı': 'i', 'İ': 'i', 'ş': 's', 'Ş': 's', 'ğ': 'g', 'Ğ': 'g', 'ü': 'u', 'Ü': 'u', 'ö': 'o', 'Ö': 'o', 'ç': 'c', 'Ç': 'c', 'I': 'i' };

  /** Türkçe karakterleri sadeleştirip küçük harfe çevirir: "İPHONE Kılıf" -> "iphone kilif" */
  function normalize(s) {
    if (!s) return '';
    return String(s)
      .replace(/[ıİşŞğĞüÜöÖçÇI]/g, (c) => TR_MAP[c] || c)
      .toLowerCase()
      .normalize('NFD').replace(/[̀-ͯ]/g, '')
      .replace(/[^a-z0-9]+/g, ' ')
      .trim();
  }

  function cleanText(s, max) {
    if (s == null) return '';
    let t = String(s).replace(/[\s   ]+/g, ' ').trim();
    if (max && t.length > max) t = t.slice(0, max - 1).trimEnd() + '…';
    return t;
  }

  function absUrl(u, base) {
    if (!u || typeof u !== 'string') return null;
    u = u.trim();
    if (!u || u.startsWith('javascript:') || u.startsWith('data:') || u === '#') return null;
    try { return new URL(u, base).href; } catch (e) { return null; }
  }

  function hostOf(u) {
    try { return new URL(u).hostname.replace(/^www\./, ''); } catch (e) { return ''; }
  }

  /** Bing yönlendirme linkini (bing.com/ck/a?...&u=a1<base64>) gerçek adrese çevirir. */
  function decodeBingUrl(href, base) {
    const abs = absUrl(href, base || 'https://www.bing.com/');
    if (!abs) return null;
    try {
      const url = new URL(abs);
      if (!/bing\.com$/.test(url.hostname) || !url.pathname.startsWith('/ck/')) return abs;
      const u = url.searchParams.get('u');
      if (!u || !u.startsWith('a1')) return abs;
      let b = u.slice(2).replace(/-/g, '+').replace(/_/g, '/');
      while (b.length % 4) b += '=';
      const bin = atob(b);
      const bytes = Uint8Array.from(bin, (c) => c.charCodeAt(0));
      const dec = new TextDecoder().decode(bytes);
      return absUrl(dec, 'https://www.bing.com/');
    } catch (e) {
      return abs;
    }
  }

  // ---------------------------------------------------------------- para birimi
  // [işaret, ISO kodu] — uzunlar önce denenmeli
  const CURRENCY_TOKENS = [
    ['US $', 'USD'], ['US$', 'USD'], ['CA$', 'CAD'], ['C$', 'CAD'], ['AU$', 'AUD'], ['A$', 'AUD'], ['CN¥', 'CNY'], ['JP¥', 'JPY'],
    ['TRY', 'TRY'], ['YTL', 'TRY'], ['TL', 'TRY'], ['₺', 'TRY'],
    ['USD', 'USD'], ['$', 'USD'],
    ['EUR', 'EUR'], ['€', 'EUR'],
    ['GBP', 'GBP'], ['£', 'GBP'],
    ['CHF', 'CHF'], ['PLN', 'PLN'], ['zł', 'PLN'], ['RMB', 'CNY'], ['CNY', 'CNY'], ['JPY', 'JPY'],
    ['CAD', 'CAD'], ['AUD', 'AUD'], ['SEK', 'SEK'], ['NOK', 'NOK'], ['DKK', 'DKK'], ['AED', 'AED'],
  ];
  const TOKEN_MAP = new Map(CURRENCY_TOKENS.map(([t, c]) => [t.toUpperCase(), c]));
  const esc = (s) => s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  // harf kodları kelime içinde eşleşmesin (ör. "BTL", "TLC")
  const CUR_ALT = CURRENCY_TOKENS
    .map(([t]) => (/^[A-Za-z]+$/.test(t) ? `(?<![A-Za-z])${esc(t)}(?![A-Za-z])` : esc(t)))
    .join('|');
  const NUM = "\\d{1,3}(?:[.,\\u00a0\\u202f\\u2009'’ ]\\d{3})+(?:[.,]\\d{1,2})?|\\d+(?:[.,]\\d{1,2})?";
  const PRICE_SRC = `(?:(${CUR_ALT})\\s?)?(?<![\\d.,])(${NUM})(?![\\d])(?:\\s?(${CUR_ALT}))?`;
  const CUR_RE = new RegExp(CUR_ALT, 'i');

  function codeFor(token) {
    if (!token) return null;
    return TOKEN_MAP.get(String(token).toUpperCase().replace(/\s+/g, '')) || null;
  }

  function detectCurrency(text, fallback) {
    if (!text) return fallback || null;
    const m = String(text).match(CUR_RE);
    return (m && codeFor(m[0])) || fallback || null;
  }

  /** "1.299,99" / "1,299.99" / "1 299,99" / "1299" -> sayı */
  function parseNumber(raw) {
    if (raw == null) return NaN;
    if (typeof raw === 'number') return Number.isFinite(raw) ? raw : NaN;
    let s = String(raw).replace(/[\s   '’]/g, '').replace(/[^\d.,]/g, '');
    if (!s || !/\d/.test(s)) return NaN;
    const lastDot = s.lastIndexOf('.');
    const lastComma = s.lastIndexOf(',');
    if (lastDot > -1 && lastComma > -1) {
      const dec = lastDot > lastComma ? '.' : ',';
      const thou = dec === '.' ? ',' : '.';
      s = s.split(thou).join('');
      const i = s.lastIndexOf(dec);
      s = s.slice(0, i).split(dec).join('') + '.' + s.slice(i + 1);
    } else if (lastDot > -1 || lastComma > -1) {
      const sep = lastDot > -1 ? '.' : ',';
      const parts = s.split(sep);
      if (parts.length > 2) {
        s = parts.join('');
      } else {
        const [a, b] = parts;
        if (b.length === 3 && a !== '' && a !== '0') s = a + b; // binlik ayırıcı
        else s = (a || '0') + '.' + b;
      }
    }
    const n = parseFloat(s);
    return Number.isFinite(n) ? n : NaN;
  }

  /**
   * Metin içindeki tüm fiyatları bulur.
   * requireCurrency=true ise yalnızca para birimi işareti olanlar döner.
   */
  function findPrices(text, fallbackCurrency, opts) {
    const requireCurrency = !opts || opts.requireCurrency !== false;
    const out = [];
    if (!text) return out;
    const re = new RegExp(PRICE_SRC, 'gi');
    let m;
    const s = String(text);
    while ((m = re.exec(s))) {
      if (m[0] === '') { re.lastIndex++; continue; }
      const tok = m[1] || m[3];
      if (requireCurrency && !tok) continue;
      const amount = parseNumber(m[2]);
      if (!(amount > 0)) continue;
      out.push({ amount, currency: codeFor(tok) || fallbackCurrency || null, raw: m[0].trim(), index: m.index, end: m.index + m[0].length, hasCurrency: !!tok });
    }
    return out;
  }

  /** Tek bir fiyat metnini çözer. "₺1.299,99" -> {amount:1299.99, currency:'TRY'} */
  function parsePrice(text, fallbackCurrency) {
    if (text == null) return null;
    if (typeof text === 'number') return text > 0 ? { amount: text, currency: fallbackCurrency || null } : null;
    const s = String(text).trim();
    const withCur = findPrices(s, fallbackCurrency, { requireCurrency: true });
    if (withCur.length) return { amount: withCur[0].amount, currency: withCur[0].currency };
    if (/^[\d.,\s  ]+$/.test(s)) {
      const n = parseNumber(s);
      if (n > 0) return { amount: n, currency: fallbackCurrency || null };
    }
    return null;
  }

  const SYMBOLS = { TRY: '₺', USD: '$', EUR: '€', GBP: '£' };
  function formatMoney(amount, currency, locale) {
    if (!(amount >= 0)) return '—';
    try {
      return new Intl.NumberFormat(locale || 'tr-TR', { style: 'currency', currency: currency || 'TRY', maximumFractionDigits: amount >= 1000 ? 0 : 2 }).format(amount);
    } catch (e) {
      return (SYMBOLS[currency] || (currency ? currency + ' ' : '')) + amount.toFixed(2);
    }
  }

  IA.util = { normalize, cleanText, absUrl, hostOf, decodeBingUrl };
  IA.price = { parseNumber, findPrices, parsePrice, detectCurrency, codeFor, formatMoney, PRICE_SRC, CUR_ALT };
})(typeof globalThis !== 'undefined' ? globalThis : this);
