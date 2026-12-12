#!/usr/bin/env python3
"""tracer.py SPEC.json -> traces crease-following paths.
SPEC: {"name":..., "lines":[{"id":"1","label":..., "color":[b,g,r], "pts":[[x,y],...], "extend":[0|1,0|1]}], "out":...}
Paths follow min-cost route on ridge map between waypoints; ends optionally extended by ridge tracking; weak parts dashed."""
import sys, json, math, numpy as np, cv2
from skimage.graph import route_through_array
import os; S=os.environ.get('EL_CALISMA', os.getcwd())  # çalışma klasörü (fused/ ve trace/ alt klasörleri)
spec=json.load(open(sys.argv[1]))
name=spec['name']
r=np.load(f'{S}/trace/{name}_ridge.npy').astype(np.float64)
rs=cv2.GaussianBlur(r,(0,0),2.0)
cost=1.0/(rs+0.02)**1.5
H,W=r.shape
def route(a,b):
    p,_=route_through_array(cost,(int(a[1]),int(a[0])),(int(b[1]),int(b[0])),fully_connected=True,geometric=True)
    return [(x,y) for y,x in p]
def track(path,thr,maxsteps=400,step=6):
    # extend from last point of path along its direction while ridge stays above thr
    pts=list(path)
    if len(pts)<15: return []
    p=np.array(pts[-1],float); q=np.array(pts[-15],float); d=p-q; d/=np.linalg.norm(d)+1e-9
    ext=[]
    for _ in range(maxsteps):
        best=None
        for da in np.linspace(-0.45,0.45,13):
            c,s=math.cos(da),math.sin(da); dd=np.array([d[0]*c-d[1]*s,d[0]*s+d[1]*c])
            n=p+dd*step
            x,y=int(round(n[0])),int(round(n[1]))
            if not(0<=x<W and 0<=y<H): continue
            v=rs[y,x]-0.15*abs(da)
            if best is None or v>best[0]: best=(v,n,dd,rs[y,x])
        if best is None or best[3]<thr: break
        p=best[1]; d=0.6*d+0.4*best[2]; d/=np.linalg.norm(d)
        ext.append((int(p[0]),int(p[1])))
    return ext
out={}
for L in spec['lines']:
    pts=L['pts']; path=[]
    for a,b in zip(pts[:-1],pts[1:]):
        seg=route(a,b); path+= seg if not path else seg[1:]
    thr=L.get('thr',spec.get('thr',0.18))
    ext=L.get('extend',[0,0])
    if ext[1]: path=path+track(path,thr)
    if ext[0]: path=list(reversed(track(list(reversed(path)),thr)))+path
    vals=np.array([rs[y,x] for x,y in path])
    sm=np.convolve(vals,np.ones(15)/15,mode='same')
    # trim weak ends
    if L.get('trim',1):
        good=np.where(sm>=thr)[0]
        if len(good): path=path[good[0]:good[-1]+1]; sm=sm[good[0]:good[-1]+1]
    out[L['id']]={'path':path,'strength':sm.tolist(),'label':L.get('label',''),'color':L.get('color',[0,0,255])}
    weak=(sm<thr).mean()
    print(L['id'],L.get('label',''),'len',len(path),'start',path[0],'end',path[-1],'weak%',round(100*weak),'median r',round(float(np.median(sm)),2))
json.dump(out,open(spec['out'],'w'))
