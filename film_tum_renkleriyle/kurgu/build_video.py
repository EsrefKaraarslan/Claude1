#!/usr/bin/env python3
"""Final kurgu: görüntü + klip sesi (diyalog/ortam). Segmentleri render eder, birleştirir,
bölüm zamanlarını timeline.json'a yazar (müzik/efekt miksi için)."""
import json, os, subprocess, sys

K = '/home/user/Claude1/film_tum_renkleriyle/klipler'
M = '/home/user/Claude1/film_tum_renkleriyle/mekanlar'
OUT = os.path.dirname(os.path.abspath(__file__))
SEG = os.path.join(OUT, 'seg'); os.makedirs(SEG, exist_ok=True)
FONT_B = '/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf'
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSerif.ttf'

def clip(n):
    return f'{K}/k01/k01_v2.mp4' if n == 1 else (f'{K}/k02/k02_v2.mp4' if n == 2 else f'{K}/k{n:02d}/k{n:02d}_v1.mp4')

GAIN = {7: (0.88, 1.12), 8: (0.95, 1.05), 9: (0.95, 1.05), 10: (0.93, 1.07), 12: (0.90, 1.10), 13: (0.94, 1.05)}

# (etiket, klip, başlangıç, bitiş, ekstra) ; ekstra: 'flash' = beyaz flaş girişi
HOOK = [
    (10, 7.30, 9.50),   # Lila: "You can't just take my life away!"
    (9, 17.40, 19.40),  # Mark: "Lila. Down. Now."
    (11, 17.50, 18.80), # Max fotoğrafı buluyor
    (12, 28.55, 29.98), # Anna: "...He's scared of it."
    (13, 18.70, 19.85), # Lila: "I'm invisible"
    (8, 9.80, 10.80),   # gizli boyama
    (14, 13.00, 14.20), # şafak, aile duvarda
    (15, 3.00, 4.30),   # bitmiş duvar
]
BODY = {
    1: [(0, 3.96), (4.46, 15)],
    2: [(0, 15)], 3: [(0, 15)], 4: [(0, 15)], 5: [(0, 15)], 6: [(0, 15)],
    7: [(0, 11.71), (12.30, 15)],
    8: [(0, 30)], 9: [(0, 30)],
    10: [(0, 2.21), (3.67, 30)],
    11: [(0, 24.70), (25.88, 30)],
    12: [(0, 7.33), 'BOOK', (11.54, 30)],
    13: [(0, 6.08), (7.00, 30)],
    14: [(0, 28.67)],
    15: [(0, 30)],
}
VF = 'fps=24,scale=1280:720:flags=lanczos,setsar=1'
AF = 'aresample=48000,aformat=channel_layouts=stereo'

def run(cmd):
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode:
        print(' '.join(cmd)); print(r.stderr[-2000:]); sys.exit(1)

def dur(f):
    return float(subprocess.check_output(['ffprobe', '-v', 'error', '-show_entries', 'format=duration', '-of', 'csv=p=0', f]))

def color(n):
    if n not in GAIN: return ''
    r, b = GAIN[n]
    return f',colorchannelmixer=rr={r}:bb={b}'

segs = []  # (dosya, süre)
def cut(n, a, b, flash=False, name=None):
    f = os.path.join(SEG, name or f'k{n:02d}_{a:.2f}.mp4')
    vf = VF + color(n) + (',fade=t=in:st=0:d=0.10:color=white' if flash else '')
    # Görüntü tam kare sayısına, ses de tam o süreye (apad + -t) sabitlenir: birleştirmede kayma birikmesin.
    a = round(a * 24) / 24  # başlangıç kare ızgarasında: ses ile ilk kare aynı anda başlar
    nfr = round((b - a) * 24); X = nfr / 24
    run(['ffmpeg', '-y', '-loglevel', 'error', '-ss', f'{a}', '-i', clip(n), '-vf', vf + ',format=yuv420p',
         '-af', AF + f',apad,atrim=0:{X:.6f}', '-frames:v', str(nfr), '-t', f'{X:.6f}',
         '-c:v', 'libx264', '-crf', '17', '-preset', 'fast', '-c:a', 'pcm_s16le', '-f', 'mov', f + '.mov'])
    segs.append((f + '.mov', dur(f + '.mov')))

