'use strict';
// Çalıştırmak için: node --test turkce-dinle/app/src/test/js/*.test.js
const test = require('node:test');
const assert = require('node:assert');
const { Director, pace, PLAYING, PAUSED, BUFFERING } = require('../../main/assets/player/director.js');

/** Gerçek zamanı taklit eden video, ses ve saat. */
class World {
  constructor(options = {}) {
    this.clock = 0; this.t = 0; this.state = 5; this.speed = 1; this.length = options.length ?? 600;
    this.volume = 100; this.spoken = []; this.said = []; this.paused = 0; this.active = null;
    this.deaf = options.deaf ?? 0; this.frozen = options.frozen ?? 0; this.loading = options.loading ?? 0;
    const world = this;
    this.director = new Director({
      cushion: options.cushion ?? 15,
      tell: (name, value) => world.said.push([name, value]),
      video: {
        time: () => world.t, state: () => world.state, duration: () => world.length,
        play: () => {
          if (world.deaf-- > 0) return;
          world.state = world.loading ? BUFFERING : PLAYING;
          world.unloaded = world.loading; // Yüklenirken yeniden "oyna" demek yüklemeyi baştan başlatır.
        },
        pause: () => { world.state = PAUSED; },
        rate: x => { world.speed = x; }, volume: v => { world.volume = v; },
      },
      voice: line => {
        const clip = { line, left: line.length, rate: 1, on: false, start: null };
        return {
          start: rate => {
            assert.ok(!world.active || world.active.left <= 0.01, 'iki söz üst üste bindi');
            Object.assign(clip, { rate, on: true, startedAt: world.t });
            world.active = clip; world.spoken.push(clip);
          },
          pause: () => { clip.on = false; }, resume: () => { clip.on = true; },
          stop: () => { clip.on = false; clip.left = 0; clip.cut = true; },
          left: () => clip.left,
        };
      },
    });
  }
  run(seconds, each = () => {}) {
    for (let i = 0; i < seconds * 20; i++) {
      this.clock += 0.05;
      if (this.state === BUFFERING && (this.unloaded -= 0.05) <= 0) this.state = PLAYING;
      if (this.state === PLAYING && (this.frozen -= 0.05) <= 0) this.t = Math.min(this.length, this.t + 0.05 * this.speed);
      else this.paused += 0.05;
      const c = this.active;
      if (c?.on) { c.left = Math.max(0, c.left - 0.05 * c.rate); if (c.left === 0) c.on = false; if (!c.left) c.endedAt = this.t; }
      this.director.tick(this.clock);
      each(this);
    }
  }
  /** Art arda gelen sözler: [aslının süresi, Türkçesinin süresi, sonraki ara] */
  talk(list, at = 0) {
    let start = at;
    list.forEach(([original, turkish, gap], i) => {
      this.director.add({ id: i, start, end: start + original, length: turkish });
      start += original + gap;
    });
    this.director.cover(0, this.length);
    return start;
  }
  lateness() { return this.spoken.map(c => c.startedAt - c.line.start); }
}

test('sözler tam zamanında başlar, hepsi okunur, sıra bozulmaz', () => {
  const w = new World();
  w.talk(Array.from({ length: 40 }, () => [4, 3.8, 0.4]));
  w.run(200);
  assert.equal(w.spoken.length, 40);
  assert.deepEqual(w.spoken.map(c => c.line.id), Array.from({ length: 40 }, (_, i) => i));
  assert.ok(Math.max(...w.lateness().map(Math.abs)) < 0.35, w.lateness().join(' '));
  assert.ok(w.spoken.every(c => c.rate === 1));
  assert.ok(w.paused < 0.2);
});

test('Türkçesi biraz uzunsa söz hızlanır, video yavaşlamaz', () => {
  const w = new World();
  w.talk(Array.from({ length: 40 }, () => [4, 4.9, 0.3]));
  w.run(200);
  assert.equal(w.spoken.length, 40);
  assert.ok(Math.max(...w.lateness()) < 0.8, w.lateness().join(' '));
  assert.ok(w.spoken.every(c => c.rate <= 1.2));
  assert.ok(w.paused < 0.2);
});

test('Türkçesi çok uzunsa bile ses geride kalmaz', () => {
  const w = new World();
  w.talk(Array.from({ length: 40 }, () => [4, 7.5, 0.2]));
  w.run(400);
  assert.equal(w.spoken.length, 40);
  assert.ok(Math.max(...w.lateness()) < 1.5, w.lateness().join(' '));
});

test('gelişigüzel konuşmada hiçbir söz kaybolmaz ve gecikme sınırı aşılmaz', () => {
  let seed = 7;
  const random = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
  for (let round = 0; round < 30; round++) {
    const w = new World({ length: 2000 });
    w.talk(Array.from({ length: 100 }, () => {
      const original = 1 + random() * 8;
      return [original, original * (0.6 + random() * 1.0), random() < 0.2 ? random() * 6 : random() * 0.5];
    }));
    w.run(900);
    assert.equal(w.spoken.length, 100);
    assert.ok(Math.max(...w.lateness()) < 1.5, `${round}: ${Math.max(...w.lateness())}`);
    assert.ok(Math.min(...w.lateness()) > -0.3);
  }
});

