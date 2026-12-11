// İndirim Avcısı — "derin tarama": doğrudan isteği engelleyen ya da içeriği tarayıcıda
// sonradan çizen siteleri küçültülmüş bir pencerede gerçek sekme olarak açıp okur.
// Sekme yalnızca okunur, sayfada hiçbir şeye tıklanmaz; iş bitince pencere kapanır.

let winPromise = null;
let openTabs = 0;
let closeTimer = null;

async function ensureWindow() {
  if (closeTimer) { clearTimeout(closeTimer); closeTimer = null; }
  if (winPromise) {
    try {
      const w = await winPromise;
      await chrome.windows.get(w.id);
      return w;
    } catch (e) { winPromise = null; }
  }
  winPromise = chrome.windows.create({ url: 'about:blank', state: 'minimized', focused: false }).catch(() =>
    chrome.windows.create({ url: 'about:blank', focused: false, width: 500, height: 400, left: 0, top: 0 }));
  return winPromise;
}

function scheduleClose() {
  if (closeTimer) clearTimeout(closeTimer);
  closeTimer = setTimeout(async () => {
    if (openTabs > 0 || !winPromise) return;
    try { const w = await winPromise; await chrome.windows.remove(w.id); } catch (e) { /* zaten kapalı */ }
    winPromise = null;
  }, 4000);
}

export async function closeScrapeWindow() {
  if (!winPromise) return;
  try { const w = await winPromise; await chrome.windows.remove(w.id); } catch (e) { /* yoksay */ }
  winPromise = null;
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

const isBlank = (u) => !u || u === 'about:blank';

/** Sekme hedef sayfayı (about:blank değil) yükleyip bitirene kadar bekler. */
function waitComplete(tabId, timeoutMs) {
  return new Promise((resolve) => {
    let done = false;
    const finish = () => { if (done) return; done = true; chrome.tabs.onUpdated.removeListener(listener); clearTimeout(t); resolve(); };
    const check = () => chrome.tabs.get(tabId).then((tab) => { if (tab.status === 'complete' && !isBlank(tab.url)) finish(); }).catch(finish);
    const listener = (id, info) => { if (id === tabId && info.status === 'complete') check(); };
    const t = setTimeout(finish, timeoutMs);
    chrome.tabs.onUpdated.addListener(listener);
    check();
  });
}

async function runExtract(tabId, extractOpts) {
  await chrome.scripting.executeScript({ target: { tabId }, files: ['src/shared/price.js', 'src/shared/extract.js'] });
  const [res] = await chrome.scripting.executeScript({
    target: { tabId },
    func: (opts) => {
      const html = document.documentElement ? document.documentElement.outerHTML.slice(0, 300000) : '';
      const r = globalThis.IA.extract.extractListings(document, location.href, opts);
      return { listings: r.listings, strategy: 'tab-' + r.strategy, blocked: !r.listings.length && globalThis.IA.extract.detectBlock(html, 200), title: document.title, url: location.href };
    },
    args: [extractOpts],
  });
  return res && res.result ? res.result : { listings: [], strategy: 'tab', blocked: false };
}

/**
 * Sayfayı gizli sekmede açar, yüklenmesini bekler ve ürünleri çıkarır.
 */
export async function scrapeInTab(url, extractOpts, { timeoutMs = 25000, settleMs = 2500 } = {}) {
  const win = await ensureWindow();
  openTabs++;
  let tabId = null;
  try {
    // Önce boş sekme açılır, sonra adrese gidilir: sekme tamamen hazır olmadan başlayan
    // gezinmeler bazı tarayıcılarda (ve otomasyon araçlarında) kaybolabiliyor.
    const tab = await chrome.tabs.create({ windowId: win.id, url: 'about:blank', active: false });
    tabId = tab.id;
    await sleep(150);
    await chrome.tabs.update(tabId, { url });
    await waitComplete(tabId, timeoutMs);
    await sleep(settleMs);
    let r = await runExtract(tabId, extractOpts);
    if (!r.listings.length) {
      // Cloudflare "Just a moment" gibi ara sayfalar birkaç saniyede kendiliğinden geçebilir
      await sleep(4000);
      r = await runExtract(tabId, extractOpts);
    }
    return r;
  } finally {
    openTabs--;
    if (tabId != null) chrome.tabs.remove(tabId).catch(() => {});
    scheduleClose();
  }
}
