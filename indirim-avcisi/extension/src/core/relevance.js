// İndirim Avcısı — sonuçların aranan ürünle ne kadar eşleştiğini puanlar.
// Amaç: "iPhone 15" ararken kılıfları, "Pro Max" ararken "Pro"yu ve yanlış hafızayı ayıklamak.

const norm = (s) => (globalThis.IA && globalThis.IA.util ? globalThis.IA.util.normalize(s) : String(s || '').toLowerCase());

const STOP = new Set(['ve', 'ile', 'icin', 'the', 'and', 'with', 'for', 'a', 'an', 'of', 'de', 'da', 'en', 'ucuz', 'fiyat', 'fiyati', 'fiyatlari', 'indirim', 'indirimli', 'kampanya', 'kampanyali', 'orijinal', 'yeni', 'new', 'satin', 'al', 'urun', 'model', 'modeli', 'adet', 'cok']);
const UNIT_RE = /^(gb|tb|mb|mah|w|watt|hz|inc|inch|cm|mm|ml|lt|kg|gr|mp|core|cekirdek)$/;
// Model/sürüm kelimeleri: sorguda varsa başlıkta da olmalı; sorguda yoksa başlıkta olması farklı ürün demek.
const VARIANT = new Set(['pro', 'max', 'plus', 'ultra', 'mini', 'lite', 'fe', 'se', 'air', 'neo', 'edge', 'slim', 'xl', 'xs', 'xr', 'prime', 'turbo', 'oled', 'promax']);
// Aksesuar/yan ürün belirten kökler (sorguda yoksa ceza)
const ACCESSORY = ['kilif', 'kapak', 'case', 'cover', 'koruyucu', 'protector', 'temperli', 'tempered', 'jelatin', 'film', 'sarj', 'charger', 'kablo', 'cable', 'adaptor', 'adapter', 'stand', 'tutucu', 'holder', 'mount', 'sticker', 'skin', 'kordon', 'kayis', 'strap', 'yedek', 'parca', 'replacement', 'uyumlu', 'compatible', 'aparat', 'kutusu', 'powerbank', 'canta', 'sleeve', 'silikon', 'silicone', 'pil', 'batarya', 'battery', 'lens koruma', 'kamera koruma', 'dummy', 'maket', 'replika', 'kartus', 'toner', 'filtre', 'refill', 'bileklik', 'zincir', 'askisi', 'icin', 'stick', 'flash bellek', 'otg'];
// Başlıkta birden çok telefon markası geçiyorsa genelde "uyumlu" aksesuardır
const BRANDS = ['samsung', 'apple', 'iphone', 'xiaomi', 'huawei', 'oppo', 'realme', 'google', 'pixel', 'lg', 'motorola', 'moto', 'oneplus', 'sony', 'nokia', 'honor', 'vivo', 'tecno', 'infinix', 'poco', 'redmi', 'asus', 'lenovo'];
const USED_RE = /\b(ikinci el|2 el|kullanilmis|used|pre owned|preowned|refurbished|yenilenmis|renewed|outlet|teshir|hasarli|open box|kozmetik kusurlu|seller refurbished)\b/;

export function tokens(n) {
  const raw = n.split(' ').filter(Boolean);
  const out = [];
  for (let i = 0; i < raw.length; i++) {
    const t = raw[i];
    const nx = raw[i + 1];
    if (/^\d+$/.test(t) && nx && UNIT_RE.test(nx)) { out.push(t + nx); i++; continue; }
    out.push(t);
  }
  return out;
}

function titleTokenSet(tn) {
  const set = new Set(tokens(tn));
  for (const t of [...set]) {
    const m = t.match(/^([a-z]+)(\d+)([a-z]*)$/);
    if (m) { set.add(m[1]); set.add(m[2]); if (m[3]) set.add(m[3]); set.add(m[2] + m[3]); }
    const m2 = t.match(/^(\d+)([a-z]+)$/);
    if (m2 && !UNIT_RE.test(m2[2])) { set.add(m2[1]); set.add(m2[2]); }
  }
  return set;
}

/**
 * @returns {{score:number, level:'tam'|'yakin'|'zayif', accessory:boolean, used:boolean}}
 */
