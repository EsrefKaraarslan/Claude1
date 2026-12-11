// İndirim Avcısı — arka plan (service worker): sağ tık menüsü, adres çubuğu kısayolu, simge rozeti.

const RESULTS = 'src/ui/results.html';

export function resultsUrl(q, ctx) {
  const p = new URLSearchParams({ q });
  if (ctx) {
    if (ctx.url) p.set('ref', ctx.url);
    if (ctx.price) p.set('price', String(ctx.price));
    if (ctx.currency) p.set('cur', ctx.currency);
    if (ctx.site) p.set('site', ctx.site);
  }
  return chrome.runtime.getURL(RESULTS) + '?' + p.toString();
}

async function openResults(q, ctx, tab) {
  const url = resultsUrl(q, ctx);
  const opts = { url };
  if (tab && tab.index != null) opts.index = tab.index + 1;
  if (tab && tab.windowId != null) opts.windowId = tab.windowId;
  await chrome.tabs.create(opts);
}

chrome.runtime.onInstalled.addListener((details) => {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({ id: 'ia-selection', title: '“%s” için en ucuzunu ve indirimleri bul', contexts: ['selection'] });
    chrome.contextMenus.create({ id: 'ia-page', title: 'Bu ürünün en ucuzunu bul (İndirim Avcısı)', contexts: ['page'] });
  });
  if (details.reason === 'install') chrome.tabs.create({ url: chrome.runtime.getURL('src/ui/options.html?welcome=1') });
});

chrome.contextMenus.onClicked.addListener(async (info, tab) => {
  if (info.menuItemId === 'ia-selection' && info.selectionText) {
    return openResults(info.selectionText.trim().slice(0, 150), null, tab);
  }
  if (info.menuItemId === 'ia-page' && tab) {
    let product = null;
    try {
      const r = await chrome.tabs.sendMessage(tab.id, { type: 'ia:getProduct' });
      product = r && r.info;
    } catch (e) { /* içerik betiği yok */ }
    const q = (product && (product.query || product.name)) || (tab.title || '').slice(0, 120);
    return openResults(q, product, tab);
  }
});

chrome.omnibox.setDefaultSuggestion({ description: 'İndirim Avcısı ile ara: %s' });
chrome.omnibox.onInputEntered.addListener((text) => {
  chrome.tabs.create({ url: resultsUrl(text.trim()) });
});

chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
  if (!msg) return;
  if (msg.type === 'ia:product' && sender.tab) {
    const tabId = sender.tab.id;
    if (msg.isProduct) {
      chrome.action.setBadgeText({ tabId, text: '₺' }).catch(() => {});
      chrome.action.setBadgeBackgroundColor({ tabId, color: '#E8461E' }).catch(() => {});
      chrome.action.setTitle({ tabId, title: 'İndirim Avcısı — “' + (msg.info.name || '').slice(0, 60) + '” için en ucuzunu bul' }).catch(() => {});
    } else {
      chrome.action.setBadgeText({ tabId, text: '' }).catch(() => {});
      chrome.action.setTitle({ tabId, title: 'İndirim Avcısı' }).catch(() => {});
    }
    return;
  }
  if (msg.type === 'ia:openResults') {
    openResults(msg.q, msg.ctx, sender.tab).then(() => sendResponse({ ok: true }));
    return true;
  }
});
