#!/usr/bin/env python3
"""Kapak: Argo görseli + kalın yazı. Çıktı 1280x720 JPG (<2 MB)."""
import sys
from PIL import Image, ImageDraw, ImageFont, ImageEnhance, ImageFilter

src, out = sys.argv[1], sys.argv[2]
L1, L2 = (sys.argv[3] if len(sys.argv) > 3 else "DAD'S"), (sys.argv[4] if len(sys.argv) > 4 else 'SECRET')
FONT = '/usr/share/fonts/opentype/inter/InterDisplay-Black.otf'
W, H = 1280, 720

im = Image.open(src).convert('RGB').resize((W, H), Image.LANCZOS)
im = ImageEnhance.Contrast(im).enhance(1.08)
im = ImageEnhance.Color(im).enhance(1.10)
im = im.filter(ImageFilter.UnsharpMask(radius=1.2, percent=60, threshold=2))

def text_layer(txt, size, fill, xy, stroke=10):
    f = ImageFont.truetype(FONT, size)
    # gölge
    sh = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(sh).text((xy[0] + 6, xy[1] + 8), txt, font=f, fill=(0, 0, 0, 200), stroke_width=stroke, stroke_fill=(0, 0, 0, 200))
    sh = sh.filter(ImageFilter.GaussianBlur(8))
    im.paste(sh, (0, 0), sh)
    ImageDraw.Draw(im).text(xy, txt, font=f, fill=fill, stroke_width=stroke, stroke_fill=(0, 0, 0))
    return ImageDraw.Draw(im).textbbox(xy, txt, font=f, stroke_width=stroke)

x0 = int(sys.argv[5]) if len(sys.argv) > 5 else 352
b1 = text_layer(L1, 104, (255, 255, 255), (x0, 452))
b2 = text_layer(L2, 128, (255, 214, 0), (x0 - 4, b1[3] - 18))
im.save(out, quality=92)
print(out, 'bbox1', b1, 'bbox2', b2)
