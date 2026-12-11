import { test } from 'node:test';
import assert from 'node:assert/strict';
import './helpers.mjs';
import { scoreTitle, markOutliers } from '../extension/src/core/relevance.js';

const lvl = (q, t) => scoreTitle(q, t).level;

test('tam eşleşme', () => {
  assert.equal(lvl('iphone 15 128 gb', 'Apple iPhone 15 128 GB Siyah (Apple Türkiye Garantili)'), 'tam');
  assert.equal(lvl('iphone 15 128gb', 'Apple iPhone15 128 GB'), 'tam');
  assert.equal(lvl('İPHONE 15', 'apple iphone 15'), 'tam');
  assert.equal(lvl('philips airfryer xxl', 'Philips HD9650/90 Airfryer XXL Fritöz'), 'tam');
});

test('farklı model/hafıza zayıf sayılır', () => {
  assert.equal(lvl('iphone 15 128 gb', 'Apple iPhone 13 128 GB Mavi'), 'zayif');
  assert.equal(lvl('iphone 15 128 gb', 'Apple iPhone 15 256 GB Pembe'), 'zayif');
  assert.equal(lvl('iphone 15 pro max', 'Apple iPhone 15 Pro 256GB'), 'zayif');
  assert.equal(lvl('samsung galaxy s24 ultra', 'Samsung Galaxy S24+ 256GB'), 'zayif');
});

test('sorguda olmayan "Pro" gibi sürüm kelimesi puanı düşürür', () => {
  assert.notEqual(lvl('iphone 15 128 gb', 'Apple iPhone 15 Pro 128GB'), 'tam');
});

test('aksesuarlar işaretlenir, ürünle gelen parçalar işaretlenmez', () => {
  assert.equal(scoreTitle('iphone 15', 'iPhone 15 Uyumlu Silikon Kılıf').accessory, true);
  assert.equal(scoreTitle('iphone 15', 'Apple iPhone 15 Ekran Koruyucu Temperli Cam').accessory, true);
  assert.equal(scoreTitle('airpods pro 3', 'Apple AirPods Pro 3 With Wireless MagSafe Charging Case (USB-C)').accessory, false);
  assert.equal(scoreTitle('iphone 15', 'Apple iPhone 15 128 GB Aksesuarsız Kutu').accessory, false);
  assert.equal(scoreTitle('iphone 15 kılıf', 'iPhone 15 Uyumlu Silikon Kılıf').accessory, false);
  assert.equal(scoreTitle('iphone 15 128 gb', 'Avomoco 128 GB USB-C Yedekleme Belleği, iPhone 15 ve Samsung, Xiaomi, Huawei Telefonlar İçin').accessory, true);
  assert.equal(scoreTitle('galaxy s24', 'Samsung Galaxy S24 256GB').accessory, false);
});

test('ikinci el / yenilenmiş tespit edilir', () => {
  assert.equal(scoreTitle('airpods pro 3', 'Apple AirPods Pro 3 Renewed').used, true);
  assert.equal(scoreTitle('iphone 15', 'Apple iPhone 15 128GB Yenilenmiş').used, true);
  assert.equal(scoreTitle('iphone 15', 'Apple iPhone 15 128GB').used, false);
});

test('medyanın çok altındaki fiyat şüpheli işaretlenir', () => {
  const items = [50000, 51000, 52000, 53000, 900].map((p, i) => ({ priceBase: p, score: 1, accessory: false, id: i }));
  markOutliers(items);
  assert.equal(items[4].suspicious, true);
  assert.equal(items[0].suspicious, false);
});
