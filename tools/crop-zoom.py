"""Crop + enlarge a region of a screenshot so the top-bar frost can be judged by eye."""
import sys
from PIL import Image

src, dst = sys.argv[1], sys.argv[2]
box = tuple(int(v) for v in sys.argv[3:7])   # left, top, right, bottom
scale = float(sys.argv[7]) if len(sys.argv) > 7 else 2.0

im = Image.open(src).convert("RGB")
crop = im.crop(box)
w, h = crop.size
crop = crop.resize((int(w * scale), int(h * scale)), Image.NEAREST)
crop.save(dst)
print(f"{src} {im.size} -> {dst} crop={box} scale={scale} out={crop.size}")
