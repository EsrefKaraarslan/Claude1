'use strict';

/*
 * Türkçe sözleri videonun saatine bağlar. Videoya ve sese doğrudan dokunmaz, ikisi de
 * dışarıdan verilir; böylece tarayıcı olmadan da denenebilir. Süreler saniyedir.
 *
 * Türkçesi uzun gelen yerde sırayla: söz hızlanır, video fark edilmeyecek kadar
 * yavaşlar, o da yetmezse video sözün bitmesini bekler. Ses hiçbir zaman geride kalmaz.
 */
const EARLY = 0.25;        // Söz, aslından en çok bu kadar önce başlar.
const SLACK = 0.5;         // Söz, sıradakinin başlangıcını en çok bu kadar geçecek biçimde hızlanır.
const LATE = 1.2;          // Sıradaki söz bu kadar gecikirse video bekletilir.
const VOICE_MAX = 1.3;
const VIDEO_MIN = 0.85;
const HORIZON = 25;        // Hız seçilirken ileriye bakılan süre.
const QUIET_GAP = 2.5;     // Bundan uzun aralarda videonun kendi sesi açılır.
const JUMP = 1.0;          // Atlayınca, başlayalı bundan az olmuş söz baştan okunur.
const STALL = 0.4;         // Saat bu kadar durduysa video akmıyordur (reklam, takılma).

const PLAYING = 1, PAUSED = 2, BUFFERING = 3, ENDED = 0;

/**
 * Sıradaki sözler zamanında bitsin diye gereken hızlar.
 * [lines] sırayla okunacak sözler (ilki şimdi başlıyor), [t] videonun saati.
 */
function pace(lines, t) {
  let need = 1, total = 0;
  for (let i = 0; i < lines.length; i++) {
    const next = lines[i + 1];
    total += lines[i].length;
    const deadline = (next ? next.start : Math.max(lines[i].end, t) + 2) + SLACK;
    need = Math.max(need, total / Math.max(0.1, deadline - t));
    if (!next || next.start - t > HORIZON) break;
  }
  const voice = Math.min(VOICE_MAX, Math.ceil(need * 20) / 20);
  const video = need > VOICE_MAX ? Math.max(VIDEO_MIN, Math.floor(VOICE_MAX / need * 20) / 20) : 1;
  return { voice, video };
}

class Director {
  /**
   * video: time(), state(), duration(), play(), pause(), rate(x), volume(0-100)
   * voice(line): start(hız), pause(), resume(), stop(), left() — left() normal hızda kalan süre
   * tell(ad, değer): olup biteni uygulamaya bildirir
   */
  constructor({ video, voice, tell = () => {}, cushion = 15, duck = 15 }) {
    Object.assign(this, { video, voice, tell, cushion, duck });
    this.lines = [];       // {id, start, end, length} — başlangıca göre sıralı
    this.ready = [];       // [baş, son] — Türkçesi hazır aralıklar
    this.cursor = -Infinity;
    this.now = null;       // Okunan söz: {line, voice, rate, paused}
    this.waiting = 'prepare';
    this.last = null;
    this.level = null;
    this.speed = 1;
    this.spokenUntil = -Infinity;
    this.movedAt = -Infinity;
    this.startedAt = null; // Videoya "oyna" denilen an; oynayınca silinir.
  }

  add(line) {
    const i = this.lines.findIndex(l => l.start > line.start);
    this.lines.splice(i < 0 ? this.lines.length : i, 0, line);
  }

  /** [from, to) aralığındaki bütün sözler hazır. */
  cover(from, to) {
    const all = [...this.ready, [from, to]].sort((a, b) => a[0] - b[0]);
    this.ready = [];
    for (const [a, b] of all) {
      const end = this.ready[this.ready.length - 1];
      if (end && a <= end[1] + 0.05) end[1] = Math.max(end[1], b);
      else this.ready.push([a, b]);
    }
  }

  /** Videonun, [t] anından başlayarak durmadan gidebileceği yer. */
  readyUntil(t) {
    const span = this.ready.find(([a, b]) => a <= t + 0.3 && t < b);
    return span ? span[1] : t;
  }

  next() { return this.lines.find(l => l.start > this.cursor); }

  /** Sıradaki [count] söz; sesleri önceden yüklensin diye. */
  upcoming(count) {
    const i = this.lines.findIndex(l => l.start > this.cursor);
    return i < 0 ? [] : this.lines.slice(i, i + count);
  }

