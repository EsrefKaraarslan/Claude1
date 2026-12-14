"""Küçük U-Net: avuç çizgisi olasılık haritası. CPU'da eğitilebilir ve telefona taşınabilir boyutta."""
import torch
import torch.nn as nn
import torch.nn.functional as F


def blok(a, b):
    return nn.Sequential(
        nn.Conv2d(a, b, 3, padding=1, bias=False), nn.BatchNorm2d(b), nn.ReLU(inplace=True),
        nn.Conv2d(b, b, 3, padding=1, bias=False), nn.BatchNorm2d(b), nn.ReLU(inplace=True))


class UNet(nn.Module):
    def __init__(self, giris=3, k=(16, 32, 64, 128, 192), cikis=1):
        super().__init__()
        self.enc = nn.ModuleList()
        c = giris
        for kk in k:
            self.enc.append(blok(c, kk))
            c = kk
        self.up = nn.ModuleList()
        self.dec = nn.ModuleList()
        for kk in reversed(k[:-1]):
            self.up.append(nn.ConvTranspose2d(c, kk, 2, stride=2))
            self.dec.append(blok(2 * kk, kk))
            c = kk
        self.son = nn.Conv2d(c, cikis, 1)

    def forward(self, x):
        atl = []
        for i, e in enumerate(self.enc):
            x = e(x)
            if i < len(self.enc) - 1:
                atl.append(x)
                x = F.max_pool2d(x, 2)
        for u, d in zip(self.up, self.dec):
            x = u(x)
            x = d(torch.cat([x, atl.pop()], 1))
        return self.son(x)


def girdi_hazirla(bgr_uint8, roi=None):
    """BGR uint8 (H,W,3) -> (3,H,W) float: avuç içi ortalama/sapma ile normalleştirilmiş Lab."""
    import cv2, numpy as np
    lab = cv2.cvtColor(bgr_uint8, cv2.COLOR_BGR2LAB).astype(np.float32)
    if roi is None or roi.sum() < 100:
        roi = np.ones(lab.shape[:2], bool)
    m = lab[roi].mean(0)
    s = lab[roi].std(0) + 1.0
    x = (lab - m) / s
    x[~roi] *= 0.25          # arka planı bastır ama silme
    return x.transpose(2, 0, 1).copy()
