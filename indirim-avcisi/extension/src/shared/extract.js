/*
 * İndirim Avcısı — sayfadan ürün/fiyat çıkarma motoru.
 * Klasik script (price.js'den sonra yüklenmeli). globalThis.IA.extract altında.
 *
 * Arama sonuç sayfaları için dört strateji dener ve en iyisini seçer:
 *   1) siteye özel ayrıştırıcı (Amazon, eBay)
 *   2) sayfaya gömülü JSON (Next.js/Nuxt/Redux state, window.X = {...})
 *   3) JSON-LD (schema.org Product / ItemList)
 *   4) DOM sezgisi (fiyat içeren kartları bulup başlık/link/görsel çıkarır)
 */
(function (g) {
  'use strict';
  const IA = (g.IA = g.IA || {});
  const P = IA.price;
  const U = IA.util;

  // ------------------------------------------------------------------ JSON yardımcıları
  const NAME_KEYS = ['name', 'title', 'productName', 'product_name', 'displayName', 'itemName', 'item_title', 'productTitle', 'shortName', 'fullName', 'productDisplayName', 'itemTitle'];
  const URL_KEYS = ['url', 'link', 'href', 'productUrl', 'product_url', 'uri', 'canonicalUrl', 'seoUrl', 'detailUrl', 'itemUrl', 'webUrl', 'productLink', 'pdpUrl', 'shareUrl', 'productDetailUrl', 'slug', 'path', 'itemWebUrl', 'viewItemURL'];
  const IMG_KEYS = ['image', 'imageUrl', 'image_url', 'img', 'imgUrl', 'thumbnail', 'thumbnailUrl', 'thumb', 'mainImage', 'picture', 'images', 'imageUrls', 'photo', 'imagePath', 'mediumImageUrl', 'productImage', 'imageSrc', 'mainImageUrl', 'galleryURL', 'media'];
  const CUR_KEYS = ['currency', 'priceCurrency', 'currencyCode', 'currencySymbol', 'currency_code'];
  const BRAND_KEYS = ['brand', 'brandName', 'brand_name', 'manufacturer'];
  const SELLER_KEYS = ['merchantName', 'sellerName', 'merchant', 'seller', 'storeName', 'shopName', 'merchantDisplayName'];

  const PRICE_KEY_RE = /(price|fiyat|amount|tutar)/i;
  // Fiyat olmayan "…price/amount" anahtarlarını elemek için anahtar kelimelere bölünür (discountedPrice ≠ count)
  const EXCL_EXACT = new Set(['id', 'ids', 'per', 'max', 'qty', 'vat', 'kdv', 'tax', 'fee', 'type', 'rate', 'tier', 'rule', 'step', 'label', 'level', 'curr', 'kg', 'gr', 'lt']);
  const EXCL_PREFIX = ['install', 'taksit', 'ship', 'cargo', 'kargo', 'deliver', 'point', 'puan', 'unit', 'count', 'currency', 'range', 'filter', 'bucket', 'threshold', 'limit', 'month', 'aylik', 'history', 'alert', 'saving', 'percent', 'ratio', 'diff', 'commission', 'stock', 'quantity', 'review', 'rating', 'weight', 'monthly', 'interval', 'minimum', 'maximum'];
  function excludedKey(k) {
    const words = String(k).replace(/([a-z0-9])([A-Z])/g, '$1 $2').toLowerCase().split(/[\s_\-.]+/).filter(Boolean);
    if (words.some((w) => EXCL_EXACT.has(w) || EXCL_PREFIX.some((p) => w.startsWith(p)))) return true;
    if (words.includes('discount') && words.some((w) => /^(amount|value|rate|percent|ratio)/.test(w))) return true;
    return false;
  }
  const OLD_KEY_RE = /(original|orgnl|listprice|list_price|old|market|regular|was|strike|retail|msrp|beforediscount|before|crossed|recommended|highprice)/i;
  const VALUE_KEY_RE = /^(value|amount|current|selling|sellingprice|sale|saleprice|discounted|discountedprice|final|finalprice|text|formatted|formattedprice|raw|price|min|lowprice|lowestprice|actual|display|displayprice)$/i;
  const PROMO_KEY_RE = /(promo|campaign|kampanya|coupon|kupon|badge|stamp|discountText|discountLabel|dealText|offerText|indirim|tag)/i;
  const FREE_SHIP_KEY_RE = /(freecargo|freeshipping|kargobedava|cargofree|isfreeshipping|freedelivery)/i;
  const IMG_EXT_RE = /\.(jpe?g|png|webp|avif|gif)(\?|$)/i;

  function firstString(obj, keys) {
    for (const k of keys) {
      const v = obj[k];
      if (typeof v === 'string' && v.trim()) return v.trim();
      if (v && typeof v === 'object' && !Array.isArray(v)) {
        for (const kk of ['name', 'text', 'value', 'title', 'displayName']) {
          if (typeof v[kk] === 'string' && v[kk].trim()) return v[kk].trim();
        }
      }
    }
    return null;
  }

  function amountFromValue(v) {
    if (typeof v === 'number') return v;
    if (typeof v !== 'string') return NaN;
    const s = v.trim();
    if (!s || s.length > 40) return NaN;
    const p = P.parsePrice(s);
    return p ? p.amount : NaN;
  }

  function collectPrices(o, depth, out, ctx) {
    if (!o || typeof o !== 'object' || depth > 3) return;
    for (const k of Object.keys(o)) {
      const v = o[k];
      const keyIsPrice = PRICE_KEY_RE.test(k) && !excludedKey(k);
      const keyIsOld = OLD_KEY_RE.test(k);
      if (v && typeof v === 'object') {
        if (Array.isArray(v)) {
          if (/^(offers|prices|priceInfo)$/i.test(k)) v.slice(0, 3).forEach((x) => collectPrices(x, depth + 1, out, ctx || 'cur'));
          continue;
        }
        if (keyIsPrice || /^(offers?|priceInfo|pricing|prices|sellingInfo)$/i.test(k)) {
          collectPrices(v, depth + 1, out, keyIsOld ? 'old' : ctx || 'cur');
        }
        continue;
      }
      if (!keyIsPrice && !(ctx && (VALUE_KEY_RE.test(k) || keyIsOld))) continue;
      if (excludedKey(k)) continue;
      const n = amountFromValue(v);
      if (!(n > 0) || n > 5e8) continue;
      out.push({
        amount: n,
        old: keyIsOld || ctx === 'old',
        currency: typeof v === 'string' ? P.detectCurrency(v, null) : null,
      });
    }
  }

  function pickImage(obj) {
    for (const k of IMG_KEYS) {
      let v = obj[k];
      if (Array.isArray(v)) v = v[0];
      if (v && typeof v === 'object') v = v.url || v.src || v.href || v.imageUrl || v.large || v.medium || v.original || v.contentUrl || null;
      if (typeof v === 'string' && v.length > 4 && (IMG_EXT_RE.test(v) || /\/(img|image|images|media|photo|product)/i.test(v) || /^https?:\/\//.test(v))) return v;
    }
    return null;
  }

  function pickUrl(obj) {
    for (const k of URL_KEYS) {
      const v = obj[k];
      if (typeof v !== 'string') continue;
      const s = v.trim();
      if (!s || IMG_EXT_RE.test(s)) continue;
      if (k === 'slug' || k === 'path') { if (s.startsWith('/') || /^https?:/.test(s)) return s; continue; }
      if (/^https?:\/\//.test(s) || s.startsWith('/') || /^[\w-]+(\/[\w.-]+)+/.test(s)) return s;
    }
    return null;
  }

  function pickPromos(obj) {
    const tags = new Set();
    const add = (s) => {
      if (typeof s !== 'string') return;
      const t = U.cleanText(s);
      if (t.length >= 3 && t.length <= 60 && /[a-zA-ZçğıöşüÇĞİÖŞÜ%]/.test(t) && !/^https?:/.test(t) && !/^[\w-]{20,}$/.test(t)) tags.add(t);
    };
    for (const k of Object.keys(obj)) {
      if (!PROMO_KEY_RE.test(k) || /id$|url|image|icon|color|type$/i.test(k)) continue;
      const v = obj[k];
      if (typeof v === 'string') add(v);
      else if (Array.isArray(v)) v.slice(0, 5).forEach((x) => (typeof x === 'string' ? add(x) : x && typeof x === 'object' && add(x.name || x.text || x.title || x.displayName || x.label)));
      else if (v && typeof v === 'object') add(v.name || v.text || v.title || v.displayName || v.label);
      if (tags.size >= 4) break;
    }
    for (const k of Object.keys(obj)) if (FREE_SHIP_KEY_RE.test(k) && obj[k] === true) tags.add('Kargo bedava');
    return [...tags];
  }

  /** JSON nesnesini ilan (listing) kaydına çevirir; ürün gibi değilse null. */
  function jsonToListing(obj) {
    if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return null;
    let title = firstString(obj, NAME_KEYS);
    if (!title || title.length < 3 || title.length > 400 || !/[a-zA-ZçğıöşüÇĞİÖŞÜ]{2}/.test(title)) return null;
    const prices = [];
    collectPrices(obj, 0, prices, null);
    const cur = prices.filter((p) => !p.old).map((p) => p.amount);
    const old = prices.filter((p) => p.old).map((p) => p.amount);
    const price = cur.length ? Math.min(...cur) : old.length ? Math.min(...old) : NaN;
    if (!(price > 0)) return null;
    const url = pickUrl(obj);
    const image = pickImage(obj);
    if (!url && !image) return null;
    const brand = firstString(obj, BRAND_KEYS);
    if (brand && brand.length < 40 && !U.normalize(title).includes(U.normalize(brand))) title = brand + ' ' + title;
    const oldPrice = old.length ? Math.max(...old) : cur.length > 1 ? Math.max(...cur) : null;
    const curStr = firstString(obj, CUR_KEYS) || (obj.price && typeof obj.price === 'object' && firstString(obj.price, CUR_KEYS));
    const currency = (curStr && (P.codeFor(curStr) || (/^[A-Z]{3}$/.test(curStr) ? curStr : null))) || (prices.find((p) => p.currency) || {}).currency || null;
    return {
      title: U.cleanText(title, 220),
      price,
      oldPrice: oldPrice && oldPrice > price * 1.005 ? oldPrice : null,
      currency,
      url,
      image,
      seller: firstString(obj, SELLER_KEYS),
      tags: pickPromos(obj),
    };
  }

  /** JSON ağacında ürün dizilerini arar. */
  function findProductsInJson(root, limit) {
    const groups = [];
    let visited = 0;
    const maxVisit = limit || 400000;
    (function walk(node, depth) {
      if (node == null || typeof node !== 'object' || depth > 16 || ++visited > maxVisit) return;
      if (Array.isArray(node)) {
        if (node.length && node.length <= 3000) {
          const flags = new Array(node.length);
          const prods = [];
          for (let i = 0; i < node.length; i++) {
            const el = node[i];
            const l = el && typeof el === 'object' && !Array.isArray(el) ? jsonToListing(el) : null;
            if (l) { prods.push(l); flags[i] = true; }
          }
          if (prods.length) groups.push(prods);
          for (let i = 0; i < node.length; i++) if (!flags[i]) walk(node[i], depth + 1);
          return;
        }
        for (const el of node) walk(el, depth + 1);
        return;
      }
      for (const k in node) {
        if (Object.prototype.hasOwnProperty.call(node, k)) walk(node[k], depth + 1);
      }
    })(root, 0);
    const big = groups.filter((gr) => gr.length >= 2);
    return [].concat(...(big.length ? big : groups));
  }

  // ------------------------------------------------------------------ gömülü JSON çıkarma
  function balanced(str, start) {
    const open = str[start];
    if (open !== '{' && open !== '[') return null;
    let depth = 0;
    let inStr = null;
    let escp = false;
    for (let i = start; i < str.length; i++) {
      const c = str[i];
      if (inStr) {
        if (escp) escp = false;
        else if (c === '\\') escp = true;
        else if (c === inStr) inStr = null;
        continue;
      }
      if (c === '"' || c === "'" || c === '`') { inStr = c; continue; }
      if (c === '{' || c === '[') depth++;
      else if (c === '}' || c === ']') {
        depth--;
        if (depth === 0) return str.slice(start, i + 1);
      }
    }
    return null;
  }

  function unescapeJsString(s) {
    return s.replace(/\\(u[0-9a-fA-F]{4}|x[0-9a-fA-F]{2}|.)/g, (m, e) => {
      if (e[0] === 'u' && e.length === 5) return String.fromCharCode(parseInt(e.slice(1), 16));
      if (e[0] === 'x' && e.length === 3) return String.fromCharCode(parseInt(e.slice(1), 16));
      return { n: '\n', t: '\t', r: '\r', b: '\b', f: '\f', '0': '\0' }[e] || e;
    });
  }

  function tryJson(s) {
    try { return JSON.parse(s); } catch (e) { return undefined; }
  }

  function jsonFromScriptText(txt) {
    const out = [];
    if (!txt || txt.length < 80 || txt.length > 8e6) return out;
    let attempts = 0;
    // JSON.parse("...") / JSON.parse('...')
    let idx = 0;
    while ((idx = txt.indexOf('JSON.parse(', idx)) !== -1 && attempts < 20) {
      attempts++;
      let i = idx + 11;
      while (txt[i] === ' ') i++;
      const q = txt[i];
      idx = i + 1;
      if (q !== '"' && q !== "'" && q !== '`') continue;
      let j = i + 1;
      let escp = false;
      for (; j < txt.length; j++) {
        if (escp) { escp = false; continue; }
        if (txt[j] === '\\') { escp = true; continue; }
        if (txt[j] === q) break;
      }
      const inner = unescapeJsString(txt.slice(i + 1, j));
      const v = tryJson(inner);
      if (v && typeof v === 'object') out.push(v);
      idx = j;
    }
    // atamalar: X = {...}  /  X = [...]  /  ({...})
    const re = /(?:=|\(|:\s*)\s*([{[])/g;
    let m;
    attempts = 0;
    while ((m = re.exec(txt)) && attempts < 60) {
      const start = m.index + m[0].length - 1;
      const chunk = balanced(txt, start);
      if (!chunk) break;
      if (chunk.length < 120) continue;
      attempts++;
      const v = tryJson(chunk);
      if (v && typeof v === 'object') {
        out.push(v);
        re.lastIndex = start + chunk.length; // iç içe tekrar denemeyelim
      }
    }
    return out;
  }

  function embeddedJson(doc) {
    const out = [];
    for (const s of doc.querySelectorAll('script')) {
      const type = (s.getAttribute('type') || '').toLowerCase();
      if (s.getAttribute('src')) continue;
      if (type.includes('ld+json')) continue;
      const txt = s.textContent || '';
      if (type.includes('json')) {
        const v = tryJson(txt.trim());
        if (v && typeof v === 'object') out.push(v);
        continue;
      }
      if (type && !/javascript|ecmascript|module|^text\/babel$/.test(type)) continue;
      out.push(...jsonFromScriptText(txt));
    }
    return out;
  }

  // ------------------------------------------------------------------ JSON-LD
  function ldNodes(doc) {
    const nodes = [];
    const push = (d) => {
      if (!d || typeof d !== 'object') return;
      if (Array.isArray(d)) return d.forEach(push);
      nodes.push(d);
      if (d['@graph']) push(d['@graph']);
      if (d.itemListElement) push(d.itemListElement);
      if (d.item && typeof d.item === 'object') push(d.item);
      if (d.mainEntity) push(d.mainEntity);
      if (d.hasVariant) push(d.hasVariant);
    };
    for (const s of doc.querySelectorAll('script[type="application/ld+json"]')) {
      const raw = (s.textContent || '').trim();
      let d = tryJson(raw);
      if (d === undefined) d = tryJson(raw.replace(/[\u0000-\u001f]+/g, ' '));
      push(d);
    }
    return nodes;
  }

  const isType = (n, t) => {
    const ty = n && n['@type'];
    return Array.isArray(ty) ? ty.some((x) => String(x).toLowerCase() === t) : String(ty || '').toLowerCase() === t;
  };

  function ldOffer(offers) {
    if (!offers) return {};
    const list = Array.isArray(offers) ? offers : [offers];
    let best = null;
    for (const o of list) {
      if (!o || typeof o !== 'object') continue;
      const inner = o.offers && !o.price && !o.lowPrice ? ldOffer(o.offers) : null;
      if (inner && inner.price) { if (!best || inner.price < best.price) best = inner; continue; }
      const spec = Array.isArray(o.priceSpecification) ? o.priceSpecification[0] : o.priceSpecification;
      const amt = P.parseNumber(o.price != null ? o.price : o.lowPrice != null ? o.lowPrice : spec && spec.price);
      if (!(amt > 0)) continue;
      const cand = {
        price: amt,
        currency: o.priceCurrency || (spec && spec.priceCurrency) || null,
        url: o.url || null,
        seller: o.seller && (o.seller.name || (typeof o.seller === 'string' ? o.seller : null)),
        availability: o.availability || null,
      };
      if (!best || cand.price < best.price) best = cand;
    }
    return best || {};
  }

  function ldImage(img) {
    if (!img) return null;
    if (Array.isArray(img)) return ldImage(img[0]);
    if (typeof img === 'object') return img.url || img.contentUrl || null;
    return String(img);
  }

  function ldProductToListing(n, base) {
    const name = typeof n.name === 'string' ? n.name : null;
    if (!name) return null;
    const off = ldOffer(n.offers);
    if (!(off.price > 0)) return null;
    let title = name;
    const brand = n.brand && (typeof n.brand === 'string' ? n.brand : n.brand.name);
    if (brand && !U.normalize(title).includes(U.normalize(brand))) title = brand + ' ' + title;
    return {
      title: U.cleanText(title, 220),
      price: off.price,
      oldPrice: null,
      currency: off.currency ? P.codeFor(off.currency) || off.currency : null,
      url: U.absUrl(n.url || off.url || n['@id'], base),
      image: U.absUrl(ldImage(n.image), base),
      seller: off.seller || null,
      tags: /OutOfStock|SoldOut/i.test(off.availability || '') ? ['Stokta yok'] : [],
      outOfStock: /OutOfStock|SoldOut/i.test(off.availability || ''),
    };
  }

  function fromJsonLd(doc, base) {
    const out = [];
    for (const n of ldNodes(doc)) {
      if (isType(n, 'product') || isType(n, 'productgroup') || (n.offers && n.name)) {
        const l = ldProductToListing(n, base);
        if (l) out.push(l);
      }
    }
    return out;
  }

  // ------------------------------------------------------------------ DOM sezgisi
  const SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'SVG', 'PATH', 'TEMPLATE', 'IFRAME', 'HEAD', 'META', 'LINK', 'SELECT', 'OPTION', 'BUTTON', 'INPUT', 'TEXTAREA', 'HTML', 'BODY']);
  const PRICE_CLASS_RE = /(price|fiyat|prc|amount|cost|tutar)/i;
  const OLD_CLASS_RE = /(old|orig|orgnl|strike|list-?price|prev|before|eski|crossed|was-?price|regular|initial|retail|line-?through|text-price|price--?del|discount-?from|market-?price|ilk-?fiyat)/i;
  const PRICE_CTX_EXCLUDE_RE = /(kargo|shipping|delivery|teslimat|üzeri|uzeri|ve üstü|taksit|aylık|aylik|\/\s?ay\b|per month|\/mo\b|a month|ay x|\d\s?x\s|\bx\s?\d|puan|points?\b|bonus|cashback|kazan|tasarruf|you save|save\s|kazanç|indirim tutar|kupon|coupon|limit|minimum|sepet tutar|order over|orders over|hediye çeki)/i;
  const BAD_TITLE_RE = /^(sepete ekle|add to (cart|basket)|hemen al|satın al|incele|ürünü incele|favorilere ekle|karşılaştır|buy now|view|details|daha fazla|tümünü gör|see more|sponsorlu|sponsored|reklam|ad)$/i;
  const TAG_RE = /(sepette|kupon|coupon|kargo bedava|ücretsiz kargo|bedava kargo|free shipping|free delivery|indirim|%\s?\d{1,2}|\d{1,2}\s?%|kampanya|fırsat|firsat|2\.? ?ürün|1 alana 1|\d al \d öde|hızlı teslimat|yarın kapında|bugün kargoda|deal|sale\b|\boff\b|prime|ikinci el|yenilenmiş|yenilenmis|refurbished|used|pre-owned|outlet|teşhir)/i;

  function ownText(el) {
    return U.cleanText(el.textContent || '');
  }

  function attrs(el) {
    return [el.getAttribute('class'), el.getAttribute('itemprop'), el.getAttribute('data-testid'), el.getAttribute('data-test-id'), el.getAttribute('data-test'), el.getAttribute('id')].filter(Boolean).join(' ');
  }

  function isOldPriceEl(el, stop) {
    let n = el;
    for (let i = 0; i < 4 && n && n !== stop; i++, n = n.parentElement) {
      const tag = n.tagName;
      if (tag === 'DEL' || tag === 'S' || tag === 'STRIKE') return true;
      const a = attrs(n);
      if (a && OLD_CLASS_RE.test(a)) return true;
      const st = n.getAttribute && n.getAttribute('style');
      if (st && /line-through/i.test(st)) return true;
      if (n.getAttribute && n.getAttribute('data-a-strike') === 'true') return true;
    }
    return false;
  }

  function imgSrc(img, base) {
    if (!img) return null;
    const cands = [img.getAttribute('data-src'), img.getAttribute('data-original'), img.getAttribute('data-lazy'), img.getAttribute('data-lazy-src'), img.getAttribute('src')];
    const srcset = img.getAttribute('srcset') || img.getAttribute('data-srcset');
    if (srcset) cands.push(srcset.split(',')[0].trim().split(/\s+/)[0]);
    for (const c of cands) {
      if (c && !c.startsWith('data:') && c.length > 5) return U.absUrl(c, base);
    }
    return null;
  }

  function findTitle(card) {
    const tries = [];
    const q = (sel) => { try { return [...card.querySelectorAll(sel)]; } catch (e) { return []; } };
    q('[itemprop="name"]').forEach((e) => tries.push(e.getAttribute('content') || e.textContent));
    q('[class*="title" i], [class*="name" i], [class*="baslik" i], [class*="desc" i], [data-testid*="title" i], [data-testid*="name" i]').forEach((e) => {
      if (PRICE_CLASS_RE.test(attrs(e)) || /brand|marka|seller|satici|store/i.test(attrs(e))) return;
      const txt = U.cleanText(e.textContent || '');
      if (/(…|\.\.\.)$/.test(txt)) {
        const full = e.getAttribute('title') || (e.querySelector('[title]') && e.querySelector('[title]').getAttribute('title'));
        if (full && full.length > txt.length - 2) { tries.push(full); return; }
      }
      tries.push(txt);
    });
    q('h1,h2,h3,h4,h5,h6').forEach((e) => tries.push(e.textContent));
    q('a[title]').forEach((e) => tries.push(e.getAttribute('title')));
    if (card.getAttribute && card.getAttribute('title')) tries.push(card.getAttribute('title'));
    q('img[alt]').forEach((e) => tries.push(e.getAttribute('alt')));
    const anchors = q('a').map((a) => a.textContent).sort((a, b) => (b || '').length - (a || '').length);
    if (anchors[0]) tries.push(anchors[0]);
    for (const t of tries) {
      const s = U.cleanText(t || '');
      if (s.length < 4 || s.length > 300) continue;
      if (!/[a-zA-ZçğıöşüÇĞİÖŞÜ]{2}/.test(s)) continue;
      if (BAD_TITLE_RE.test(s)) continue;
      const pr = P.findPrices(s);
      if (pr.length && pr[0].raw.length > s.length * 0.5) continue;
      return U.cleanText(s, 220);
    }
    return null;
  }

  function cardTags(card, title) {
    const tags = new Set();
    const els = card.querySelectorAll('span,div,p,em,strong,b,small,i,label,li');
    for (const el of els) {
      if (el.childElementCount > 2) continue;
      const t = ownText(el);
      if (t.length < 3 || t.length > 48 || t === title) continue;
      if (!TAG_RE.test(t)) continue;
      if (/^[\d.,\s]+(tl|₺)?$/i.test(t)) continue;
      tags.add(t);
      if (tags.size >= 5) break;
    }
    return [...tags];
  }

  function linkInfo(card, base) {
    const anchors = [];
    const own = card.closest ? card.closest('a[href]') : null;
    if (own) anchors.push(own);
    card.querySelectorAll('a[href]').forEach((a) => anchors.push(a));
    const counts = new Map();
    for (const a of anchors) {
      const u = U.absUrl(a.getAttribute('href'), base);
      if (!u || /^(mailto|tel):/.test(u)) continue;
      const w = (a.textContent || '').trim().length + (a.querySelector('img') ? 40 : 0) + 1;
      counts.set(u, (counts.get(u) || 0) + w);
    }
    let best = null;
    let bw = -1;
    for (const [u, w] of counts) if (w > bw) { best = u; bw = w; }
    return best;
  }

  function fromDom(doc, base, fallbackCurrency) {
    const body = doc.body || doc.documentElement;
    if (!body) return [];
    const cands = [];
    const all = body.querySelectorAll('*');
    for (let i = 0; i < all.length; i++) {
      const el = all[i];
      if (SKIP_TAGS.has(el.tagName)) continue;
      if (el.closest && el.closest('script,style,noscript,header nav,footer')) continue;
      const raw = el.textContent;
      if (!raw || raw.length > 90) continue;
      const t = U.cleanText(raw);
      if (t.length > 60 || !/\d/.test(t)) continue;
      const a = attrs(el);
      const priceClass = PRICE_CLASS_RE.test(a) || el.getAttribute('itemprop') === 'price';
      let found = P.findPrices(t, fallbackCurrency, { requireCurrency: !priceClass });
      if (!found.length && el.getAttribute('itemprop') === 'price') {
        const c = P.parsePrice(el.getAttribute('content'), fallbackCurrency);
        if (c) found = [{ amount: c.amount, currency: c.currency, raw: t }];
      }
      if (!found.length) continue;
      cands.push({ el, prices: found, text: t });
    }
    // yalnız "en içteki" eşleşmeleri tut
    const candSet = new Set(cands.map((c) => c.el));
    const minimal = cands.filter((c) => {
      for (const o of candSet) if (o !== c.el && c.el.contains(o)) return false;
      return true;
    });

    const linkCache = new Map();
    const distinctLinks = (el) => {
      if (linkCache.has(el)) return linkCache.get(el);
      const set = new Set();
      for (const a of el.querySelectorAll('a[href]')) {
        const h = a.getAttribute('href');
        if (h && h !== '#' && !h.startsWith('javascript:')) set.add(h.split('#')[0]);
        if (set.size > 3) break;
      }
      linkCache.set(el, set.size);
      return set.size;
    };
    const priceCount = (el) => {
      let n = 0;
      for (const c of minimal) if (el.contains(c.el)) n++;
      return n;
    };

    const cards = new Map();
    for (const c of minimal) {
      let node = c.el;
      for (let d = 0; d < 12; d++) {
        const parent = node.parentElement;
        if (!parent || parent === body || parent.tagName === 'BODY') break;
        if (distinctLinks(parent) > 2) break;
        if (priceCount(parent) > 4) break;
        node = parent;
      }
      if (!cards.has(node)) cards.set(node, []);
      cards.get(node).push(c);
    }

    const listings = [];
    for (const [card, pcs] of cards) {
      const title = findTitle(card);
      if (!title) continue;
      const url = linkInfo(card, base);
      let current = [];
      const old = [];
      let sepette = false;
      let currency = null;
      for (const pc of pcs) {
        const prev = pc.el.previousElementSibling ? ownText(pc.el.previousElementSibling).slice(-30) : '';
        const ctx = prev + ' ' + pc.text;
        const a = attrs(pc.el);
        if (PRICE_CTX_EXCLUDE_RE.test(ctx) || /install|taksit|ship|kargo|unit-?price|per-?unit/i.test(a)) continue;
        if (/sepet/i.test(ctx)) sepette = true;
        const isOld = isOldPriceEl(pc.el, card);
        for (const p of pc.prices) {
          (isOld ? old : current).push(p.amount);
          if (p.currency && p.hasCurrency !== false) currency = currency || p.currency;
        }
      }
      if (!current.length && old.length) { current = old.splice(0); }
      if (!current.length) continue;
      const price = Math.min(...current);
      const allOld = old.concat(current.filter((x) => x > price * 1.01));
      const oldPrice = allOld.length ? Math.max(...allOld) : null;
      const tags = cardTags(card, title);
      if (sepette && !tags.some((t) => /sepet/i.test(t))) tags.unshift('Sepette fiyat');
      listings.push({
        title,
        price,
        oldPrice: oldPrice && oldPrice > price * 1.005 && oldPrice < price * 20 ? oldPrice : null,
        currency: currency || fallbackCurrency || null,
        url,
        image: imgSrc(card.querySelector('img'), base),
        seller: null,
        tags,
        _sig: card.tagName + '.' + String(card.getAttribute('class') || '').split(/\s+/).slice(0, 2).join('.').replace(/\d+/g, ''),
      });
    }
    // aynı yapıdaki (kart) gruplarını tercih et
    const sigCount = new Map();
    listings.forEach((l) => sigCount.set(l._sig, (sigCount.get(l._sig) || 0) + 1));
    const multi = listings.filter((l) => sigCount.get(l._sig) >= 2);
    const chosen = multi.length >= 2 ? multi.concat(listings.filter((l) => sigCount.get(l._sig) < 2 && l.url && l.image)) : listings;
    chosen.forEach((l) => delete l._sig);
    return chosen;
  }

  // ------------------------------------------------------------------ siteye özel
  function amazon(doc, base, cur) {
    const out = [];
    const origin = new URL(base).origin;
    for (const el of doc.querySelectorAll('[data-component-type="s-search-result"], div.s-result-item[data-asin]')) {
      const asin = el.getAttribute('data-asin');
      if (!asin) continue;
      const titleEl = el.querySelector('h2 span, h2 a span, h2, [data-cy="title-recipe"] span');
      const title = U.cleanText((el.querySelector('h2') && el.querySelector('h2').getAttribute('aria-label')) || (titleEl && titleEl.textContent) || '');
      if (!title) continue;
      const priceEl = el.querySelector('.a-price:not(.a-text-price) .a-offscreen') || el.querySelector('.a-price .a-offscreen');
      const p = priceEl ? P.parsePrice(priceEl.textContent, cur) : null;
      if (!p) continue;
      const oldEl = el.querySelector('.a-price.a-text-price .a-offscreen, [data-a-strike="true"] .a-offscreen');
      const o = oldEl ? P.parsePrice(oldEl.textContent, cur) : null;
      const tags = [];
      const coupon = el.querySelector('.s-coupon-unclipped, .s-coupon-clipped, [data-component-type="s-coupon-component"]');
      if (coupon) tags.push(U.cleanText(coupon.textContent, 50));
      if (/sponsor/i.test(el.textContent.slice(0, 400))) tags.push('Sponsorlu');
      if (el.querySelector('i.a-icon-prime, .s-prime')) tags.push('Prime');
      const badge = el.querySelector('.a-badge-text');
      if (badge) tags.push(U.cleanText(badge.textContent, 40));
      const used = el.querySelector('[data-cy="secondary-offer-recipe"]');
      out.push({
        title: U.cleanText(title, 220),
        price: p.amount,
        oldPrice: o && o.amount > p.amount ? o.amount : null,
        currency: p.currency || cur,
        url: origin + '/dp/' + asin,
        image: imgSrc(el.querySelector('img.s-image'), base),
        seller: null,
        tags: tags.filter(Boolean),
        _used: used ? U.cleanText(used.textContent, 60) : null,
      });
    }
    return out;
  }

  function ebay(doc, base, cur) {
    const out = [];
    for (const el of doc.querySelectorAll('li.s-item, li.s-card, .srp-results > li')) {
      const tEl = el.querySelector('.s-item__title, .s-card__title, [role="heading"]');
      const title = U.cleanText(tEl ? tEl.textContent : '').replace(/^(New Listing|Yeni ilan)\s*/i, '').replace(/Opens in a new window or tab$/i, '').trim();
      if (!title || /^shop on ebay$/i.test(title)) continue;
      const pEl = el.querySelector('.s-item__price, .s-card__price');
      const p = pEl ? P.parsePrice(pEl.textContent, cur) : null;
      if (!p) continue;
      const a = el.querySelector('a.s-item__link, a.su-link, a[href*="/itm/"]');
      const url = a ? U.absUrl(a.getAttribute('href'), base) : null;
      const tags = [];
      const cond = el.querySelector('.SECONDARY_INFO, .s-card__subtitle');
      if (cond) tags.push(U.cleanText(cond.textContent, 40));
      const ship = el.querySelector('.s-item__shipping, .s-item__logisticsCost');
      if (ship) tags.push(U.cleanText(ship.textContent, 50));
      const oldEl = el.querySelector('.s-item__trending-price .STRIKETHROUGH, .STRIKETHROUGH, .s-card__price--strikethrough');
      const o = oldEl ? P.parsePrice(oldEl.textContent, cur) : null;
      out.push({
        title: U.cleanText(title, 220),
        price: p.amount,
        oldPrice: o && o.amount > p.amount ? o.amount : null,
        currency: p.currency || cur,
        url: url ? url.split('?')[0] : null,
        image: imgSrc(el.querySelector('img'), base),
        seller: null,
        tags,
      });
    }
    return out;
  }

  /** Bing Alışveriş: tek sayfada birçok mağazanın teklifini satıcı adıyla verir. */
  function bingshop(doc, base, cur) {
    const out = [];
    for (const el of doc.querySelectorAll('li.br-item, .br-item')) {
      const tEl = el.querySelector('.br-title span[title]') || el.querySelector('.br-title, .br-offTtl');
      const title = U.cleanText((tEl && (tEl.getAttribute('title') || tEl.textContent)) || (el.querySelector('img[alt]') || { getAttribute: () => '' }).getAttribute('alt'));
      if (!title) continue;
      const pEl = el.querySelector('.br-price .pd-price, .pd-price, .br-offPrice, .br-price');
      const p = pEl ? P.parsePrice(pEl.textContent, cur) : null;
      if (!p) continue;
      const oEl = el.querySelector('.br-pdOfferPrice, .br-standardPriceDemoted');
      const o = oEl ? P.parsePrice(oEl.textContent, cur) : null;
      const a = el.querySelector('a.br-titlelink, a.br-offLink, a.l2-crd-clck, a[href*="/ck/a"]');
      const sEl = el.querySelector('.br-sellerName .br-seller, .br-sellerName, .br-offSlr');
      const tags = [];
      const badge = el.querySelector('.br-newbadge');
      if (badge) tags.push(U.cleanText(badge.textContent, 30));
      const ship = el.querySelector('.br-freeShippingContainer');
      if (ship && U.cleanText(ship.textContent)) tags.push(U.cleanText(ship.textContent, 40));
      const cpn = el.querySelector('.br-couponsFreeGrid');
      if (cpn && U.cleanText(cpn.textContent)) tags.push(U.cleanText(cpn.textContent, 50));
      out.push({
        title: U.cleanText(title, 220),
        price: p.amount,
        oldPrice: o && o.amount > p.amount ? o.amount : null,
        currency: p.currency || cur,
        url: a ? U.decodeBingUrl(a.getAttribute('href'), base) : null,
        image: imgSrc(el.querySelector('img'), base),
        seller: sEl ? U.cleanText(sEl.textContent, 60) : null,
        tags,
      });
    }
    return out;
  }

  const SITE_PARSERS = { amazon, ebay, bingshop };

  // ------------------------------------------------------------------ ana giriş
  function finalize(list, base, opts) {
    const seen = new Set();
    const out = [];
    for (const l of list) {
      if (!l || !(l.price > 0) || !l.title) continue;
      l.url = U.absUrl(l.url, opts.urlBase || base);
      if (l.image && opts.imageBase && l.image.startsWith('/') && !l.image.startsWith('//')) l.image = opts.imageBase.replace(/\/$/, '') + l.image;
      l.image = U.absUrl(l.image, base);
      l.currency = l.currency || opts.currency || null;
      l.tags = (l.tags || []).filter(Boolean).slice(0, 6);
      const key = (l.url || '') + '|' + U.normalize(l.title) + '|' + l.price;
      if (seen.has(key)) continue;
      seen.add(key);
      out.push(l);
      if (out.length >= (opts.max || 60)) break;
    }
    return out;
  }

  /**
   * Bir arama sonuç sayfasından ürün listesi çıkarır.
   * @param {Document} doc
   * @param {string} pageUrl
   * @param {{currency?:string, parser?:string, max?:number, urlBase?:string, imageBase?:string}} opts
   * @returns {{listings: object[], strategy: string}}
   */
  function extractListings(doc, pageUrl, opts) {
    opts = opts || {};
    const cur = opts.currency || null;
    const tries = [];
    if (opts.parser && SITE_PARSERS[opts.parser]) {
      try { tries.push(['site', SITE_PARSERS[opts.parser](doc, pageUrl, cur)]); } catch (e) { /* yoksay */ }
      if (tries[0] && tries[0][1].length >= 1) return { listings: finalize(tries[0][1], pageUrl, opts), strategy: 'site' };
    }
    try {
      const blobs = embeddedJson(doc);
      let items = [];
      for (const b of blobs) items = items.concat(findProductsInJson(b));
      tries.push(['json', items]);
    } catch (e) { /* yoksay */ }
    try { tries.push(['jsonld', fromJsonLd(doc, pageUrl)]); } catch (e) { /* yoksay */ }
    let best = ['none', []];
    const score = (arr) => arr.filter((x) => x.url).length * 2 + arr.length;
    for (const t of tries) if (score(t[1]) > score(best[1])) best = t;
    if (score(best[1]) < 8 || !opts.skipDom) {
      try {
        const dom = fromDom(doc, pageUrl, cur);
        if (score(dom) > score(best[1]) * 1.3) best = ['dom', dom];
      } catch (e) { /* yoksay */ }
    }
    return { listings: finalize(best[1], pageUrl, opts), strategy: best[0] };
  }

  /** JSON yanıtı (API) içinden ürünleri çıkarır. */
  function extractListingsFromJson(json, pageUrl, opts) {
    opts = opts || {};
    return { listings: finalize(findProductsInJson(json), pageUrl, opts), strategy: 'api' };
  }

  // ------------------------------------------------------------------ engel tespiti
  const BLOCK_RE = /(Attention Required! \| Cloudflare|cf-browser-verification|cf-chl-|challenge-platform|Just a moment\.\.\.|Robot Check|Bot Detection|Access Denied|Pardon Our Interruption|px-captcha|_Incapsula_Resource|Request unsuccessful|captcha-delivery|datadome|Güvenlik doğrulaması|Lütfen robot olmadığınızı|Enter the characters you see below|api-services-support@amazon|validateCaptcha|Erişim engellendi|Sorry, you have been blocked)/i;
  function detectBlock(html, status) {
    if (status === 403 || status === 429 || status === 503) return true;
    if (!html) return false;
    const head = html.length > 400000 ? html.slice(0, 200000) : html;
    if (html.length < 150000 && BLOCK_RE.test(head)) return true;
    return /<title>\s*(Just a moment|Attention Required|Robot Check|Access Denied)/i.test(head);
  }

  // ------------------------------------------------------------------ ürün sayfası tespiti
  const NAME_SUFFIX_RE = /\s*([|–—-]\s*[^|–—-]{2,40}|\s+(Fiyatı|Fiyatları|Fiyat|Özellikleri|Yorumları|Modelleri)\b.*)$/i;

  function cleanProductName(name, siteName) {
    if (!name) return '';
    let s = U.cleanText(name)
      .replace(/^Amazon\.[\w.]+\s*:\s*/i, '')
      .replace(/\s*:\s*Amazon\.[\w.]+.*$/i, '')
      .replace(/\s*(?:[|–—]|\s-\s)\s*(Trendyol|Hepsiburada|n11|N11|Amazon[\w.]*|Teknosa|MediaMarkt|Vatan Bilgisayar|Çiçeksepeti|Pazarama|PttAVM|eBay|AliExpress)\b.*$/i, '')
      .replace(/\s+(Fiyatı|Fiyatları)(,|\s|$).*$/i, '');
    if (siteName) s = s.replace(new RegExp('\\s*[|–—-]\\s*' + siteName.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '.*$', 'i'), '');
    return s.trim();
  }

  /** Ürün adından arama sorgusu üretir (parantezleri ve gereksiz ekleri atar, ~9 kelime). */
  function buildQuery(name, brand) {
    let s = U.cleanText(name || '')
      .replace(/\([^)]*\)|\[[^\]]*\]|\{[^}]*\}/g, ' ')
      .replace(/\b(resmi distribütör|distribütör garantili|ithalatçı garantili|türkiye garantili|apple türkiye garantili|garantili|orijinal|original|ücretsiz kargo|hızlı kargo|aynı gün kargo|kampanyalı|indirimli|yeni sezon|official|authentic)\b/gi, ' ')
      .replace(/[,;|/]+/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
    if (brand && !U.normalize(s).startsWith(U.normalize(brand)) && !U.normalize(s).includes(U.normalize(brand))) s = brand + ' ' + s;
    const words = s.split(' ').filter(Boolean);
    return words.slice(0, 9).join(' ');
  }

  const CAMPAIGN_RE = /(sepette|%\s?\d{1,2}\s*(indirim|off)|\d{1,2}\s?%\s*(indirim|off)|\d+\s?(tl|₺)\s*(indirim|kupon)|kupon|kargo bedava|ücretsiz kargo|bedava kargo|\d\s?al\s?\d\s?öde|2\.\s?ürün|kampanya|peşin fiyatına|taksit|coupon|promo code|free shipping|\bsave \$?\d+|\d+% off|deal of the day|lightning deal|fırsat)/i;

  function pageCampaigns(doc) {
    const out = new Set();
    const body = doc.body;
    if (!body) return [];
    const els = body.querySelectorAll('span,div,p,a,strong,b,li,label,small,em');
    for (const el of els) {
      if (el.childElementCount > 3) continue;
      if (el.closest('script,style,noscript,footer,nav,header')) continue;
      const t = U.cleanText(el.textContent || '');
      if (t.length < 6 || t.length > 90) continue;
      if (!CAMPAIGN_RE.test(t)) continue;
      out.add(t);
      if (out.size >= 30) break;
    }
    const arr = [...out];
    // kapsayan uzun metinleri at, kısa ve öz olanları tut
    return arr.filter((t) => !arr.some((o) => o !== t && t.includes(o) && t.length > o.length + 25)).slice(0, 12);
  }

  /** Tek bir ürün sayfasındaki ürünü tespit eder. */
  function extractProductInfo(doc, url, opts) {
    opts = opts || {};
    const meta = (sel) => {
      const el = doc.querySelector(sel);
      return el ? (el.getAttribute('content') || '').trim() : '';
    };
    const siteName = meta('meta[property="og:site_name"]') || U.hostOf(url);
    const info = { url, site: siteName, host: U.hostOf(url), name: '', brand: '', price: null, currency: null, gtin: '', sku: '', image: '', confidence: 0, source: '' };

    const ld = ldNodes(doc).filter((n) => isType(n, 'product') || isType(n, 'productgroup'));
    if (ld.length) {
      const n = ld[0];
      info.name = typeof n.name === 'string' ? n.name : '';
      info.brand = n.brand ? (typeof n.brand === 'string' ? n.brand : n.brand.name || '') : '';
      info.gtin = String(n.gtin13 || n.gtin || n.gtin12 || n.gtin14 || n.gtin8 || '');
      info.sku = String(n.mpn || n.sku || '');
      info.image = U.absUrl(ldImage(n.image), url) || '';
      let off = ldOffer(n.offers);
      if (!off.price && n.hasVariant) off = ldOffer([].concat(n.hasVariant).map((v) => v.offers).filter(Boolean));
      if (off.price) { info.price = off.price; info.currency = off.currency ? P.codeFor(off.currency) || off.currency : null; }
      info.confidence = 3;
      info.source = 'json-ld';
    }
    const ogType = meta('meta[property="og:type"]');
    const metaPrice = meta('meta[property="product:price:amount"], meta[property="og:price:amount"], meta[itemprop="price"], meta[name="twitter:data1"]');
    const metaCur = meta('meta[property="product:price:currency"], meta[property="og:price:currency"], meta[itemprop="priceCurrency"]');
    if (!info.name) {
      const md = doc.querySelector('[itemtype*="schema.org/Product"] [itemprop="name"]');
      if (md) { info.name = md.getAttribute('content') || md.textContent; info.confidence = Math.max(info.confidence, 2); info.source = info.source || 'microdata'; }
    }
    if (!info.name && (/product/i.test(ogType) || metaPrice)) {
      info.name = meta('meta[property="og:title"]');
      info.confidence = Math.max(info.confidence, 2);
      info.source = info.source || 'opengraph';
    }
    if (!info.price && metaPrice) {
      const p = P.parsePrice(metaPrice, P.codeFor(metaCur) || metaCur || null);
      if (p) { info.price = p.amount; info.currency = p.currency; }
    }
    if (!info.price) {
      const ip = doc.querySelector('[itemprop="price"]');
      if (ip) {
        const p = P.parsePrice(ip.getAttribute('content') || ip.textContent, null);
        if (p) { info.price = p.amount; info.currency = p.currency || info.currency; }
      }
    }
    if (!info.name) {
      const h1 = doc.querySelector('h1');
      const looksProductUrl = /\/dp\/|\/gp\/product|-p-\d+|-p-[a-z0-9]+|\/urun\/|\/product\/|\/p\/|\/itm\/|\/item\/|-pm-|HBC|\/[a-z0-9-]+-\d{5,}/i.test(url);
      if (h1 && looksProductUrl) {
        info.name = h1.textContent;
        info.confidence = 1;
        info.source = 'h1';
        if (!info.price) {
          // h1'in yakınındaki ilk fiyat
          let n = h1.parentElement;
          for (let i = 0; i < 5 && n && !info.price; i++, n = n.parentElement) {
            const found = P.findPrices(U.cleanText(n.textContent || '').slice(0, 2000));
            if (found.length) { info.price = found[0].amount; info.currency = found[0].currency; }
          }
        }
      }
    }
    info.name = cleanProductName(info.name, siteName);
    if (!info.image) info.image = U.absUrl(meta('meta[property="og:image"]'), url) || '';
    info.query = buildQuery(info.name, info.brand);
    info.campaigns = opts.campaigns === false ? [] : pageCampaigns(doc);
    if (!info.name) info.confidence = 0;
    return info;
  }

  IA.extract = {
    extractListings,
    extractListingsFromJson,
    extractProductInfo,
    findProductsInJson,
    jsonToListing,
    embeddedJson,
    jsonFromScriptText,
    fromJsonLd,
    fromDom,
    detectBlock,
    buildQuery,
    cleanProductName,
    pageCampaigns,
    balanced,
  };
})(typeof globalThis !== 'undefined' ? globalThis : this);
