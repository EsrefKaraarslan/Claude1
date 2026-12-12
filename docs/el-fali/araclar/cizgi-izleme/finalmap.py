#!/usr/bin/env python3
"""finalmap.py SPEC.json -- final palm map with Turkish legend (PIL)."""
import sys, json, math, numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageEnhance
import os; S=os.environ.get('EL_CALISMA', os.getcwd())  # çalışma klasörü (fused/ ve trace/ alt klasörleri)
sp=json.load(open(sys.argv[1]))
F='/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'; FB='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
im=Image.open(f"{S}/trace/{sp['name']}_roi.jpg").convert('RGB')
x0,y0,x1,y1=sp['crop']; im=im.crop((x0,y0,x1,y1))
sc=sp['width']/(x1-x0); im=im.resize((sp['width'],int((y1-y0)*sc)),Image.LANCZOS)
im=ImageEnhance.Contrast(im).enhance(1.15)
ov=Image.new('RGBA',im.size,(0,0,0,0)); d=ImageDraw.Draw(ov)
P=json.load(open(f"{S}/{sp['paths']}")); thr=sp['thr']
PR=json.load(open(f"{S}/{sp['probe']}")) if sp.get('probe') else None
def T(p): return ((p[0]-x0)*sc,(p[1]-y0)*sc)
def smooth(a,w):
    if len(a)<w: return a
    k=np.ones(w)/w; pad=w//2
    b=np.pad(a,((pad,pad),(0,0)),mode='edge') if a.ndim==2 else np.pad(a,(pad,pad),mode='edge')
    if a.ndim==2: return np.stack([np.convolve(b[:,i],k,'valid') for i in range(a.shape[1])],1)
    return np.convolve(b,k,'valid')
def dashed(pts,col,w,on,off):
    acc=0; draw=True; seg=[pts[0]]
    for i in range(1,len(pts)):
        L=math.dist(pts[i-1],pts[i]); acc+=L; seg.append(pts[i])
        if acc>=(on if draw else off):
            if draw and len(seg)>1: d.line(seg,fill=col,width=w,joint='curve')
            draw=not draw; acc=0; seg=[pts[i]]
    if draw and len(seg)>1: d.line(seg,fill=col,width=w,joint='curve')
W0=sp.get('lw',7)
for k,cfg in sp['lines'].items():
    L=P[k]; path=list(map(list,L['path'])); stl=list(L['strength'])
    ex=cfg.get('ext',[0,0])
    if PR and k in PR:
        if ex[0] and PR[k]['start_ext']: e=[list(q) for q in PR[k]['start_ext']][::-1]; path=e+path; stl=[0.0]*len(e)+stl
        if ex[1] and PR[k]['end_ext']: e=[list(q) for q in PR[k]['end_ext']]; path=path+e; stl=stl+[0.0]*len(e)
    if ex[0] or ex[1]:
        # densify so extension steps (6px) look continuous
        pass
    pts=smooth(np.array(path,float),5 if (ex[0] or ex[1]) else 9); st=np.array(stl,float); st=smooth(st,15) if len(st)>15 else st
    col=tuple(L['color'][::-1])+(255,); pts=[T(p) for p in pts]
    if cfg['conf']=='low':
        d_col=col[:3]+(235,)
        dashed([(p[0],p[1]) for p in pts],d_col,max(3,W0-3),14,10)
    else:
        # split into strong / weak runs
        run=[pts[0]]; strong=st[0]>=thr
        for i in range(1,len(pts)):
            s=st[i]>=thr
            run.append(pts[i])
            if s!=strong or i==len(pts)-1:
                if strong: d.line(run,fill=(255,255,255,170),width=W0+4,joint='curve'); d.line(run,fill=col,width=W0,joint='curve')
                else: dashed(run,col,max(3,W0-2),12,9)
                run=[pts[i]]; strong=s
    # number badge
    f=cfg.get('at',0.5); p=pts[min(len(pts)-1,int(f*(len(pts)-1)))]
    ox,oy=cfg.get('off',[22,-22]); cx,cy=p[0]+ox,p[1]+oy; r=17
    d.ellipse((cx-r,cy-r,cx+r,cy+r),fill=(255,255,255,240),outline=col,width=3)
    fn=ImageFont.truetype(FB,20); tw=d.textlength(k,font=fn); d.text((cx-tw/2,cy-12),k,font=fn,fill=col)
for R in sp.get('regions',[]):
    cx,cy=T(R['c']); a,b=R['ax'][0]*sc,R['ax'][1]*sc; col=tuple(R['color'])+(255,)
    n=72
    for i in range(0,n,2):
        t0,t1=2*math.pi*i/n,2*math.pi*(i+1)/n
        d.line([(cx+a*math.cos(t0),cy+b*math.sin(t0)),(cx+a*math.cos(t1),cy+b*math.sin(t1))],fill=col,width=3)
    fn=ImageFont.truetype(FB,20); lx,ly=cx+R.get('loff',[0,0])[0],cy+R.get('loff',[0,0])[1]; r=17
    d.ellipse((lx-r,ly-r,lx+r,ly+r),fill=(255,255,255,240),outline=col,width=3)
    tw=d.textlength(R['label'],font=fn); d.text((lx-tw/2,ly-12),R['label'],font=fn,fill=col)
im=Image.alpha_composite(im.convert('RGBA'),ov).convert('RGB')
# legend
fn=ImageFont.truetype(F,19); ft=ImageFont.truetype(FB,23); fs=ImageFont.truetype(F,16)
Wd=im.size[0]; items=[(k,c) for k,c in sp['lines'].items()]+[(R['label'],R) for R in sp.get('regions',[])]
def wrap(txt,font,maxw):
    out=[];line=''
    for w in txt.split():
        t=(line+' '+w).strip()
        if d2.textlength(t,font=font)<=maxw: line=t
        else: out.append(line); line=w
    out.append(line); return out
tmp=Image.new('RGB',(10,10)); d2=ImageDraw.Draw(tmp)
rows=[]
for k,c in items:
    rows.append((k,c,wrap(c['text'],fn,Wd-110)))
H=60+sum(len(r[2])*25+10 for r in rows)+70
leg=Image.new('RGB',(Wd,H),(255,255,255)); dl=ImageDraw.Draw(leg)
dl.text((20,16),sp['title'],font=ft,fill=(30,30,30)); y=58
for k,c,ls in rows:
    if 'color' in c and isinstance(c['color'],list) and k not in P: col=tuple(c['color'])
    else: col=tuple(P[k]['color'][::-1])
    dl.ellipse((22,y,54,y+32),outline=col,width=3); tw=dl.textlength(k,font=ImageFont.truetype(FB,18))
    dl.text((38-tw/2,y+5),k,font=ImageFont.truetype(FB,18),fill=col)
    for j,l in enumerate(ls): dl.text((70,y+4+j*25),l,font=fn,fill=(30,30,30))
    y+=len(ls)*25+10
for j,l in enumerate(wrap(sp['note'],fs,Wd-40)): dl.text((20,y+8+j*21),l,font=fs,fill=(90,90,90))
out=Image.new('RGB',(Wd,im.size[1]+H),(255,255,255)); out.paste(im,(0,0)); out.paste(leg,(0,im.size[1]))
out.save(sp['out'],quality=92); print(out.size)
