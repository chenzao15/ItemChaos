import random, math
from PIL import Image, ImageDraw, ImageFilter

S = 128
random.seed(20241212)
img = Image.new("RGB", (S, S), (18, 18, 20))
d = ImageDraw.Draw(img)

# CRT bezel
d.rounded_rectangle([0, 0, S-1, S-1], radius=14, fill=(28, 28, 32))
d.rounded_rectangle([5, 5, S-6, S-6], radius=11, fill=(12, 12, 14))

# screen area
sx0, sy0, sx1, sy1 = 14, 16, S-15, S-14
for y in range(sy0, sy1):
    for x in range(sx0, sx1):
        v = random.randint(30, 245)
        if random.random() < 0.10:
            v = random.randint(200, 255)
        c = (v, v, min(255, v + random.randint(-6, 6)))
        img.putpixel((x, y), c)

# colored snow specks
for _ in range(320):
    x = random.randint(sx0, sx1-1); y = random.randint(sy0, sy1-1)
    img.putpixel((x, y), (random.randint(60,255), random.randint(40,180), random.randint(40,160)))

# scanlines
for y in range(sy0, sy1, 3):
    for x in range(sx0, sx1):
        r, g, b = img.getpixel((x, y))
        img.putpixel((x, y), (int(r*0.55), int(g*0.55), int(b*0.55)))

# vignette + slight blur of the snow
screen = img.crop((sx0, sy0, sx1, sy1))
screen = screen.filter(ImageFilter.GaussianBlur(0.4))
img.paste(screen, (sx0, sy0))
vg = Image.new("L", (sx1-sx0, sy1-sy0), 0)
vd = ImageDraw.Draw(vg)
vd.ellipse([-40, -40, (sx1-sx0)+40, (sy1-sy0)+40], fill=90)
img.paste(Image.new("RGB", vg.size, (0, 0, 0)), (sx0, sy0), vg)

# mushroom (pixel-ish but smooth)
cx = S // 2
cap_y = 46
# stem
d.rounded_rectangle([cx-13, cap_y+26, cx+13, cap_y+56], radius=8, fill=(236, 226, 198), outline=(52, 36, 26), width=3)
# shadow under stem
d.ellipse([cx-20, cap_y+52, cx+20, cap_y+63], fill=(30, 22, 18))

# cap: ellipse + flat bottom
cap_box = [cx-36, cap_y-20, cx+36, cap_y+34]
d.ellipse(cap_box, fill=(196, 34, 36), outline=(58, 18, 16), width=4)
# flatten the bottom of the cap
d.rectangle([cx-36, cap_y+18, cx+36, cap_y+34], fill=(196, 34, 36))
d.line([cx-35, cap_y+33, cx+35, cap_y+33], fill=(120, 20, 18), width=3)

# white spots
spots = [(cx-20, cap_y-4, 9), (cx+12, cap_y-10, 8), (cx+2, cap_y+8, 7), (cx-8, cap_y-14, 6), (cx+24, cap_y+10, 6)]
for (px, py, r) in spots:
    d.ellipse([px-r, py-r, px+r, py+r], fill=(248, 244, 232), outline=(210, 120, 110), width=1)

# highlight
d.arc([cx-30, cap_y-14, cx+30, cap_y+26], 200, 250, fill=(255, 140, 130), width=3)

# CRT glass glare
glare = Image.new("RGBA", (S, S), (0, 0, 0, 0))
gd = ImageDraw.Draw(glare)
gd.polygon([(sx0, sy0), (sx0+46, sy0), (sx0+16, sy1-1), (sx0, sy1-1)], fill=(255, 255, 255, 26))
img = Image.alpha_composite(img.convert("RGBA"), glare).convert("RGB")

img.save(r"J:\DaFEIYU\itemchaos\common\src\main\resources\assets\itemchaos\icon.png", optimize=True)
print("saved")