def still(img, seconds, name, audio_from=None, zoom=True, vf_extra=''):
    f = os.path.join(SEG, name + '.mov')
    z = (f"scale=2560:-2,crop=2560:1440,zoompan=z='1+0.06*on/{int(seconds*24)}':x='iw/2-(iw/zoom/2)':y='ih/2-(ih/zoom/2)':d={int(seconds*24)}:s=1280x720:fps=24"
         if zoom else 'scale=1280:720,fps=24')
    inputs = ['-loop', '1', '-t', f'{seconds}', '-i', img]
    if audio_from:
        n, a = audio_from
        inputs += ['-ss', f'{a}', '-t', f'{seconds}', '-i', clip(n)]
    else:
        inputs += ['-f', 'lavfi', '-t', f'{seconds}', '-i', 'anullsrc=r=48000:cl=stereo']
    run(['ffmpeg', '-y', '-loglevel', 'error', *inputs, '-filter_complex', f'[0:v]{z},setsar=1{vf_extra},format=yuv420p[v];[1:a]{AF}[a]',
         '-map', '[v]', '-map', '[a]', '-t', f'{seconds}', '-c:v', 'libx264', '-crf', '17', '-preset', 'fast', '-c:a', 'pcm_s16le', f])
    segs.append((f, dur(f)))

def card(text_lines, seconds, name):
    f = os.path.join(SEG, name + '.mov')
    dt = []
    for (txt, size, y, t0, font) in text_lines:
        txt = txt.replace("'", "’").replace(':', '\\:').replace(',', '\\,')
        dt.append(f"drawtext=fontfile={font}:text='{txt}':fontcolor=white:fontsize={size}:x=(w-tw)/2:y={y}:alpha='if(lt(t,{t0}),0,min(1,(t-{t0})/0.5))'")
    run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'lavfi', '-i', f'color=black:s=1280x720:r=24:d={seconds}', '-f', 'lavfi', '-t', f'{seconds}',
         '-i', 'anullsrc=r=48000:cl=stereo', '-vf', ','.join(dt) + ',format=yuv420p', '-c:v', 'libx264', '-crf', '17', '-preset', 'fast',
         '-c:a', 'pcm_s16le', '-t', f'{seconds}', f])
    segs.append((f, dur(f)))

tl = {'hook_cuts': [], 'sections': {}}
t = 0.0
# 1) HOOK
for i, (n, a, b) in enumerate(HOOK):
    tl['hook_cuts'].append(round(t, 3))
    cut(n, a, b, flash=(i > 0), name=f'h{i}')
    t += segs[-1][1]
tl['title'] = round(t, 3)
# 2) BAŞLIK
card([('IN FULL COLOR', 84, '(h-th)/2-20', 0.0, FONT_B), ('a short film', 30, 'h/2+60', 0.6, FONT)], 2.8, 'title')
t += segs[-1][1]
# 3) GÖVDE
for n in range(1, 16):
    tl['sections'][n] = round(t, 3)
    for j, s in enumerate(BODY[n]):
        if s == 'BOOK':
            still(f'{M}/obj_oldbook.jpg', 2.0, 'k12_book', audio_from=(12, 7.33), vf_extra=',colorchannelmixer=rr=0.97:bb=1.03')
        else:
            cut(n, s[0], s[1], name=f'k{n:02d}_{j}')
        t += segs[-1][1]
# 4) SON: donma + kart
tl['freeze'] = round(t, 3)
last = os.path.join(SEG, 'last.png')
run(['ffmpeg', '-y', '-loglevel', 'error', '-sseof', '-0.05', '-i', clip(15), '-frames:v', '1', '-update', '1', last])
still(last, 2.0, 'freeze', zoom=False, vf_extra=',fade=t=out:st=1.3:d=0.7')
t += segs[-1][1]
tl['card'] = round(t, 3)
card([('Every parent was once a kid with a dream.', 40, 'h/2-50', 0.4, FONT), ('Before you fight, ask about theirs.', 40, 'h/2+20', 1.9, FONT)], 5.5, 'card1')
t += segs[-1][1]
tl['the_end'] = round(t, 3)
card([('THE END', 64, '(h-th)/2', 0.0, FONT_B)], 3.0, 'card2')
t += segs[-1][1]
tl['total'] = round(t, 3)

lst = os.path.join(OUT, 'concat.txt')
with open(lst, 'w') as fh:
    for f, _ in segs: fh.write(f"file '{f}'\n")
run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'concat', '-safe', '0', '-i', lst, '-c', 'copy', os.path.join(OUT, 'picture.mov')])
json.dump(tl, open(os.path.join(OUT, 'timeline.json'), 'w'), indent=1)
print(json.dumps(tl, indent=1))
