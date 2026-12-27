from PIL import Image, ImageDraw, ImageFont
import os

SS = 2  # supersample the whole badge for clean edges
SIZE = 512 * SS
W = SIZE
img = Image.new("RGBA", (W, W), (0, 0, 0, 0))
d = ImageDraw.Draw(img)

def s(v):
    return int(v * SS)

# Rounded dark tile with cyan rim.
d.rounded_rectangle((s(20), s(20), s(492), s(492)), radius=s(96),
                    fill=(11, 21, 36, 255), outline=(0, 198, 255, 255), width=s(16))
# Slight top highlight band.
d.rounded_rectangle((s(48), s(48), s(464), s(232)), radius=s(70), fill=(19, 37, 62, 255))
d.rounded_rectangle((s(48), s(226), s(464), s(240)), radius=s(7), fill=(0, 198, 255, 120))

# Monitor icon in the lower half.
d.rounded_rectangle((s(110), s(292), s(402), s(414)), radius=s(20),
                    outline=(235, 247, 255, 255), width=s(17))
d.rectangle((s(226), s(414), s(286), s(452)), fill=(235, 247, 255, 255))
d.rounded_rectangle((s(168), s(448), s(344), s(474)), radius=s(12), fill=(235, 247, 255, 255))
# Corner ticks inside the display.
for cx, cy, dx, dy in ((154, 332, 1, 1), (358, 332, -1, 1), (154, 374, 1, -1), (358, 374, -1, -1)):
    d.line((s(cx), s(cy), s(cx + 34 * dx), s(cy)), fill=(0, 210, 255, 255), width=s(9))
    d.line((s(cx), s(cy), s(cx), s(cy + 26 * dy)), fill=(0, 210, 255, 255), width=s(9))

# HD wordmark.
font_path = None
for p in ("/System/Library/Fonts/Supplemental/Arial Bold.ttf",
          "/System/Library/Fonts/Supplemental/Arial.ttf",
          "/Library/Fonts/Arial Bold.ttf"):
    if os.path.exists(p):
        font_path = p
        break
font = ImageFont.truetype(font_path, s(176)) if font_path else ImageFont.load_default()
text = "HD"
bbox = d.textbbox((0, 0), text, font=font)
tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
tx = (W - tw) / 2 - bbox[0]
ty = s(58) - bbox[1]
d.text((tx + s(6), ty + s(8)), text, font=font, fill=(0, 0, 0, 140))
d.text((tx, ty), text, font=font, fill=(245, 252, 255, 255), stroke_width=s(5), stroke_fill=(0, 122, 176, 255))

img = img.resize((128, 128), Image.LANCZOS)
out = "/Users/admin/1145/StS-FullscreenHD/src/main/resources/fullscreenhd/badge.png"
img.save(out)
print("wrote", out, img.size)
