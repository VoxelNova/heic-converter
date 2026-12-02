"""Builds 1080x1920 Google Play screenshots from real app renders (raw/*.png)."""
from PIL import Image, ImageDraw, ImageFilter, ImageFont
import numpy as np, os

K = 2                      # supersampling
W, H = 1080 * K, 1920 * K
FONT_H = "/usr/share/fonts/opentype/inter/InterDisplay-Bold.otf"
FONT_S = "/usr/share/fonts/opentype/inter/Inter-Medium.otf"
FONT_UI = "/usr/share/fonts/opentype/inter/Inter-SemiBold.otf"
YELLOW = (255, 214, 64)
GREEN = (124, 240, 150)

def gradient(c1, c2, glow=None):
    yy, xx = np.mgrid[0:H, 0:W]
    t = np.clip((yy / H) * 0.85 + (xx / W) * 0.15, 0, 1)[..., None]
    arr = np.array(c1) * (1 - t) + np.array(c2) * t
    if glow:  # soft light spot
        gx, gy, gc, gr = glow
        d = np.sqrt((xx - gx * W) ** 2 + (yy - gy * H) ** 2) / (gr * W)
        a = np.clip(1 - d, 0, 1)[..., None] ** 2 * 0.55
        arr = arr * (1 - a) + np.array(gc) * a
    return Image.fromarray(arr.astype("uint8"), "RGB").convert("RGBA")

