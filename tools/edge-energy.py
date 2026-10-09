"""Edge energy by row band: how sharp the content still is at each depth.

A band that still carries text (a live, sharp card) has orders of magnitude more
gradient energy than the same band inside a heavily blurred panel.
"""
import sys
import numpy as np
from PIL import Image

src = sys.argv[1]
bands = [(int(a), int(b)) for a, b in (v.split("-") for v in sys.argv[2:])]

im = np.asarray(Image.open(src).convert("L"), dtype=np.float32)
print(f"{src}  size={im.shape[1]}x{im.shape[0]}")
for top, bottom in bands:
    band = im[top:bottom, :]
    gx = np.abs(np.diff(band, axis=1)).mean()
    gy = np.abs(np.diff(band, axis=0)).mean()
    print(f"  y {top:4d}-{bottom:4d}  edge energy  gx={gx:6.2f}  gy={gy:6.2f}")
