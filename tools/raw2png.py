"""Turn a raw `screencap` dump into a PNG, optionally cropped and upscaled.

`screencap` without `-p` skips PNG encoding, and that is the whole reason this exists: the
encoder costs ~700ms per frame on the emulator while raw costs ~20ms, so a burst of frames
during a scroll is only practical in raw. Measured on timetrace36: 1.4 fps as PNG against
5.2 fps raw.

The dump is not bare pixels. It starts with a 16-byte header (width, height, format,
dataspace as four little-endian uint32), which is why a 1080x2400 screen produces a file of
exactly w*h*4 + 16 bytes.

    python tools/raw2png.py frames/r1.raw out.png 0,220,1080,560 2

Positional: source, output, optional "x0,y0,x1,y1" crop, optional integer upscale.
"""
import sys

import numpy as np
from PIL import Image

src, out = sys.argv[1], sys.argv[2]
crop = [int(v) for v in sys.argv[3].split(",")] if len(sys.argv) > 3 else None
scale = int(sys.argv[4]) if len(sys.argv) > 4 else 1

with open(src, "rb") as handle:
    raw = handle.read()

if raw[:8] == b"\x89PNG\r\n\x1a\n":
    image = Image.open(src).convert("RGB")
    header = "png"
else:
    width, height = (int(v) for v in np.frombuffer(raw[:8], dtype="<u4"))
    body = np.frombuffer(raw[16:16 + width * height * 4], dtype=np.uint8)
    image = Image.fromarray(body.reshape(height, width, 4)[:, :, :3], "RGB")
    header = f"raw {width}x{height}"

if crop:
    image = image.crop(tuple(crop))
if scale > 1:
    image = image.resize((image.width * scale, image.height * scale), Image.NEAREST)

image.save(out)
print(f"{src} ({header}) -> {out} {image.width}x{image.height}")
