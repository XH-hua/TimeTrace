"""Pixel diagnostics: compare two screenshots region by region.

Usage:
  python shot-diff.py a.png b.png                 # mean abs diff over the whole frame
  python shot-diff.py a.png b.png 0 0 1080 600    # ...over one rectangle
"""
import sys
import numpy as np
from PIL import Image

a, b = sys.argv[1], sys.argv[2]
box = None
if len(sys.argv) >= 7:
    box = tuple(int(v) for v in sys.argv[3:7])

ia = np.asarray(Image.open(a).convert("RGB"), dtype=np.int16)
ib = np.asarray(Image.open(b).convert("RGB"), dtype=np.int16)
if ia.shape != ib.shape:
    print("size mismatch", ia.shape, ib.shape)
    sys.exit(1)

if box:
    l, t, r, bo = box
    ia, ib = ia[t:bo, l:r], ib[t:bo, l:r]

d = np.abs(ia - ib)
print(f"{a} vs {b}  box={box or 'full'}  shape={ia.shape}")
print(f"  mean abs diff per channel : {d.mean():.3f}")
print(f"  max  abs diff             : {d.max()}")
print(f"  pixels changed > 8        : {(d.max(axis=2) > 8).mean() * 100:.2f}%")
