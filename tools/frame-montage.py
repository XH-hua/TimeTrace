"""Stack screencap frames into one contact sheet, so a sequence can be judged at a glance.

Reading five separate images costs five times as much attention as reading one, and a reveal
or a transition is only meaningful as a sequence. Frames are laid out left-to-right,
top-to-bottom in the order given.

    python tools/frame-montage.py sheet.png 0,300,1080,1100 0.4 3 a.raw b.raw c.raw

Positional: output, "x0,y0,x1,y1" crop, scale factor, columns, then the frames. Each frame is
either a raw `screencap` dump or a PNG (see raw2png.py for the raw layout).
"""
import sys

import numpy as np
from PIL import Image

out, crop_arg, scale_arg, cols_arg = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4]
crop = tuple(int(v) for v in crop_arg.split(","))
scale = float(scale_arg)
cols = int(cols_arg)
sources = sys.argv[5:]


def load(path):
    with open(path, "rb") as handle:
        raw = handle.read()
    if raw[:8] == b"\x89PNG\r\n\x1a\n":
        return Image.open(path).convert("RGB")
    width, height = (int(v) for v in np.frombuffer(raw[:8], dtype="<u4"))
    body = np.frombuffer(raw[16:16 + width * height * 4], dtype=np.uint8)
    return Image.fromarray(body.reshape(height, width, 4)[:, :, :3], "RGB")


tiles = []
for source in sources:
    tile = load(source).crop(crop)
    tile = tile.resize((int(tile.width * scale), int(tile.height * scale)), Image.LANCZOS)
    tiles.append(tile)

tile_w, tile_h = tiles[0].size
rows = (len(tiles) + cols - 1) // cols
sheet = Image.new("RGB", (tile_w * cols, tile_h * rows), (255, 0, 255))
for index, tile in enumerate(tiles):
    sheet.paste(tile, ((index % cols) * tile_w, (index // cols) * tile_h))
sheet.save(out)
print(f"{out} {sheet.width}x{sheet.height} from {len(tiles)} frames")
