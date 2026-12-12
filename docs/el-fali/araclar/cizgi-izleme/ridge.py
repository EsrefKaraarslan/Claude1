#!/usr/bin/env python3
"""ridge.py NAME x0,y0,x1,y1 -> trace/NAME_ridge.npy (float), trace/NAME_roi.jpg, trace/NAME_auto.jpg
Multi-scale Sato ridge (dark creases) on fused image ROI; automatic skeleton overlay of long creases."""
import sys, numpy as np, cv2
from skimage.filters import sato, apply_hysteresis_threshold
from skimage.morphology import skeletonize, remove_small_objects
from skimage.measure import label
import os; S=os.environ.get('EL_CALISMA', os.getcwd())  # çalışma klasörü (fused/ ve trace/ alt klasörleri)
name=sys.argv[1]; x0,y0,x1,y1=[int(v) for v in sys.argv[2].split(',')]
sig=[float(s) for s in (sys.argv[3].split(',') if len(sys.argv)>3 else '2.5,3.5,5,7'.split(','))]
im=cv2.imread(f'{S}/fused/{name}_fused.jpg')[y0:y1,x0:x1]
cv2.imwrite(f'{S}/trace/{name}_roi.jpg',im)
lab=cv2.cvtColor(im,cv2.COLOR_BGR2LAB)
L=lab[:,:,0].astype(np.float32)
# flatten illumination
bg=cv2.GaussianBlur(L,(0,0),25)
Lf=(L-bg)
Lf=(Lf-Lf.min())/(np.ptp(Lf)+1e-6)
r=sato(Lf,sigmas=sig,black_ridges=True)
r=r/np.percentile(r,99.7); r=np.clip(r,0,1)
np.save(f'{S}/trace/{name}_ridge.npy',r.astype(np.float32))
hi,lo=np.percentile(r,96),np.percentile(r,88)
m=apply_hysteresis_threshold(r,lo,hi)
sk=skeletonize(m)
lb=label(sk,connectivity=2)
cnt=np.bincount(lb.ravel()); keep=np.zeros_like(cnt,bool); keep[1:]=cnt[1:]>=int(sys.argv[4]) if len(sys.argv)>4 else cnt[1:]>=60
sk2=keep[lb]
ov=im.copy()
ov=cv2.addWeighted(ov,0.75,np.full_like(ov,255),0.25,0)
k=cv2.dilate(sk2.astype(np.uint8),np.ones((3,3),np.uint8))
ov[k>0]=(0,0,255)
cv2.imwrite(f'{S}/trace/{name}_auto.jpg',ov)
vis=(255-(r*255)).astype(np.uint8)
cv2.imwrite(f'{S}/trace/{name}_ridgevis.jpg',vis)
print(name,im.shape,'kept comps',keep.sum())
