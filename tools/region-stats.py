"""How much contrast is there in one rectangle? For "can this actually be read" questions.

`edge-energy.py` answers "how sharp is this band", which is the wrong question for a glyph on a
background: two screenshots can have identical edge energy and wildly different legibility. This
reports the luminance spread and where the mass sits, so a claim like "the status bar icons are
washed out in the glass tier" becomes a few numbers instead of an impression.

    python tools/region-stats.py shot.png 55,35,230,95 [more.png ...]
"""
import sys

import numpy as np
from PIL import Image

args = sys.argv[1:]
box = None
# The rectangle may come first or last; it is the one argument that is only digits and commas.
for argument in list(args):
    if "," in argument and argument.replace(",", "").isdigit():
        box = tuple(int(v) for v in argument.split(","))
        args.remove(argument)
        break

for path in args:
    grey = np.asarray(Image.open(path).convert("L"), dtype=np.float32)
    region = grey[box[1]:box[3], box[0]:box[2]] if box else grey
    low, high = np.percentile(region, 2), np.percentile(region, 98)
    print(
        f"{path}\n"
        f"  box {box or 'full'}  mean {region.mean():6.1f}"
        f"  p2 {low:6.1f}  p98 {high:6.1f}  min {region.min():5.0f}  max {region.max():5.0f}"
        f"  spread {high - low:5.1f}"
    )
