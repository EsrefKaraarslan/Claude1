// Küçük DOM yardımcıları (uzak sitelerden gelen metinler daima textContent ile basılır).

export const $ = (s, r = document) => r.querySelector(s);
export const $$ = (s, r = document) => [...r.querySelectorAll(s)];

export function h(tag, attrs, ...kids) {
  const el = document.createElement(tag);
  if (attrs) {
    for (const [k, v] of Object.entries(attrs)) {
      if (v == null || v === false) continue;
      if (k === 'class') el.className = v;
      else if (k === 'text') el.textContent = v;
      else if (k === 'style') el.setAttribute('style', v);
      else if (k.startsWith('on') && typeof v === 'function') el.addEventListener(k.slice(2), v);
      else if (k === 'href') { const u = safeUrl(v); if (u) el.setAttribute('href', u); }
      else if (k === 'src') { const u = safeUrl(v); if (u) el.setAttribute('src', u); }
      else el.setAttribute(k, v === true ? '' : String(v));
    }
  }
  for (const kid of kids.flat()) {
    if (kid == null || kid === false) continue;
    el.append(kid instanceof Node ? kid : document.createTextNode(String(kid)));
  }
  return el;
}

export function safeUrl(u) {
  if (!u) return null;
  try {
    const url = new URL(u, location.href);
    if (url.protocol === 'http:' || url.protocol === 'https:' || url.protocol === 'chrome-extension:') return url.href;
  } catch (e) { /* geçersiz */ }
  return null;
}

let toastTimer = null;
export function toast(msg) {
  let t = document.getElementById('toast');
  if (!t) { t = h('div', { id: 'toast', class: 'toast' }); document.body.append(t); }
  t.textContent = msg;
  t.classList.add('show');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => t.classList.remove('show'), 1800);
}

export async function copy(text) {
  try {
    await navigator.clipboard.writeText(text);
  } catch (e) {
    const ta = h('textarea', { style: 'position:fixed;opacity:0' });
    ta.value = text;
    document.body.append(ta);
    ta.select();
    document.execCommand('copy');
    ta.remove();
  }
  toast('“' + text + '” kopyalandı');
}

export const fmt = (a, c) => globalThis.IA.price.formatMoney(a, c);

export function host(u) {
  return globalThis.IA.util.hostOf(u);
}

export function confLabel(c) {
  if (c >= 0.75) return ['Yüksek', 'var(--good)'];
  if (c >= 0.5) return ['Orta', 'var(--warn)'];
  return ['Düşük', 'var(--bad)'];
}

export function relTime(iso) {
  if (!iso) return '';
  const d = new Date(iso);
  if (isNaN(d)) return '';
  const diff = (Date.now() - d.getTime()) / 1000;
  if (diff < 3600) return Math.max(1, Math.round(diff / 60)) + ' dk önce';
  if (diff < 86400) return Math.round(diff / 3600) + ' sa önce';
  if (diff < 86400 * 30) return Math.round(diff / 86400) + ' gün önce';
  return d.toLocaleDateString('tr-TR');
}
