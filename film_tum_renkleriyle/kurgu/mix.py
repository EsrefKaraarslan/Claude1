#!/usr/bin/env python3
"""Müzik + efekt miksi. picture.mov sesi = diyalog/ortam. Müzik diyalogla sidechain duck edilir.
Çıktı: final_mix.wav (ölçülüp -14 LUFS / TP -1.5'e getirilir) ve TUM_RENKLERIYLE_final.mp4"""
import json, os, re, subprocess, sys
D = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(D, 'audio')
tl = json.load(open(os.path.join(D, 'timeline.json')))
S = {int(k): v for k, v in tl['sections'].items()}
T = tl['total']
MUS_DB = float(sys.argv[1]) if len(sys.argv) > 1 else -8.0   # müziğin genel seviyesi (diyaloğa göre)

# (dosya, timeline başlangıcı, dosya içi başlangıç, süre, kazanç dB, fade-in, fade-out)
music = []
def cue(f, t0, dur, gain, fin=0.3, fout=1.5, off=0.0):
    if t0 < 0: off -= t0; dur += t0; t0 = 0
    music.append((f, t0, off, dur, gain, fin, fout))
cue('M0.mp3', 0, tl['title'] + 2.8, -4, fin=0.3, fout=1.2)
cue('M1.mp3', S[1], S[5] - S[1] + 0.5, 0 + 1.0, fin=0.8, fout=1.5)
cue('M2.mp3', S[5] - 0.3, S[7] - S[5] + 0.8, 4.7, fin=1.0, fout=1.2)
cue('M3.mp3', S[8] - 15.3, S[9] - (S[8] - 15.3) + 0.3, -2 + 3, fin=1.0, fout=0.8)
cue('M4.mp3', S[9], S[11] - S[9] + 0.3, 1.3, fin=0.5, fout=1.5)
cue('M5.mp3', S[11] - 0.2, S[14] - S[11] + 1.2, 1.8, fin=1.0, fout=2.0)
cue('M6.mp3', S[14] - 0.2, T - S[14] + 0.2, 2.0 + 1.0, fin=0.8, fout=3.0)

sfx = []  # (dosya, zaman, dB)
for t in tl['hook_cuts'][1:]: sfx.append(('S4_hit.mp3', t - 0.03, -10))
sfx.append(('S3_riser.mp3', tl['title'] - 3.0, -3))
sfx.append(('S2_boom.mp3', tl['title'] - 0.02, 0))
for n in (3, 5, 7, 9, 11, 13, 14, 15): sfx.append(('S1_whoosh.mp3', S[n] - 0.55, -6))
for n in (9, 15): sfx.append(('S5_swell.mp3', S[n] - 2.0, -6))
sfx.append(('S2_boom.mp3', S[10] - 0.02, -4))           # büyük kavga başlıyor
sfx.append(('S2_boom.mp3', S[11] + 17.45, -7))          # Max fotoğrafı buluyor
sfx.append(('S2_boom.mp3', tl['the_end'] - 0.02, -9))   # THE END

inp = ['-i', os.path.join(D, 'picture.mov')]
fc = ['[0:a]aresample=48000,aformat=channel_layouts=stereo,asplit=2[dlg][dk]',
      '[dk]highpass=f=250,lowpass=f=3500,volume=6dB[key]']
mus_labels = []
for i, (f, t0, off, dur, g, fin, fout) in enumerate(music):
    inp += ['-i', os.path.join(A, f)]; k = len(inp) // 2 - 1
    fc.append(f'[{k}:a]aresample=48000,aformat=channel_layouts=stereo,atrim={off:.3f}:{off+dur:.3f},asetpts=PTS-STARTPTS,'
              f'afade=t=in:d={fin},afade=t=out:st={max(0,dur-fout):.3f}:d={fout},volume={g+MUS_DB}dB,adelay={int(t0*1000)}:all=1[m{i}]')
    mus_labels.append(f'[m{i}]')
fc.append(''.join(mus_labels) + f'amix=inputs={len(mus_labels)}:normalize=0:duration=longest,apad,atrim=0:{T:.3f}[mus]')
fc.append('[mus][key]sidechaincompress=threshold=0.02:ratio=6:attack=20:release=450:knee=4[mduck]')
sfx_labels = []
for i, (f, t, g) in enumerate(sfx):
    inp += ['-i', os.path.join(A, f)]; k = len(inp) // 2 - 1
    fc.append(f'[{k}:a]aresample=48000,aformat=channel_layouts=stereo,volume={g}dB,adelay={int(max(0,t)*1000)}:all=1[s{i}]')
    sfx_labels.append(f'[s{i}]')
fc.append(''.join(sfx_labels) + f'amix=inputs={len(sfx_labels)}:normalize=0:duration=longest,apad,atrim=0:{T:.3f}[fx]')
fc.append(f'[dlg][mduck][fx]amix=inputs=3:normalize=0:duration=first,atrim=0:{T:.3f}[out]')
raw = os.path.join(D, 'mix_raw.wav')
r = subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', *inp, '-filter_complex', ';'.join(fc), '-map', '[out]', '-c:a', 'pcm_s24le', raw],
                   capture_output=True, text=True)
if r.returncode: print(r.stderr[-3000:]); sys.exit(1)
# 2 geçişli loudness
m = subprocess.run(['ffmpeg', '-hide_banner', '-i', raw, '-af', 'loudnorm=I=-14:TP=-1.5:LRA=11:print_format=json', '-f', 'null', '-'],
                   capture_output=True, text=True).stderr
j = json.loads(m[m.rfind('{'):m.rfind('}') + 1])
ln = (f"loudnorm=I=-14:TP=-1.5:LRA=11:measured_I={j['input_i']}:measured_TP={j['input_tp']}:measured_LRA={j['input_lra']}:"
      f"measured_thresh={j['input_thresh']}:offset={j['target_offset']}:linear=true")
out = os.path.join(D, 'TUM_RENKLERIYLE_final.mp4')
subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', os.path.join(D, 'picture.mov'), '-i', raw, '-map', '0:v', '-map', '1:a',
                '-af', ln + ',aresample=48000,alimiter=limit=0.79:level=false:attack=2:release=60', '-c:v', 'libx264', '-crf', '19', '-preset', 'medium', '-pix_fmt', 'yuv420p',
                '-c:a', 'aac', '-b:a', '192k', '-movflags', '+faststart', out], check=True)
v = subprocess.run(['ffmpeg', '-hide_banner', '-i', out, '-af', 'ebur128=peak=true', '-f', 'null', '-'], capture_output=True, text=True).stderr
print('input I', j['input_i'], '| final:', ' '.join(re.findall(r'^\s+(?:I|Peak):\s+\S+ \S+', v, re.M)[-2:]))
