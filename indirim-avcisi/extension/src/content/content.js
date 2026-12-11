/*
 * İndirim Avcısı — içerik betiği.
 * • Açık sayfanın bir ürün sayfası olup olmadığını tespit eder (simgede ₺ rozeti çıkar).
 * • Açılır pencere isteyince ürün bilgisini ve sayfadaki kampanya metinlerini verir.
 * • "Uygula" denince sayfadaki kupon alanını bulup kodu yazar ve yanındaki "Uygula" düğmesine basar.
 *   Sipariş/ödeme düğmelerine asla dokunmaz; uygun düğme yoksa sadece kodu alana yazar.
 */
(function () {
  'use strict';
  if (window.__indirimAvcisi) return;
  window.__indirimAvcisi = true;
  const X = globalThis.IA && globalThis.IA.extract;
  if (!X) return;

  let lastUrl = '';
  let lastSent = '';

  function detect(full) {
    try {
      return X.extractProductInfo(document, location.href, { campaigns: !!full });
    } catch (e) {
      return null;
    }
  }

  function report() {
    const info = detect(false);
    const isProduct = !!(info && info.name && (info.confidence >= 2 || (info.confidence >= 1 && info.price)));
    const key = location.href + '|' + (isProduct ? info.name : '');
    if (key === lastSent) return;
    lastSent = key;
    try {
      chrome.runtime.sendMessage({
        type: 'ia:product',
        isProduct,
        info: isProduct ? { name: info.name, query: info.query, price: info.price, currency: info.currency, site: info.site, url: info.url, image: info.image } : null,
      }).catch(() => {});
    } catch (e) { /* eklenti yeniden yüklendi */ }
  }

  function watchUrl() {
    if (location.href !== lastUrl) {
      lastUrl = location.href;
      setTimeout(report, 1500);
    }
  }
  report();
  setInterval(watchUrl, 2000);

  // ------------------------------------------------------------------ kupon alanı
  const STRONG_RE = /(coupon|kupon|promo|voucher|indirim\s*kod|discount|promosyon|hediye\s*çeki|hediye\s*ceki|gift\s*card|kampanya\s*kod|redeem)/i;
  const WEAK_RE = /\bcode\b|\bkod\b|kodu/i;
  const BAD_RE = /(zip|postal|posta\s*kod|cvv|cvc|security|güvenlik|guvenlik|sms|otp|doğrulama|dogrulama|verification|phone|telefon|card.?number|kart.?no|captcha|search|arama|email|e-posta|password|şifre|sifre|vergi|kimlik|address|adres|iban)/i;
  const TOGGLE_RE = /(kupon|indirim kodu|promosyon kodu|kampanya kodu|promo code|coupon|discount code|gift card|hediye çeki|kod ekle|kodunuz var|kod kullan|have a (promo|coupon|discount) code|add (a )?(promo|coupon|discount) code|enter (a )?(promo|coupon) code)/i;
  const APPLY_RE = /^(uygula|kullan|ekle|apply|redeem|use|use code|kodu uygula|kuponu uygula|kodu kullan|kuponu kullan|aktif et|tanımla)$/i;
  const DANGER_RE = /(sipariş|siparis|öde|ode\b|ödeme|odeme|satın al|satin al|place order|pay\b|payment|checkout|devam|continue|complete|tamamla|sepete|add to cart|confirm order|alışverişi tamamla)/i;
  const OK_RE = /(uygulandı|uygulandi|başarı|basari|applied|success|indirim tanımlandı|kazandınız|kazandiniz|kupon eklendi|kod eklendi)/i;
  const FAIL_RE = /(geçersiz|gecersiz|bulunamadı|bulunamadi|hatalı|hatali|süresi|suresi|invalid|not valid|expired|uygulanamadı|uygulanamadi|kullanılamaz|kullanilamaz|geçerli değil|gecerli degil|minimum|en az|isn't valid|doesn't exist|not applicable|cannot be applied)/i;

  const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

  function labelOf(el) {
    let t = '';
    if (el.id) {
      try { const l = document.querySelector('label[for="' + CSS.escape(el.id) + '"]'); if (l) t += ' ' + l.textContent; } catch (e) { /* yoksay */ }
    }
    const pl = el.closest('label');
    if (pl) t += ' ' + pl.textContent;
    return t;
  }

  function describe(el) {
    return [el.name, el.id, el.placeholder, el.getAttribute('aria-label'), el.getAttribute('class'), el.getAttribute('data-testid'), el.getAttribute('autocomplete'), labelOf(el)].filter(Boolean).join(' ');
  }

  function visible(el) {
    const r = el.getBoundingClientRect();
    if (r.width < 2 || r.height < 2) return false;
    const st = getComputedStyle(el);
    return st.visibility !== 'hidden' && st.display !== 'none' && st.opacity !== '0';
  }

  function findField() {
    const inputs = [...document.querySelectorAll('input:not([type]), input[type="text"], input[type="search"]')]
      .filter((i) => !i.disabled && !i.readOnly);
    const scored = [];
    for (const i of inputs) {
      const d = describe(i);
      let s = 0;
      if (STRONG_RE.test(d)) s = 3;
      else if (WEAK_RE.test(d) && !BAD_RE.test(d)) s = 1;
      if (!s) continue;
      if (BAD_RE.test(d) && s < 3) continue;
      if (visible(i)) s += 2;
      scored.push([s, i]);
    }
    scored.sort((a, b) => b[0] - a[0]);
    return scored.length ? scored[0][1] : null;
  }

  function findToggle() {
    // Önce gerçekten tıklanabilir öğeler, sonra yalnızca metin taşıyan (alt öğesi olmayan) span/div'ler
    const passes = [['a, button, [role="button"], summary, label', 3], ['span, div, p', 0]];
    for (const [sel, maxKids] of passes) {
      for (const el of document.querySelectorAll(sel)) {
        if (el.childElementCount > maxKids) continue;
        const t = (el.textContent || '').trim();
        if (t.length < 4 || t.length > 60) continue;
        if (TOGGLE_RE.test(t) && !DANGER_RE.test(t) && visible(el)) return el;
      }
    }
    return null;
  }

  function setValue(input, value) {
    input.focus();
    const proto = Object.getPrototypeOf(input);
    const desc = Object.getOwnPropertyDescriptor(proto, 'value') || Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value');
    desc.set.call(input, value);
    input.dispatchEvent(new Event('input', { bubbles: true }));
    input.dispatchEvent(new Event('change', { bubbles: true }));
    input.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true, key: 'a' }));
  }

  function findApplyButton(input) {
    let scope = input.parentElement;
    for (let depth = 0; depth < 6 && scope; depth++, scope = scope.parentElement) {
      const btns = scope.querySelectorAll('button, input[type="submit"], input[type="button"], [role="button"], a');
      for (const b of btns) {
        const t = ((b.value || '') + ' ' + (b.textContent || '') + ' ' + (b.getAttribute('aria-label') || '')).trim().replace(/\s+/g, ' ');
        if (!t || t.length > 40 || DANGER_RE.test(t)) continue;
        if (APPLY_RE.test(t) || /uygula|apply|redeem/i.test(t)) {
          if (!b.disabled && visible(b)) return b;
        }
      }
      if (scope.tagName === 'FORM') break;
    }
    return null;
  }

  /** Kod alanının çevresindeki en kısa başarı/hata mesajını bulur. */
  function feedback(input) {
    let scope = input.parentElement;
    for (let i = 0; i < 5 && scope && scope.parentElement; i++) scope = scope.parentElement;
    scope = scope || document.body;
    let ok = null;
    let fail = null;
    for (const el of scope.querySelectorAll('*')) {
      if (el.children.length > 3 || /^(SCRIPT|STYLE|NOSCRIPT|TEMPLATE)$/.test(el.tagName)) continue;
      const t = (el.textContent || '').replace(/\s+/g, ' ').trim();
      if (!t || t.length > 160 || !visible(el)) continue;
      if (FAIL_RE.test(t)) { if (!fail || t.length < fail.length) fail = t; } else if (OK_RE.test(t)) { if (!ok || t.length < ok.length) ok = t; }
    }
    if (fail) return { applied: false, message: fail };
    if (ok) return { applied: true, message: ok };
    return { applied: null, message: '' };
  }

  async function applyCoupon(code) {
    let input = findField();
    if (!input || !visible(input)) {
      const tg = findToggle();
      if (tg) { tg.click(); await sleep(800); input = findField() || input; }
    }
    if (!input) return { ok: false, message: 'Bu sayfada kupon/indirim kodu alanı bulunamadı. Sepet veya ödeme sayfasında tekrar deneyin.' };
    input.scrollIntoView({ block: 'center', behavior: 'smooth' });
    const before = feedback(input);
    setValue(input, code);
    await sleep(200);
    const btn = findApplyButton(input);
    if (!btn) return { ok: true, applied: null, message: 'Kod alana yazıldı. Sayfadaki "Uygula" düğmesine siz basın.' };
    btn.click();
    await sleep(2500);
    const after = feedback(input);
    if (after.applied === true && before.applied !== true) return { ok: true, applied: true, message: after.message || 'Kod uygulandı görünüyor.' };
    // Önceden de sayfada duran bir uyarı (ör. "en az 500 TL") yeni bir ret sayılmaz
    if (after.applied === false && !(before.applied === false && before.message === after.message)) return { ok: true, applied: false, message: after.message || 'Kod kabul edilmedi.' };
    return { ok: true, applied: null, message: 'Kod girildi ve "Uygula"ya basıldı. Sonucu sayfada kontrol edin.' };
  }

  chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
    if (!msg || typeof msg.type !== 'string') return;
    if (msg.type === 'ia:getProduct') {
      const info = detect(true);
      sendResponse({ info, hasCouponField: !!findField() });
      return;
    }
    if (msg.type === 'ia:applyCoupon') {
      applyCoupon(String(msg.code || '')).then(sendResponse, (e) => sendResponse({ ok: false, message: String(e && e.message || e) }));
      return true;
    }
  });
})();
