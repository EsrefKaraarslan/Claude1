'use strict';

/*
 * YouTube'un kendi oynatıcısını ve Türkçe ses parçalarını uygulamaya bağlar.
 * Uygulamayla iki yönde de [ad, değer] biçiminde JSON gönderilir.
 */
const AHEAD = 3;           // Önceden yüklenen söz sayısı.
const RETRY = [500, 1500, 3000, 5000]; // YouTube açılışı bazen boş yere geri çeviriyor (ms).
const HOPELESS = [2, 100, 153];        // Bağlantı bozuk, video silinmiş, uygulama tanınmadı.

let port = null;
let player = null;
let director = null;
let videoId = null;
let started = false;
let startAt = 0;
let told = 0;
let failures = 0;
const clips = new Map();   // Söz numarası → <audio>

const send = (name, value = null) => port?.postMessage(JSON.stringify([name, value]));

const video = {
  time: () => (started ? player.getCurrentTime() : startAt),
  state: () => player.getPlayerState(),
  duration: () => player.getDuration(),
  play: () => player.playVideo(),
  pause: () => player.pauseVideo(),
  rate: x => player.setPlaybackRate(x),
  volume: x => player.setVolume(x),
};

/** Ses parçasını indirip çalınmaya hazır tutar. */
function clip(id) {
  if (!clips.has(id)) {
    const audio = new Audio();
    audio.preload = 'auto';
    audio.preservesPitch = true;
    clips.set(id, audio);
    fetch('clip/' + id)
      .then(r => (r.ok ? r.blob() : Promise.reject(r.status)))
      .then(b => { audio.src = URL.createObjectURL(b); if (audio.wanted) audio.play().catch(() => { audio.broken = true; }); })
      .catch(() => { audio.broken = true; });
  }
  return clips.get(id);
}

function drop(id) {
  const audio = clips.get(id);
  if (!audio) return;
  audio.pause();
  if (audio.src) URL.revokeObjectURL(audio.src);
  audio.removeAttribute('src');
  clips.delete(id);
}

function voice(line) {
  const audio = clip(line.id);
  const play = () => {
    audio.wanted = true;
    if (audio.src) audio.play().catch(e => { if (e.name !== 'AbortError') audio.broken = true; });
  };
  return {
    start(rate) { audio.defaultPlaybackRate = audio.playbackRate = rate; play(); },
    pause() { audio.wanted = false; audio.pause(); },
    resume: play,
    stop() { drop(line.id); },
    left() {
      const left = audio.broken || audio.ended ? 0 : (audio.duration || line.length) - audio.currentTime;
      if (left <= 0.01) drop(line.id);
      return left;
    },
  };
}

function failed(code) {
  if (HOPELESS.includes(code) || failures === RETRY.length) return send('error', code);
  setTimeout(() => player.loadVideoById(videoId, video.time()), RETRY[failures++]);
}

function tick() {
  if (player.getPlayerState() === PLAYING) {
    started = true;
    failures = 0;
  }
  const clock = performance.now() / 1000;
  director.tick(clock);
  director.upcoming(AHEAD).forEach(line => clip(line.id));
  if (clock - told >= 0.5) {
    told = clock;
    send('time', { t: video.time(), state: video.state(), duration: video.duration() });
  }
}

const commands = {
  load({ id, start, cushion, duck }) {
    videoId = id;
    startAt = start;
    director = new Director({ video, voice, tell: send, cushion, duck });
    window.onYouTubeIframeAPIReady = () => {
      player = new YT.Player('video', {
        videoId: id,
        playerVars: { playsinline: 1, rel: 0, start: Math.floor(start), origin: location.origin },
        events: {
          onReady() {
            const { title, author, isLive } = player.getVideoData();
            send('ready', { title, author, live: !!isLive });
            setInterval(tick, 50);
          },
          onStateChange: e => { if (e.data === ENDED) send('ended'); },
          onError: e => failed(e.data),
          onAutoplayBlocked: () => send('blocked'),
        },
      });
    };
    const api = document.createElement('script');
    api.src = 'https://www.youtube.com/iframe_api';
    api.onerror = () => send('error', 'network');
    document.head.append(api);
  },
  line: line => director.add(line),
  cover: ([from, to]) => director.cover(from, to),
  duck: level => { director.duck = level; },
  pause: () => player?.pauseVideo(),
};

window.addEventListener('message', e => {
  if (port || e.data !== 'port' || !e.ports[0]) return;
  port = e.ports[0];
  port.onmessage = m => {
    const [name, value] = JSON.parse(m.data);
    commands[name](value);
  };
  send('page');
});
