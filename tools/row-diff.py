"""Where do two renders of the same screen differ? Row by row.

A whole-frame mean hides the answer: changing the frosted bars' blur moves a few hundred rows
of a 2400-row screen and leaves the rest identical, so the interesting number is not 0.4 but
"rows 300-560". This prints the per-band profile plus the single worst rows, which is enough
to say *which* piece of chrome a tuning change actually touched.

    python tools/row-diff.py a.png b.png [band]
"""
import sys

import numpy as np
from PIL import Image

a_path, b_path = sys.argv[1], sys.argv[2]
band = int(sys.argv[3]) if len(sys.argv) > 3 else 100

a = np.asarray(Image.open(a_path).convert("L"), dtype=np.int16)
b = np.asarray(Image.open(b_path).convert("L"), dtype=np.int16)
if a.shape != b.shape:
    print("size mismatch", a.shape, b.shape)
    sys.exit(1)

rows = np.abs(a - b).mean(axis=1)
height = a.shape[0]
print(f"{a_path}\n  vs {b_path}   {a.shape[1]}x{height}   overall mean {rows.mean():.3f}")
print(f"  {'band':>13}  {'mean':>7}  {'max':>6}")
for top in range(0, height, band):
    window = rows[top:min(top + band, height)]
    print(f"  {top:5d}-{top + len(window):<7d}  {window.mean():7.3f}  {window.max():6.1f}")

worst = np.argsort(rows)[::-1][:6]
print("  worst rows:", ", ".join(f"y{int(y)}({rows[y]:.1f})" for y in sorted(worst)))
