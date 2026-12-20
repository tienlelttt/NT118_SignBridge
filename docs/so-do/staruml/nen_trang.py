# Đổ nền trắng cho ảnh PNG xuất từ StarUML (nền trong suốt) và thu nhỏ cho vừa trang báo cáo.
# Dùng: python nen_trang.py <thư mục ảnh xuất> <thư mục đích>
import glob, os, sys
from PIL import Image

Image.MAX_IMAGE_PIXELS = None
src, dst = sys.argv[1], sys.argv[2]
for f in glob.glob(os.path.join(src, "0*.png")):
    im = Image.open(f).convert("RGBA")
    bg = Image.new("RGB", im.size, "white")
    bg.paste(im, mask=im)
    bg.thumbnail((1800, 2400), Image.LANCZOS)
    bg.save(os.path.join(dst, os.path.basename(f)), optimize=True)
