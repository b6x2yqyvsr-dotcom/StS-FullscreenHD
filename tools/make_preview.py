from PIL import Image, ImageDraw, ImageEnhance, ImageFilter, ImageFont
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "docs" / "cover-art.jpg"
BADGE = ROOT / "src" / "main" / "resources" / "fullscreenhd" / "badge.png"
OUT_PNG = ROOT / "docs" / "banner.png"
OUT_JPG = ROOT / "docs" / "workshop-image.jpg"

# Render at 2x and downsample for clean rounded corners / small type.
S = 2
W, H = 1280 * S, 720 * S

CHINESE_FONT = "/System/Library/Fonts/STHeiti Medium.ttc"
LATIN_FONT = "/System/Library/Fonts/Supplemental/Arial Bold.ttf"
LATIN_REGULAR = "/System/Library/Fonts/Supplemental/Arial.ttf"


def font(path, size):
    return ImageFont.truetype(path, size * S)


def cover_crop(image, target_w, target_h, focus_y=0.42):
    """Scale to cover target and crop around a vertical focus point."""
    sw, sh = image.size
    scale = max(target_w / sw, target_h / sh)
    nw, nh = int(round(sw * scale)), int(round(sh * scale))
    resized = image.resize((nw, nh), Image.LANCZOS)
    left = (nw - target_w) // 2
    top = int(round((nh - target_h) * focus_y))
    top = max(0, min(nh - target_h, top))
    return resized.crop((left, top, left + target_w, top + target_h))


art = Image.open(ART).convert("RGB")

# Full-bleed blurred backdrop built from the supplied illustration.
backdrop = cover_crop(art, W, H, focus_y=0.24)
backdrop = backdrop.filter(ImageFilter.GaussianBlur(26 * S))
backdrop = ImageEnhance.Brightness(backdrop).enhance(0.42)
canvas = backdrop.convert("RGBA")

# Navy wash that keeps the left-hand typography readable.
wash = Image.new("RGBA", (W, H), (5, 14, 27, 255))
left_alpha = Image.new("L", (1, H), 255)
right_alpha = Image.new("L", (1, H), 132)
alpha = Image.new("L", (W, H))
row = alpha.load()
for x in range(W):
    if x < 720 * S:
        a = 252
    elif x < 1030 * S:
        a = int(252 * (1 - (x - 720 * S) / (310 * S))) + 100
    else:
        a = 100
    for y in range(H):
        row[x, y] = max(0, min(255, a))
wash.putalpha(alpha)
canvas = Image.alpha_composite(canvas, wash)

draw = ImageDraw.Draw(canvas)

# Top accent.
draw.rectangle((0, 0, W, 6 * S), fill=(0, 198, 255, 255))

# The illustration card on the right.
CARD_H = 660 * S
CARD_W = int(round(CARD_H * art.width / art.height))
CARD_X = W - 58 * S - CARD_W
CARD_Y = 30 * S
card = art.resize((CARD_W, CARD_H), Image.LANCZOS).convert("RGBA")

# Soft drop shadow.
shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
sd = ImageDraw.Draw(shadow)
sd.rounded_rectangle((CARD_X - 8 * S, CARD_Y + 8 * S, CARD_X + CARD_W + 8 * S, CARD_Y + CARD_H + 8 * S),
                     radius=30 * S, fill=(0, 0, 0, 190))
shadow = shadow.filter(ImageFilter.GaussianBlur(16 * S))
canvas = Image.alpha_composite(canvas, shadow)

# Soft cyan/pink halo behind the card.
glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
gd = ImageDraw.Draw(glow)
gd.rounded_rectangle((CARD_X - 10 * S, CARD_Y - 10 * S, CARD_X + CARD_W + 10 * S, CARD_Y + CARD_H + 10 * S),
                      radius=34 * S, fill=(255, 171, 212, 130))
glow = glow.filter(ImageFilter.GaussianBlur(20 * S))
canvas = Image.alpha_composite(canvas, glow)

mask = Image.new("L", (CARD_W, CARD_H), 0)
ImageDraw.Draw(mask).rounded_rectangle((0, 0, CARD_W - 1, CARD_H - 1), radius=26 * S, fill=255)
canvas.paste(card, (CARD_X, CARD_Y), mask)
draw = ImageDraw.Draw(canvas)
draw.rounded_rectangle((CARD_X, CARD_Y, CARD_X + CARD_W, CARD_Y + CARD_H),
                       radius=26 * S, outline=(0, 198, 255, 255), width=2 * S)

# Badge + title.
badge = Image.open(BADGE).convert("RGBA").resize((100 * S, 100 * S), Image.LANCZOS)
canvas.alpha_composite(badge, (64 * S, 58 * S))
draw = ImageDraw.Draw(canvas)

title_font = font(LATIN_FONT, 64)
cn_title_font = font(CHINESE_FONT, 42)
small_cap_font = font(LATIN_FONT, 20)
body_font = font(CHINESE_FONT, 25)
latin_small = font(LATIN_REGULAR, 18)

draw.text((184 * S, 64 * S), "FULLSCREEN HD", font=small_cap_font, fill=(255, 183, 222, 255))
draw.text((180 * S, 96 * S), "全屏高清画质优化", font=cn_title_font, fill=(245, 252, 255, 255))
draw.text((184 * S, 158 * S), "Slay the Spire 1", font=latin_small, fill=(170, 200, 220, 255))

# Feature pills.
def pill(x, y, text, width):
    draw.rounded_rectangle((x, y, x + width, y + 50), radius=14, fill=(10, 32, 52, 236),
                           outline=(0, 180, 236, 235), width=2)
    draw.text((x + 18, y + 9), text, font=body_font, fill=(241, 250, 255, 255))

pill(64 * S, 242 * S, "原生 2560×1600 全屏", 290 * S)
pill(64 * S, 306 * S, "角色选择立绘 2.5K 增强", 356 * S)
pill(64 * S, 370 * S, "不改原文件 · 内存重采样", 308 * S)

draw.text((64 * S, 620 * S), "原生全屏  ·  Retina / 高分屏修复  ·  2.5K 立绘增强",
          font=body_font, fill=(208, 228, 241, 255))
draw.text((64 * S, 666 * S), "ModTheSpire + BaseMod  ·  MIT License  ·  v1.1.0",
          font=latin_small, fill=(132, 170, 195, 255))

final = canvas.convert("RGB").resize((1280, 720), Image.LANCZOS)
final.save(OUT_PNG, optimize=True)
final.save(OUT_JPG, quality=92, optimize=True, progressive=True)
print("wrote", OUT_PNG, OUT_JPG)
