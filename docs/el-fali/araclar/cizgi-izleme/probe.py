import sys, json, math, numpy as np, cv2
sys.argv=[sys.argv[0]]+sys.argv[1:]
import os; S=os.environ.get('EL_CALISMA', os.getcwd())  # çalışma klasörü (fused/ ve trace/ alt klasörleri)
name,pj=sys.argv[1],sys.argv[2]; thr=float(sys.argv[3]) if len(sys.argv)>3 else 0.045
r=np.load(f'{S}/trace/{name}_ridge.npy'); rs=cv2.GaussianBlur(r,(0,0),2.0); H,W=rs.shape
P=json.load(open(pj))
def track(pts,thr,step=6,maxsteps=300):
    p=np.array(pts[-1],float); q=np.array(pts[-20],float); d=p-q; d/=np.linalg.norm(d)+1e-9
    ext=[]; vals=[]
    for _ in range(maxsteps):
        best=None
        for da in np.linspace(-0.4,0.4,11):
            c,s=math.cos(da),math.sin(da); dd=np.array([d[0]*c-d[1]*s,d[0]*s+d[1]*c]); n=p+dd*step
            x,y=int(round(n[0])),int(round(n[1]))
            if not(0<=x<W and 0<=y<H): continue
            v=rs[y,x]-0.1*abs(da)
            if best is None or v>best[0]: best=(v,n,dd,rs[y,x])
        if best is None: break
        vals.append(best[3])
        # stop if the mean of last 4 steps below thr
        if len(vals)>=4 and np.mean(vals[-4:])<thr: ext=ext[:-3]; break
        p=best[1]; d=0.7*d+0.3*best[2]; d/=np.linalg.norm(d); ext.append((int(p[0]),int(p[1])))
    return ext
res={}
for k,L in P.items():
    pts=[tuple(p) for p in L['path']]
    e1=track(pts,thr); e0=track(list(reversed(pts)),thr)
    res[k]={'end_ext':e1,'start_ext':e0}
    print(k,L['label'],'start',pts[0],'+%dpx ->'%(len(e0)*6),e0[-1] if e0 else '-', '| end',pts[-1],'+%dpx ->'%(len(e1)*6),e1[-1] if e1 else '-')
json.dump(res,open(pj.replace('.json','_probe.json'),'w'))