const plusFix = (s) => String(s || '').replace(/([A-Za-z0-9])\+/g, '$1 plus ');
// Ürünün kendisiyle gelen parçaları aksesuar saymamak için temizlenen ifadeler
const INCLUDED_RE = /\b(charging case|wireless case|carrying case|case included|sarj kutus\w*|sarj kutulu|\w+ hediyeli|hediyeli \w+|aksesuarsiz kutu|kutu icerigi.*)$|\b(charging case|sarj kutus\w*|sarj kutulu|case included)\b/g;
const WITH_RE = / (with|w|incl|including|dahil|plus|bundle|set) .*$/;

export function scoreTitle(query, title) {
  const qn = norm(plusFix(query));
  const tnFull = norm(plusFix(title));
  const tnNoParen = norm(plusFix(String(title || '').replace(/\([^)]*\)|\[[^\]]*\]/g, ' ')));
  const qTokens = [...new Set(tokens(qn).filter((t) => !STOP.has(t)))];
  const used = USED_RE.test(tnFull) && !USED_RE.test(qn);
  if (!qTokens.length) return { score: 1, level: 'tam', accessory: false, used };

  const tSet = titleTokenSet(tnFull);
  const tJoined = tnFull.replace(/ /g, '');
  const tArr = [...tSet];
  let total = 0;
  let got = 0;
  let missingCritical = 0;
  qTokens.forEach((t, i) => {
    const critical = /\d/.test(t) || VARIANT.has(t);
    const w = critical ? 2 : i === 0 ? 1.4 : 1;
    total += w;
    let hit = tSet.has(t);
    if (!hit && !/\d/.test(t) && t.length >= 3) hit = tArr.some((x) => x.startsWith(t) && x.length - t.length <= 4 && !/\d/.test(x));
    if (!hit && /\d/.test(t) && t.length >= 3) hit = tJoined.includes(t);
    if (!hit && t.length >= 5) hit = tJoined.includes(t);
    if (hit) got += w;
    else if (critical) missingCritical++;
  });
  let score = got / total;
  score *= Math.pow(0.5, missingCritical);

  // sorguda olmayan sürüm kelimeleri (ör. "iPhone 15" ararken "Pro Max")
  const qSet = new Set(qTokens);
  let extraVariants = 0;
  for (const t of tokens(tnNoParen)) if (VARIANT.has(t) && !qSet.has(t)) extraVariants++;
  score *= Math.pow(0.75, Math.min(extraVariants, 2));

  // aksesuar mı? (ürünle birlikte gelen parçalar ve "with ..." sonrası hariç)
  const accText = tnNoParen.replace(INCLUDED_RE, ' ').replace(WITH_RE, ' ');
  const tnTokens = tokens(accText);
  let accessory = false;
  // Kullanıcı zaten aksesuar arıyorsa (ör. "iphone 15 kılıf") aksesuar cezası uygulanmaz
  const queryIsAccessory = ACCESSORY.some((a) => (a.includes(' ') ? qn.includes(a) : tokens(qn).some((x) => x.startsWith(a))));
  if (!queryIsAccessory) for (const a of ACCESSORY) {
    if (qn.includes(a)) continue;
    if (a.includes(' ')) { if (accText.includes(a)) { accessory = true; break; } continue; }
    if (tnTokens.some((x) => x.startsWith(a) && !/s[iu]z$/.test(x) && x.length - a.length <= 5)) { accessory = true; break; }
  }
  if (!accessory && !queryIsAccessory) {
    const qb = new Set(tokens(qn));
    const extraBrands = new Set(tnTokens.filter((x) => BRANDS.includes(x) && !qb.has(x) && !(x === 'apple' && qb.has('iphone')) && !(x === 'iphone' && qb.has('apple'))));
    if (extraBrands.size >= 2) accessory = true;
  }
  if (accessory) score *= 0.35;

  score = Math.max(0, Math.min(1, score));
  const level = score >= 0.8 ? 'tam' : score >= 0.55 ? 'yakin' : 'zayif';
  return { score: Math.round(score * 100) / 100, level, accessory, used };
}

/** Benzer ürünlerin medyan fiyatının çok altında kalanları şüpheli işaretler (genelde aksesuar/yanlış ürün). */
export function markOutliers(items) {
  const good = items.filter((i) => i.score >= 0.8 && !i.accessory && i.priceBase > 0).map((i) => i.priceBase).sort((a, b) => a - b);
  for (const i of items) i.suspicious = false;
  if (good.length < 4) return items;
  const median = good[Math.floor(good.length / 2)];
  for (const i of items) {
    if (i.priceBase > 0 && i.priceBase < median * 0.3) i.suspicious = true;
  }
  return items;
}
