#!/usr/bin/env python3
"""Eğitilmiş U-Net'i telefonda çalışacak LiteRT (.tflite) biçimine çevirir ve çıktıyı PyTorch ile karşılaştırır.
litert-torch gerektirir (ayrı sanal ortamda kurun):  python3 litert_cevir.py MODEL.pt CIKTI.tflite [K]
Girdi NHWC (1,K,K,3) float32 Lab-normalleştirilmiş; çıktı NHWC (1,K,K,5): [çizgi logit, 4 ad logiti]."""
import sys, os
import numpy as np, torch
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from ag import UNet


class NHWC(torch.nn.Module):
    def __init__(self, net):
        super().__init__(); self.net = net

    def forward(self, x):
        return self.net(x.permute(0, 3, 1, 2)).permute(0, 2, 3, 1)


def main():
    src, dst = sys.argv[1:3]
    K = int(sys.argv[3]) if len(sys.argv) > 3 else 384
    ck = torch.load(src, map_location='cpu', weights_only=False)
    net = UNet(k=tuple(ck.get('k', (16, 32, 64, 128, 192))), cikis=ck.get('cikis', 1))
    net.load_state_dict(ck['durum']); net.eval()
    m = NHWC(net).eval()
    import litert_torch
    x = torch.randn(1, K, K, 3)
    edge = litert_torch.convert(m, (x,))
    edge.export(dst)
    y = edge(x)
    y = y.numpy() if hasattr(y, 'numpy') else np.asarray(y)
    with torch.no_grad():
        z = m(x).numpy()
    print('boyut MB', round(os.path.getsize(dst) / 1e6, 2), 'en büyük fark', float(np.abs(y - z).max()), 'eşik', ck.get('esik'))


if __name__ == '__main__':
    main()
