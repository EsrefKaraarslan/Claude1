#!/usr/bin/env python3
"""Kişi bazında eğitim/doğrulama/test ayrımı (aynı kişinin eli iki kümede olmaz).
python3 ayir.py PLSU_11K_ESLESME.json CIKTI.json"""
import sys, json, random
m = json.load(open(sys.argv[1]))
ids = sorted({v['id'] for v in m.values()})
random.Random(20261214).shuffle(ids)
n = len(ids)
grp = {i: ('egitim' if k < 0.70 * n else 'dogrulama' if k < 0.85 * n else 'test') for k, i in enumerate(ids)}
out = {img: grp[v['id']] for img, v in m.items()}
json.dump(out, open(sys.argv[2], 'w'), indent=0)
from collections import Counter
print(Counter(out.values()), 'kişi', Counter(grp.values()))
