#!/usr/bin/env python3
"""ovzoom.py NAME PATHS.json x0,y0,x1,y1 W OUT [kinds] [ids] -- crop kinds, overlay paths (thin) + 50px grid w/ labels"""
import sys, json, numpy as np, cv2
import os; S=os.environ.get('EL_CALISMA', os.getcwd())  # çalışma klasörü (fused/ ve trace/ alt klasörleri)
name,pj,box,W,out=sys.argv[1],sys.argv[2],sys.argv[3],int(sys.argv[4]),sys.argv[5]
kinds=(sys.argv[6] if len(sys.argv)>6 else 'roi,ridgevis').split(',')
ids=sys.argv[7].split(',') if len(sys.argv)>7 else None
x0,y0,x1,y1=[int(v) for v in box.split(',')]
P=json.load(open(pj)) if pj!='-' else {}
sc=W/(x1-x0); panels=[]
for k in kinds:
    im=cv2.imread(f'{S}/trace/{name}_{k}.jpg')
    if k=='roi': im=cv2.convertScaleAbs(im,alpha=1.6,beta=-110)
    c=cv2.resize(im[y0:y1,x0:x1],None,fx=sc,fy=sc,interpolation=cv2.INTER_CUBIC)
    for g in range((x0//50+1)*50,x1,50):
        X=int((g-x0)*sc); cv2.line(c,(X,0),(X,c.shape[0]),(0,0,255) if g%100==0 else (150,150,255),1)
        if g%100==0: cv2.putText(c,str(g),(X+2,14),cv2.FONT_HERSHEY_SIMPLEX,0.45,(0,0,255),1)
    for g in range((y0//50+1)*50,y1,50):
        Y=int((g-y0)*sc); cv2.line(c,(0,Y),(c.shape[1],Y),(0,0,255) if g%100==0 else (150,150,255),1)
        if g%100==0: cv2.putText(c,str(g),(2,Y-3),cv2.FONT_HERSHEY_SIMPLEX,0.45,(0,0,255),1)
    for kk,L in P.items():
        if ids and kk not in ids: continue
        pts=((np.array(L['path'])-[x0,y0])*sc).astype(np.int32)
        cv2.polylines(c,[pts],False,tuple(L['color']),1,cv2.LINE_AA)
        m=pts[len(pts)//2]; cv2.putText(c,kk,(int(m[0])+4,int(m[1])-4),cv2.FONT_HERSHEY_SIMPLEX,0.6,tuple(L['color']),2)
    panels.append(c); panels.append(np.full((6,c.shape[1],3),255,np.uint8))
o=np.vstack(panels[:-1]); cv2.imwrite(out,o); print(o.shape)
