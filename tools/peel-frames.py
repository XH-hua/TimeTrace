"""Find the mid-reveal frames in a burst, without looking at 60 pictures.

The theme peel lasts 420ms and `screencap` manages ~5 frames a second, so a burst catches one
or two mid-reveal frames at best and the rest are wholly the old theme or wholly the new one.
A mid-reveal frame is easy to recognise by its histogram: it holds a large light region *and* a
large dark region at the same time, which neither end state does.

    python tools/peel-frames.py frames/g1_*.raw

Prints one line per frame: the share of clearly-light and clearly-dark pixels, sorted so the
best candidates come last. Frames are raw `screencap` dumps or PNGs (see raw2png.py).
"""
import glob
import sys

import numpy as np
from PIL import Image


def load(path):
    with open(path, "rb") as handle:
        raw = handle.read()
    if raw[:8] == b"\x89PNG\r\n\x1a\n":
        return np.asarray(Image.open(path).convert("L"))
    width, height = (int(v) for v in np.frombuffer(raw[:8], dtype="<u4"))
    body = np.frombuffer(raw[16:16 + width * height * 4], dtype=np.uint8)
    return body.reshape(height, width, 4)[:, :, 0]


paths = []
for argument in sys.argv[1:]:
    paths.extend(sorted(glob.glob(argument)))

rows = []
for path in paths:
    grey = load(path)
    light = float((grey > 180).mean() * 100)
    dark = float((grey < 60).mean() * 100)
    rows.append((min(light, dark), path, light, dark))

rows.sort()
for score, path, light, dark in rows:
    flag = ' <== mid-reveal' if score > 8 else ''
    print(f"  light {light:5.1f}%  dark {dark:5.1f}%  {path}{flag}")