def status_bar(width, dark):
    h = int(width * 0.06)
    bar = Image.new("RGBA", (width, h), (14, 19, 29, 255) if dark else (246, 248, 254, 255))
    d = ImageDraw.Draw(bar)
    fg = (230, 235, 245) if dark else (25, 28, 35)
    f = ImageFont.truetype(FONT_UI, int(h * 0.42))
    d.text((int(width * 0.07), h // 2), "9:41", font=f, fill=fg, anchor="lm")
    # battery
    bw, bh = int(h * 0.55), int(h * 0.3); x = width - int(width * 0.07) - bw; y = (h - bh) // 2
    d.rounded_rectangle([x, y, x + bw, y + bh], radius=bh // 4, fill=fg)
    # signal bars
    sx = x - int(h * 0.75)
    for i in range(4):
        bh2 = int(bh * (0.4 + i * 0.22)); d.rectangle([sx + i * int(h * 0.12), y + bh - bh2, sx + i * int(h * 0.12) + int(h * 0.07), y + bh], fill=fg)
    # wifi (simple arcs)
    wx = sx - int(h * 0.5)
    for i, r in enumerate((0.33, 0.22, 0.11)):
        rr = int(h * r)
        d.pieslice([wx - rr, y + bh - rr, wx + rr, y + bh + rr], 225, 315, fill=fg if i % 2 == 0 else bar.getpixel((0, 0)))
    return bar

def phone(shot_path, screen_w, dark=False):
    shot = Image.open(shot_path).convert("RGBA")
    sb = status_bar(shot.width, dark)
    screen = Image.new("RGBA", (shot.width, shot.height + sb.height))
    screen.paste(sb, (0, 0)); screen.paste(shot, (0, sb.height))
    sh = int(screen_w * screen.height / screen.width)
    screen = screen.resize((screen_w, sh), Image.LANCZOS)
    bez = int(screen_w * 0.035); rad = int(screen_w * 0.13)
    pw, ph = screen_w + 2 * bez, sh + 2 * bez
    body = Image.new("RGBA", (pw, ph), (0, 0, 0, 0))
    d = ImageDraw.Draw(body)
    d.rounded_rectangle([0, 0, pw - 1, ph - 1], radius=rad + bez, fill=(18, 20, 26, 255))
    d.rounded_rectangle([3 * K, 3 * K, pw - 1 - 3 * K, ph - 1 - 3 * K], radius=rad + bez - 3 * K, outline=(70, 76, 92, 255), width=2 * K)
    m = Image.new("L", screen.size, 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, screen_w - 1, sh - 1], radius=rad, fill=255)
    body.paste(screen, (bez, bez), m)
    # punch-hole camera
    cr = int(screen_w * 0.018); cx = pw // 2; cy = bez + int(screen_w * 0.03)
    d.ellipse([cx - cr, cy - cr, cx + cr, cy + cr], fill=(8, 9, 12, 255))
    return body

def shadow(img, blur, offset, alpha=110):
    a = img.split()[-1].point(lambda v: alpha if v > 0 else 0)
    s = Image.new("RGBA", (img.width + blur * 4, img.height + blur * 4), (0, 0, 0, 0))
    sh = Image.new("RGBA", img.size, (5, 15, 60, 255)); sh.putalpha(a)
    s.paste(sh, (blur * 2, blur * 2 + offset), sh)
    return s.filter(ImageFilter.GaussianBlur(blur)), blur * 2

def headline(canvas, lines, sub, top):
    d = ImageDraw.Draw(canvas)
    f = ImageFont.truetype(FONT_H, 92 * K)
    y = top
    for segs in lines:  # each line: [(text, color), ...]
        widths = [d.textlength(t, font=f) for t, _ in segs]
        x = (W - sum(widths)) / 2
        for (t, c), w in zip(segs, widths):
            d.text((x, y), t, font=f, fill=c); x += w
        y += int(108 * K)
    fs = ImageFont.truetype(FONT_S, 40 * K)
    d.text((W / 2, y + 22 * K), sub, font=fs, fill=(225, 235, 255), anchor="ma")
    return y

def build(out, raw, lines, sub, bg, dark=False, callout=None):
    c1, c2, glow = bg
    canvas = gradient(c1, c2, glow)
    headline(canvas, lines, sub, 120 * K)
    p = phone(f"raw/{raw}", 760 * K, dark)
    s, off = shadow(p, 30 * K, 24 * K)
    px, py = (W - p.width) // 2, 505 * K
    canvas.alpha_composite(s, (px - off, py - off))
    canvas.alpha_composite(p, (px, py))
    if callout:
        box, y = callout
        shot = Image.open(f"raw/{raw}").convert("RGBA").crop(box)
        cw = 940 * K; chh = int(cw * shot.height / shot.width)
        shot = shot.resize((cw, chh), Image.LANCZOS)
        m = Image.new("L", shot.size, 0); ImageDraw.Draw(m).rounded_rectangle([0, 0, cw - 1, chh - 1], radius=44 * K, fill=255)
        card = Image.new("RGBA", shot.size, (0, 0, 0, 0)); card.paste(shot, (0, 0), m)
        ImageDraw.Draw(card).rounded_rectangle([0, 0, cw - 1, chh - 1], radius=44 * K, outline=GREEN + (255,), width=6 * K)
        s2, off2 = shadow(card, 28 * K, 20 * K, 150)
        cx = (W - cw) // 2; cy = y * K
        canvas.alpha_composite(s2, (cx - off2, cy - off2)); canvas.alpha_composite(card, (cx, cy))
    canvas = canvas.convert("RGB").resize((1080, 1920), Image.LANCZOS)
    os.makedirs("final", exist_ok=True)
    canvas.save(f"final/{out}", optimize=True)

BLUE = ((22, 120, 255), (0, 48, 190), (0.85, 0.12, (90, 200, 255), 0.7))
BLUE2 = ((10, 92, 240), (0, 40, 160), (0.15, 0.2, (60, 170, 255), 0.7))
NAVY = ((16, 30, 66), (5, 10, 26), (0.5, 0.15, (40, 90, 200), 0.8))
W_ = (255, 255, 255)

build("01_convert.png", "1_ready.png",
      [[("HEIC ", W_), ("→", YELLOW), (" JPG", GREEN)], [("in seconds", W_)]],
      "iPhone photos that open everywhere", BLUE)
build("02_batch.png", "2_converting.png",
      [[("Batch convert", W_)], [("in ", W_), ("one tap", YELLOW)]],
      "Dozens of photos at once", BLUE2)
build("03_exif.png", "3_done.png",
      [[("Keep date, camera", W_)], [("& ", W_), ("location", GREEN)]],
      "Photo info (EXIF) is preserved", BLUE,
      callout=((40, 205, 1160, 810), 980))
build("04_share.png", "3_done.png",
      [[("Saved & ready", W_)], [("to ", W_), ("share", YELLOW)]],
      "Find them in your gallery", BLUE2)
build("05_dark.png", "4_done_dark.png",
      [[("Looks great", W_)], [("in ", W_), ("dark mode", GREEN)]],
      "Private: photos never leave your phone", NAVY, dark=True)
print("ok")
