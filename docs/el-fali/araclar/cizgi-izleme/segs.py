#!/usr/bin/env python3
"""segs.py NAME [hi_pct lo_pct minlen erode] -> trace/NAME_segs.jpg (numbered crease segments), trace/NAME_segs.npz"""
import sys, numpy as np, cv2, colorsys
from skimage.filters import apply_hysteresis_threshold
from skimage.morphology import skeletonize
from skimage.measure import label, regionprops
import os; S=os.environ.get('EL_CALISMA', os.getcwd())  # çalışma klasörü (fused/ ve trace/ alt klasörleri)
name=sys.argv[1]
hi_p=float(sys.argv[2]) if len(sys.argv)>2 else 93
lo_p=float(sys.argv[3]) if len(sys.argv)>3 else 82
minlen=int(sys.argv[4]) if len(sys.argv)>4 else 50
er=int(sys.argv[5]) if len(sys.argv)>5 else 30
im=cv2.imread(f'{S}/trace/{name}_roi.jpg'); r=np.load(f'{S}/trace/{name}_ridge.npy')
lab=cv2.cvtColor(im,cv2.COLOR_BGR2LAB); a=lab[:,:,1].astype(int); Lc=lab[:,:,0].astype(int)
skin=((a>133)&(Lc>90)).astype(np.uint8)
n,lb,st,_=cv2.connectedComponentsWithStats(skin); big=1+np.argmax(st[1:,4]); skin=(lb==big).astype(np.uint8)
skin=cv2.morphologyEx(skin,cv2.MORPH_CLOSE,np.ones((41,41),np.uint8))
skin=cv2.erode(skin,np.ones((er,er),np.uint8))
rr=r*skin
vals=rr[skin>0]
m=apply_hysteresis_threshold(rr,np.percentile(vals,lo_p),np.percentile(vals,hi_p))
sk=skeletonize(m)
lbl=label(sk,connectivity=2)
props=[p for p in regionprops(lbl) if p.area>=minlen]
ov=cv2.addWeighted(im,0.7,np.full_like(im,255),0.3,0)
cv2.drawContours(ov,cv2.findContours(skin,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_SIMPLE)[0],-1,(160,160,160),1)
keep={}
for i,p in enumerate(sorted(props,key=lambda p:-p.area)):
    h=(i*0.618)%1; c=tuple(int(255*v) for v in colorsys.hsv_to_rgb(h,0.9,0.85))[::-1]
    pts=p.coords
    for y,x in pts: cv2.circle(ov,(int(x),int(y)),2,c,-1)
    keep[i+1]=pts
    y,x=pts[len(pts)//2]
    cv2.putText(ov,str(i+1),(int(x)+4,int(y)-4),cv2.FONT_HERSHEY_SIMPLEX,0.8,(0,0,0),4)
    cv2.putText(ov,str(i+1),(int(x)+4,int(y)-4),cv2.FONT_HERSHEY_SIMPLEX,0.8,c,2)
cv2.imwrite(f'{S}/trace/{name}_segs.jpg',ov)
np.savez(f'{S}/trace/{name}_segs.npz',**{str(k):v for k,v in keep.items()},skin=skin)
print(name,'segments',len(keep))
