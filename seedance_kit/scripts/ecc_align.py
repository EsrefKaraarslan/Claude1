#!/usr/bin/env python3
"""İki kareyi hizalama (aynı çekimin ortasından birleştirilen iki klip arasındaki kadraj kayması).

1) Ölç:     python3 ecc_align.py measure <A.mp4> <A_kare_no> <B.mp4> <B_kare_no> [--mask y0:y1,...]
   A'nın karesi referans, B'nin karesi hizalanacak olan. Çıktı: korelasyon (cc) ve 2x3 affine matris.
   - cc ~0.99+ ve ölçek 0.96-1.04 -> küçük kayma, "apply" ile düzelt (testte ölçek 1.033 çıktı, kalan sapma <0.1 px).
   - ölçek 1'den %10'dan fazla farklı (testte 0.76 = %31 yakınlaşma) -> model kadrajı değiştirmiş;
     warp kurtarmaz (kırpma = çözünürlük kaybı), o kısmı kullanma.
   --mask: hareketli kişiyi dışarıda bırakmak için sadece sabit arka plan bantlarını kullan.
           Biçim "satır0:satır1" veya "s:sütun0:sütun1" (virgülle birden çok). Örn: 0:200,880:1280,s:0:120,s:600:720

2) Uygula:  python3 ecc_align.py apply <B.mp4> <ilk_kare> <kare_sayisi> <cikti.mp4> "a b c d e f"
   (matris satır satır 6 sayı). Çıktı yüksek kaliteli ara dosyadır (crf 12, sessiz); kurguda kullan.
"""
import sys, subprocess
import cv2, numpy as np

W_, H_ = 720, 1280

def frame(v, n, gray=True):
    pf = "gray" if gray else "bgr24"
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", v, "-vf", f"select='eq(n,{n})'", "-frames:v", "1",
                          "-f", "rawvideo", "-pix_fmt", pf, "-"], capture_output=True, check=True).stdout
    shp = (H_, W_) if gray else (H_, W_, 3)
    return np.frombuffer(raw, np.uint8).reshape(shp)

def parse_mask(s):
    m = np.zeros((H_, W_), np.uint8)
    for part in s.split(","):
        p = part.split(":")
        if p[0] == "s": m[:, int(p[1]):int(p[2])] = 1
        else: m[int(p[0]):int(p[1]), :] = 1
    return m

if sys.argv[1] == "measure":
    A, an, B, bn = sys.argv[2], int(sys.argv[3]), sys.argv[4], int(sys.argv[5])
    mask = parse_mask(sys.argv[sys.argv.index("--mask") + 1]) if "--mask" in sys.argv else None
    a = frame(A, an).astype(np.float32) / 255; b = frame(B, bn).astype(np.float32) / 255
    w = np.eye(2, 3, dtype=np.float32)
    # template=B, input=A: çıkan matris doğrudan B'ye warpAffine ile uygulanınca B, A'ya oturur
    cc, w = cv2.findTransformECC(b, a, w, cv2.MOTION_AFFINE,
                                 (cv2.TERM_CRITERIA_EPS | cv2.TERM_CRITERIA_COUNT, 200, 1e-6), mask, 5)
    print(f"cc {cc:.4f}"); print("matris:", " ".join(f"{x:.6g}" for x in w.flatten()))
    print(f"ölçek x {w[0,0]:.3f} y {w[1,1]:.3f}, kayma x {w[0,2]:.1f}px y {w[1,2]:.1f}px")
elif sys.argv[1] == "apply":
    B, first, cnt, out = sys.argv[2], int(sys.argv[3]), int(sys.argv[4]), sys.argv[5]
    w = np.array([float(x) for x in sys.argv[6].split()], np.float32).reshape(2, 3)
    dec = subprocess.Popen(["ffmpeg", "-v", "error", "-i", B, "-vf", f"select='gte(n,{first})'", "-vsync", "0",
                            "-frames:v", str(cnt), "-f", "rawvideo", "-pix_fmt", "bgr24", "-"], stdout=subprocess.PIPE)
    enc = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "bgr24", "-s", f"{W_}x{H_}",
                            "-r", "24", "-i", "-", "-c:v", "libx264", "-crf", "12", "-pix_fmt", "yuv420p", out],
                           stdin=subprocess.PIPE)
    for _ in range(cnt):
        buf = dec.stdout.read(W_ * H_ * 3)
        if len(buf) < W_ * H_ * 3: break
        f = np.frombuffer(buf, np.uint8).reshape(H_, W_, 3)
        enc.stdin.write(cv2.warpAffine(f, w, (W_, H_), flags=cv2.INTER_LANCZOS4,
                                       borderMode=cv2.BORDER_REPLICATE).tobytes())
    enc.stdin.close(); enc.wait(); print("yazıldı:", out)
else:
    print(__doc__)