  /** Saatte 20 kez çağrılır. [clock] gerçek saat. */
  tick(clock) {
    const state = this.video.state();
    const t = this.video.time();
    if (this.last) {
      const moved = t - this.last.t;
      if (moved) this.movedAt = clock;
      if (moved < -0.5 || moved > (clock - this.last.clock) * this.speed + 0.8) this.jump(t);
    }
    this.last = { t, clock };

    this.speakOn(state);
    this.wait(state, t);
    this.insist(state, clock);
    if (!this.now && !this.waiting && state === PLAYING && clock - this.movedAt < STALL) this.begin(t);
    this.mix(state, t);
  }

  /** "Oyna" isteği bazen boşa düşüyor; video yüklenmeye başlayana kadar saniyede bir yinelenir. */
  insist(state, clock) {
    if (this.waiting || state === PLAYING) this.startedAt = null;
    else if (state !== BUFFERING && this.startedAt !== null && clock - this.startedAt > 1) this.play(clock);
  }

  play(clock) {
    this.startedAt = clock;
    this.video.play();
  }

  jump(t) {
    this.now?.voice.stop();
    this.now = null;
    this.cursor = t - JUMP;
    this.spokenUntil = -Infinity;
    this.setSpeed(1);
    if (this.waiting === 'voice') this.waiting = null;
    this.tell('seek', t);
  }

  /** Okunan sözü sürdürür; kullanıcı videoyu durdurursa söz de durur. */
  speakOn(state) {
    const now = this.now;
    if (!now) return;
    if (now.voice.left() <= 0.01) {
      this.spokenUntil = this.last.t;
      this.now = null;
      return;
    }
    const stop = state === PAUSED && !this.waiting;
    if (stop && !now.paused) now.voice.pause();
    if (!stop && now.paused) now.voice.resume();
    now.paused = stop;
  }

  /** Video ya hazırlığı ya da uzun süren bir sözü bekler. */
  wait(state, t) {
    const until = this.readyUntil(t);
    const end = (this.video.duration() || Infinity) - 0.5; // Süre, video yüklenene kadar 0 görünür.
    const next = this.next();
    let reason = null;
    if (this.waiting === 'prepare' ? until < end && until - t < this.cushion : until < end && until - t < 0.3) {
      reason = 'prepare';
    } else if (this.now && next && t - next.start > (this.waiting === 'voice' ? 0 : LATE)) {
      reason = 'voice';
    }
    if (reason === 'prepare' && state !== PLAYING && !this.waiting) reason = null; // Zaten duruyor.
    if (reason !== this.waiting) {
      const before = this.waiting;
      this.waiting = reason;
      if (!reason) this.play(this.last.clock);
      if (reason === 'prepare' || before === 'prepare') this.tell('waiting', reason === 'prepare');
    }
    // Kullanıcı beklerken oynata bassa da Türkçesi hazır olmadan başlamaz.
    if (reason && state === PLAYING) this.video.pause();
  }

  begin(t) {
    const line = this.next();
    if (!line || t < line.start - EARLY) {
      if (!line || line.start - t > 1) this.setSpeed(1);
      return;
    }
    const coming = this.lines.slice(this.lines.indexOf(line));
    const { voice: rate, video: speed } = pace(coming, t);
    this.cursor = line.start;
    this.now = { line, voice: this.voice(line), rate, paused: false };
    this.now.voice.start(rate);
    this.setSpeed(speed);
    this.tell('line', `${line.id} aslından ${(t - line.start).toFixed(2)} sn sonra, hız ${rate}, video ${speed}`);
  }

  setSpeed(x) {
    if (x === this.speed) return;
    this.speed = x;
    this.video.rate(x);
  }

  /** Türkçe konuşurken videonun sesini kısar; uzun aralarda geri açar. */
  mix(state, t) {
    const next = this.next();
    const near = this.now || (next && next.start - t < 0.6) ||
      (next && next.start - this.spokenUntil < QUIET_GAP) || t - this.spokenUntil < 0.5;
    const target = near ? this.duck : 100;
    const from = this.level ?? 100;
    const level = from + Math.max(-15, Math.min(8, target - from));
    if (level !== this.level) this.video.volume(this.level = level);
  }
}

if (typeof module !== 'undefined') module.exports = { Director, pace, PLAYING, PAUSED, BUFFERING, ENDED };
