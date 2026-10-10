"""Does the frosted band jitter more than the content under it actually moves?

The reported flicker is not a 60 Hz phenomenon. It is most visible when the list is scrolled
*slowly*, which is the one regime a 5 fps capture can resolve: at ~2px of scroll between frames
the band behind a blur should barely change, so any frame-to-frame difference in the band that is
large next to the same difference measured on sharp content is the artifact rather than motion.

    python tools/band-jitter.py 340,540 700,1000 frames/*.raw

Band 1 is the frosted band being judged; band 2 is a sharp reference (plain list content) that
measures how far the content actually moved between the two frames. Prints one line per
consecutive pair and a summary. Frames are raw `screencap` dumps or PNGs.
"""
import glob
import sys

import numpy as np
from PIL import Image


def load(path):
    with open(path, "rb") as handle:
        raw = handle.read()
    if raw[:8] == b"\x89PNG\r\n\x1a\n":
        return np.asarray(Image.open(path).convert("L"), dtype=np.int16)
    width, height = (int(v) for v in np.frombuffer(raw[:8], dtype="<u4"))
    body = np.frombuffer(raw[16:16 + width * height * 4], dtype=np.uint8)
    return body.reshape(height, width, 4)[:, :, 0].astype(np.int16)


bar = tuple(int(v) for v in sys.argv[1].split(","))
ref = tuple(int(v) for v in sys.argv[2].split(","))
paths = []
for argument in sys.argv[3:]:
    paths.extend(sorted(glob.glob(argument)))
if len(paths) < 2:
    print("need at least two frames")
    sys.exit(1)

frames = [load(p) for p in paths]
ratios = []
print(f"{len(frames)} frames   bar y{bar[0]}-{bar[1]}   ref y{ref[0]}-{ref[1]}")
for i in range(len(frames) - 1):
    a, b = frames[i], frames[i + 1]
    d_bar = float(np.abs(b[bar[0]:bar[1]] - a[bar[0]:bar[1]]).mean())
    d_ref = float(np.abs(b[ref[0]:ref[1]] - a[ref[0]:ref[1]]).mean())
    ratio = d_bar / d_ref if d_ref > 0.01 else float("nan")
    ratios.append(ratio)
    print(f"  {paths[i][-14:]} -> {paths[i + 1][-14:]}   bar {d_bar:6.3f}  ref {d_ref:6.3f}  bar/ref {ratio:6.2f}")

good = [r for r in ratios if r == r]
if good:
    print(f"  median bar/ref {np.median(good):.2f}   mean {np.mean(good):.2f}   pairs {len(good)}")