test('ilk bölüm hazır olmadan video başlamaz, olunca kendiliğinden başlar', () => {
  const w = new World();
  w.run(5);
  assert.equal(w.t, 0);
  w.director.add({ id: 0, start: 2, end: 5, length: 3 });
  w.director.cover(0, 10);
  w.run(3);
  assert.equal(w.t, 0, '10 saniye yetmez');
  w.director.cover(10, 16);
  w.run(4);
  assert.ok(w.t > 3.5);
  assert.equal(w.spoken.length, 1);
  assert.deepEqual(w.said.filter(([n]) => n === 'waiting'), [['waiting', false]]);
});

test('hazırlık yetişmezse video bekler, sonra kaldığı yerden sürer', () => {
  const w = new World();
  w.director.add({ id: 0, start: 1, end: 4, length: 3 });
  w.director.add({ id: 1, start: 21, end: 24, length: 3 });
  w.director.cover(0, 20);
  w.run(30);
  assert.ok(w.t > 19.5 && w.t < 20.1, `${w.t}`);
  assert.deepEqual(w.said.filter(([n]) => n === 'waiting').map(x => x[1]), [false, true]);
  w.state = PLAYING; w.run(1); // Kullanıcı oynata bassa da bekler.
  assert.ok(w.t < 20.2, `${w.t}`);
  w.director.cover(20, 40);
  w.run(6);
  assert.equal(w.spoken.length, 2);
  assert.ok(Math.abs(w.lateness()[1]) < 0.35);
});

test('kullanıcı durdurunca söz de durur, sürdürünce kaldığı yerden devam eder', () => {
  const w = new World();
  w.talk([[6, 6, 1], [4, 4, 0]], 1);
  w.run(3.5);
  w.state = PAUSED;
  w.run(0.1);
  const left = w.active.left;
  w.run(10);
  assert.equal(w.active.left, left);
  assert.ok(!w.active.cut);
  w.state = PLAYING;
  w.run(12);
  assert.equal(w.spoken.length, 2);
  assert.ok(Math.max(...w.lateness()) < 0.35);
});

test('ileri ya da geri atlayınca okunan söz kesilir, yeni yerdeki söz okunur', () => {
  const w = new World();
  w.talk(Array.from({ length: 60 }, () => [4, 3.9, 1]));
  w.run(12);
  w.t = 152; // 30. söz 150'de başlamıştı; ortasından okumaktansa sıradakini bekler.
  w.run(0.1);
  assert.ok(w.spoken.at(-1).cut);
  const before = w.spoken.length;
  w.run(8);
  assert.deepEqual(w.said.filter(([n]) => n === 'seek').length, 1);
  assert.equal(w.spoken[before].line.id, 31);
  w.t = 5; w.run(3);
  assert.equal(w.spoken.at(-1).line.id, 1);
});

test('hazır olmayan yere atlayınca bekler', () => {
  const w = new World();
  w.director.cover(0, 60);
  w.run(5);
  w.t = 300; w.run(2);
  assert.ok(w.t < 300.2);
  assert.deepEqual(w.said.at(-1), ['waiting', true]);
  w.director.cover(300, 320); w.run(2);
  assert.ok(w.t > 301);
});

test('konuşurken videonun sesi kısılır, uzun arada açılır, kısa arada açılmaz', () => {
  const w = new World();
  w.talk([[4, 4, 1.5], [4, 4, 12], [4, 4, 0]], 5);
  const at = {};
  w.run(34, x => { at[Math.floor(x.t)] = x.volume; });
  assert.equal(at[2], 100);
  assert.equal(at[7], 15);
  assert.equal(at[9], 15, 'kısa arada açılıp kapanmasın');
  assert.equal(at[22], 100);
  assert.equal(at[28], 15);
});

test('hız hesabı: ileride sıkışık yer varsa önceden hızlanır', () => {
  const line = (start, length) => ({ start, end: start + 3, length });
  assert.deepEqual(pace([line(0, 3), line(4, 3)], 0), { voice: 1, video: 1 });
  assert.ok(pace([line(0, 4), line(4, 5.5), line(8, 3)], 0).voice > 1);
  assert.ok(pace([line(0, 9), line(4, 3)], 0).video < 1);
});

test('oyna isteği boşa giderse yinelenir', () => {
  const w = new World({ deaf: 2 });
  w.talk(Array.from({ length: 5 }, () => [4, 3.8, 0.4]));
  w.run(30);
  assert.equal(w.spoken.length, 5);
  assert.ok(w.paused > 1.5 && w.paused < 3, `${w.paused}`);
});

test('yavaş yüklenen video, yeniden oyna denerek baştan başlatılmaz', () => {
  const w = new World({ loading: 6 });
  w.talk(Array.from({ length: 5 }, () => [4, 3.8, 0.4]));
  w.run(35);
  assert.equal(w.spoken.length, 5);
});

test('videonun süresi henüz bilinmiyorken hazırlık yine beklenir', () => {
  const w = new World({ length: 0 });
  w.run(5);
  assert.notEqual(w.state, PLAYING);
  w.length = 600;
  w.talk(Array.from({ length: 5 }, () => [4, 3.8, 0.4]));
  w.run(30);
  assert.equal(w.spoken.length, 5);
});

test('reklam sürerken söz okunmaz', () => {
  const w = new World({ frozen: 12 });
  w.talk(Array.from({ length: 5 }, () => [4, 3.8, 0.4]));
  w.run(11);
  assert.equal(w.spoken.length, 0);
  w.run(25);
  assert.equal(w.spoken.length, 5);
  assert.ok(Math.max(...w.lateness().map(Math.abs)) < 0.35, w.lateness().join(' '));
});
