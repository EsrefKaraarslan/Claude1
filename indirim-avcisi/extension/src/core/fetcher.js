// İndirim Avcısı — zaman aşımlı, karakter kodlamasına duyarlı sayfa indirme.

function charsetFrom(contentType, head) {
  const m = /charset=([\w-]+)/i.exec(contentType || '');
  if (m) return m[1];
  const m2 = /<meta[^>]+charset=["']?([\w-]+)/i.exec(head || '');
  return m2 ? m2[1] : 'utf-8';
}

/**
 * @returns {Promise<{ok:boolean,status:number,url:string,text:string,contentType:string}>}
 */
export async function fetchText(url, opts = {}) {
  const { timeoutMs = 15000, fetchImpl = globalThis.fetch, accept, lang, signal } = opts;
  const ctrl = new AbortController();
  const timer = setTimeout(() => ctrl.abort(new Error('zaman aşımı')), timeoutMs);
  const onAbort = () => ctrl.abort(new Error('iptal'));
  if (signal) signal.addEventListener('abort', onAbort, { once: true });
  try {
    const res = await fetchImpl(url, {
      signal: ctrl.signal,
      credentials: 'include',
      redirect: 'follow',
      headers: {
        Accept: accept || 'text/html,application/xhtml+xml,application/json;q=0.9,*/*;q=0.8',
        'Accept-Language': lang || 'tr-TR,tr;q=0.9,en-US;q=0.7,en;q=0.6',
      },
    });
    const buf = await res.arrayBuffer();
    const ct = (res.headers && res.headers.get && res.headers.get('content-type')) || '';
    let text;
    const head = new TextDecoder('utf-8').decode(buf.slice(0, 4096));
    const cs = charsetFrom(ct, head);
    try { text = new TextDecoder(cs).decode(buf); } catch (e) { text = new TextDecoder('utf-8').decode(buf); }
    return { ok: res.ok, status: res.status, url: res.url || url, text, contentType: ct };
  } finally {
    clearTimeout(timer);
    if (signal) signal.removeEventListener('abort', onAbort);
  }
}

export function parseHTML(html) {
  return new DOMParser().parseFromString(html, 'text/html');
}

/** Basit eşzamanlılık sınırlayıcı. */
export function limiter(n) {
  let active = 0;
  const queue = [];
  const next = () => {
    if (active >= n || !queue.length) return;
    active++;
    const { fn, resolve, reject } = queue.shift();
    Promise.resolve().then(fn).then(resolve, reject).finally(() => { active--; next(); });
  };
  return (fn) => new Promise((resolve, reject) => { queue.push({ fn, resolve, reject }); next(); });
}
