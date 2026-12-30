#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Draws the app icon, the TV banners and the store graphics, all from the same Dino.

    python tools/make_art.py

It writes:
- the launcher icon: the layers of the adaptive icon (also the one-colour layer for themed
  icons), and the plain icons for Android 7 and older;
- the TV banner inside the app, with the Latin and the Cyrillic name;
- the store icon, feature graphic and TV banner of each language, in fastlane/metadata/android;
- docs/img/icon.png and docs/img/dino.png, used by the web page and by tools/play_kit.py.

Dino is drawn here as vector shapes, with a bigger head than in the game so that his face
can still be read on a small icon. It needs rsvg-convert (librsvg), Pillow and fontTools;
fc-match finds a system font for the Cyrillic name.
"""
import io
import subprocess
from pathlib import Path

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
META = ROOT / "fastlane" / "metadata" / "android"
FONT_FILE = ROOT / "app" / "src" / "main" / "assets" / "fonts" / "Baloo2.ttf"
BOLD = instantiateVariableFont(TTFont(FONT_FILE), {"wght": 800})   # extra bold, as on the tiles of the game

BODY, BODY_DARK, BELLY, PLATE, PLATE_DARK, INK = "#8FCE7B", "#5FA24E", "#D6F5C9", "#F25C78", "#C93A5B", "#4A3B5C"
SKY = [(0, "#A9DAFB"), (0.6, "#DDF1FF"), (1, "#FFF4DC")]
SUN = (75, 33)                                   # on the 108-unit canvas of an adaptive icon
HILLS = [(24, 112, 64, 38, "#A9DB8E"), (90, 116, 66, 38, "#7FC468")]
DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

# ------------------------------------------------------------ vector art ----


def text_path(text, size, cx, cy):
    """The outlines of `text` in the app's typeface, centred on a point, as SVG path data."""
    glyphs, cmap, unit = BOLD.getGlyphSet(), BOLD.getBestCmap(), size / BOLD["head"].unitsPerEm
    names = [cmap[ord(c)] for c in text]
    x, data = cx - sum(glyphs[n].width for n in names) * unit / 2, []
    for name in names:
        pen = SVGPathPen(glyphs)
        glyphs[name].draw(TransformPen(pen, (unit, 0, 0, -unit, x, cy + BOLD["OS/2"].sCapHeight * unit / 2)))
        data.append(pen.getCommands())
        x += glyphs[name].width * unit
    return " ".join(data)


def dino(x, y, scale):
    """Baby Dino, drawn in a 100 x 100 box placed at (x, y)."""
    outline = ('<ellipse cx="59" cy="70" rx="27" ry="19"/>'
               '<path d="M77 79 Q101 79 98 53 Q92 68 74 63 Z"/>'
               '<rect x="45" y="78" width="11" height="18" rx="5"/><rect x="66" y="78" width="11" height="18" rx="5"/>'
               '<path d="M35 76 Q27 58 20 44 L47 30 Q52 54 60 62 Z"/>'
               '<ellipse cx="33" cy="33" rx="20" ry="18.5"/>')
    parts = [f'<g transform="translate({x} {y}) scale({scale})">']
    for cx, cy, r in ((54, 27, 6.2), (65, 42, 6.8), (78, 47, 6.5), (89, 56, 5)):   # the plates: the body covers their base
        parts.append(f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{PLATE}" stroke="{PLATE_DARK}" stroke-width="1.3"/>')
    # One outline round the joined shapes: stroke them all, then fill them all again on top.
    parts.append(f'<g fill="{BODY}" stroke="{BODY_DARK}" stroke-width="4" stroke-linejoin="round">{outline}</g><g fill="{BODY}">{outline}</g>')
    parts.append('<clipPath id="body"><ellipse cx="59" cy="70" rx="27" ry="19"/></clipPath>'
                 f'<ellipse cx="57" cy="80" rx="19" ry="11" fill="{BELLY}" clip-path="url(#body)"/>')
    for cx, cy in ((25.5, 29.5), (40.5, 27.5)):
        parts.append(f'<circle cx="{cx}" cy="{cy}" r="7.2" fill="#fff" stroke="{BODY_DARK}" stroke-width=".9"/>'
                     f'<circle cx="{cx + 1.3}" cy="{cy + 1.1}" r="4.1" fill="{INK}"/><circle cx="{cx - .4}" cy="{cy - .9}" r="1.6" fill="#fff"/>')
    parts.append(f'<path d="M22.5 41 Q31 49.5 41 39.5" fill="none" stroke="{BODY_DARK}" stroke-width="2.2" stroke-linecap="round"/>'
                 f'<circle cx="15.5" cy="34" r="1.2" fill="{BODY_DARK}"/>'
                 '<ellipse cx="46.5" cy="38.5" rx="4" ry="3.2" fill="#F8A5B6" fill-opacity=".85"/></g>')
    return "".join(parts)


def tile(cx, cy, width, height, text, angle):
    """A syllable tile like the ones of the game: honey colour, solid shadow below."""
    r = height * 0.30
    return (f'<g transform="rotate({angle} {cx} {cy})">'
            f'<rect x="{cx - width / 2}" y="{cy - height / 2 + height * .12}" width="{width}" height="{height}" rx="{r}" fill="#E8B95A"/>'
            f'<rect x="{cx - width / 2}" y="{cy - height / 2}" width="{width}" height="{height}" rx="{r}" fill="#FFE8B3" stroke="#E8B95A" stroke-width="{height * .07}"/>'
            f'<path d="{text_path(text, height * .66, cx, cy)}" fill="{INK}"/></g>')


def icon_background():
    stops = "".join(f'<stop offset="{o}" stop-color="{c}"/>' for o, c in SKY)
    hills = "".join(f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{c}"/>' for x, y, rx, ry, c in HILLS)
    return (f'<defs><linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">{stops}</linearGradient></defs><rect width="108" height="108" fill="url(#sky)"/>'
            f'<circle cx="{SUN[0]}" cy="{SUN[1]}" r="11" fill="#FFF3C4" fill-opacity=".7"/><circle cx="{SUN[0]}" cy="{SUN[1]}" r="7" fill="#FFC93C"/>{hills}')


def icon_foreground():
    # "MA" is a syllable in Italian, in Russian (the same letters) and in English.
    return dino(25, 21, 0.60) + tile(41, 71, 21.5, 16.5, "MA", -8)


def render(inner, box, width, height=None):
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{box}">{inner}</svg>'
    png = subprocess.run(["rsvg-convert", "-w", str(width), "-h", str(height or width)], input=svg.encode(), capture_output=True, check=True).stdout
    return Image.open(io.BytesIO(png)).convert("RGBA")


def ellipse_path(cx, cy, rx, ry):
    return f"M{cx - rx},{cy}a{rx},{ry} 0 1,0 {2 * rx},0a{rx},{ry} 0 1,0 {-2 * rx},0z"


def background_vector():
    """The same background as icon_background(), as an Android vector drawable."""
    stops = "\n".join(f'                <item android:offset="{o}" android:color="#FF{c[1:]}" />' for o, c in SKY)
    hills = "\n".join(f'    <path android:fillColor="{c}" android:pathData="{ellipse_path(x, y, rx, ry)}" />' for x, y, rx, ry, c in HILLS)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Made by tools/make_art.py: change it there. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="54" android:startY="0" android:endX="54" android:endY="108">
{stops}
            </gradient>
        </aapt:attr>
    </path>
    <path android:fillColor="#FFF3C4" android:fillAlpha="0.7" android:pathData="{ellipse_path(SUN[0], SUN[1], 11, 11)}" />
    <path android:fillColor="#FFC93C" android:pathData="{ellipse_path(SUN[0], SUN[1], 7, 7)}" />
{hills}
</vector>
'''


def rounded_rect_path(x, y, w, h, r):
    return (f"M{x + r},{y}h{w - 2 * r}a{r},{r} 0 0 1 {r},{r}v{h - 2 * r}a{r},{r} 0 0 1 {-r},{r}h{-(w - 2 * r)}"
            f"a{r},{r} 0 0 1 {-r},{-r}v{-(h - 2 * r)}a{r},{r} 0 0 1 {r},{-r}z")


# Dino's silhouette for the one-colour "themed" icon of Android 13 and newer: the same shapes as in dino().
SILHOUETTE = [ellipse_path(59, 70, 27, 19), "M77,79Q101,79 98,53Q92,68 74,63Z", rounded_rect_path(45, 78, 11, 18, 5),
              rounded_rect_path(66, 78, 11, 18, 5), "M35,76Q27,58 20,44L47,30Q52,54 60,62Z",
              ellipse_path(54, 27, 6.2, 6.2), ellipse_path(65, 42, 6.8, 6.8), ellipse_path(78, 47, 6.5, 6.5), ellipse_path(89, 56, 5, 5)]
# the head, with the two eyes left open
HEAD = ellipse_path(33, 33, 20, 18.5) + ellipse_path(25.5, 29.5, 5.2, 5.2) + ellipse_path(40.5, 27.5, 5.2, 5.2)


def monochrome_vector():
    paths = "\n".join(f'        <path android:fillColor="#000000" android:pathData="{d}" />' for d in SILHOUETTE)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Made by tools/make_art.py: change it there. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <group android:translateX="25" android:translateY="21" android:scaleX="0.6" android:scaleY="0.6">
{paths}
        <path android:fillColor="#000000" android:fillType="evenOdd" android:pathData="{HEAD}" />
    </group>
</vector>
'''


# ----------------------------------------------------------- the banners ----

def system_font():
    for name in ("Noto Sans:style=Black", "sans:bold:lang=ru"):
        try:
            path = subprocess.run(["fc-match", "-f", "%{file}", name], capture_output=True, text=True).stdout.strip()
        except OSError:
            return None
        if path and Path(path).is_file():
            return path
    return None


OTHER_FONT = system_font()
BOLD_FILE = io.BytesIO()
BOLD.save(BOLD_FILE)


def font(text, size):
    if all(ord(c) < 0x250 for c in text) or OTHER_FONT is None:
        BOLD_FILE.seek(0)
        return ImageFont.truetype(io.BytesIO(BOLD_FILE.read()), size)
    return ImageFont.truetype(OTHER_FONT, size)


def small_tile(text, size, fill, edge, tilt):
    k = 3
    w, h = size * k, int(size * k * 0.8)
    image = Image.new("RGBA", (w + 8 * k, w + 8 * k), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rounded_rectangle((2 * k, 2 * k, w, h), radius=w // 5, fill=fill, outline=edge, width=max(3, w // 22))
    s = int(w * 0.42)
    while draw.textlength(text, font=font(text, s)) > w * 0.72:
        s -= 2
    draw.text(((w + 2 * k) / 2, (h + 2 * k) / 2), text, font=font(text, s), fill=INK, anchor="mm")
    image = image.rotate(tilt, expand=True, resample=Image.BICUBIC)
    image = image.resize((image.width // k, image.height // k), Image.LANCZOS)
    return image.crop(image.getbbox())


def banner(width, height, name, tagline, sky, tiles):
    """Dino on the left, the name on the right, and with a tagline also three syllable tiles."""
    k = 2
    w, h = width * k, height * k
    image = Image.new("RGBA", (w, h), sky + (255,))
    draw = ImageDraw.Draw(image)
    draw.ellipse((-w * .2, h * .66, w * .75, h * 1.9), fill=(169, 219, 142, 255))
    draw.ellipse((w * .25, h * .74, w * 1.3, h * 2.1), fill=(127, 196, 104, 255))
    side = int(h * .78)
    image.alpha_composite(render(dino(0, 0, 1), "8 10 94 90", side, round(side * 90 / 94)), (int(w * .03), int(h * .17)))
    left = int(w * .03) + side
    cx, size = (left + w * .97) / 2, int(h * .27)
    while draw.textlength(name, font=font(name, size)) > w * .95 - left:
        size -= 2
    draw.text((cx, h * (.38 if tagline else .45)), name, font=font(name, size), fill=INK, anchor="mm")
    if tagline:
        draw.text((cx, h * .57), tagline, font=font(tagline, int(size * .36)), fill=INK, anchor="mm")
        colours = [((255, 211, 222), (231, 152, 175)), ((255, 232, 179), (232, 192, 110)), ((232, 218, 255), (191, 163, 236))]
        for i, text in enumerate(tiles):
            t = small_tile(text, int(h * .2), *colours[i], tilt=(6, -5, 7)[i])
            image.alpha_composite(t, (int(cx + (i - 1) * h * .27 - t.width / 2), int(h * .70)))
    return image.resize((width, height), Image.LANCZOS).convert("RGB")


LISTINGS = {   # folder: name, tagline, sky, three syllables
    "it-IT": ("Sillandia", "il paese delle sillabe", (255, 240, 214), ["ME", "LA", "LU"]),
    "ru-RU": ("Слогандия", "страна слогов", (201, 233, 255), ["МА", "МА", "ЛУ"]),
    "en-US": ("Sillandia", "the land of syllables", (223, 243, 220), ["CAT", "PEN", "SUN"]),
}


def main():
    full = icon_background() + icon_foreground()
    # the two layers of the adaptive icon (Android 8 and newer)
    for density, k in DENSITIES.items():
        (RES / f"drawable-{density}").mkdir(exist_ok=True)
        render(icon_foreground(), "0 0 108 108", round(108 * k)).save(RES / f"drawable-{density}" / "ic_launcher_foreground.png", optimize=True)
    (RES / "drawable-anydpi-v26").mkdir(exist_ok=True)
    (RES / "drawable-anydpi-v26" / "ic_launcher_background.xml").write_text(background_vector(), encoding="utf-8")
    (RES / "drawable-anydpi-v26" / "ic_launcher_monochrome.xml").write_text(monochrome_vector(), encoding="utf-8")
    # the plain icon of older Android: what the launcher shows of the adaptive icon, with rounded corners
    for density, k in DENSITIES.items():
        n = round(48 * k)
        big = render(full, "18 18 72 72", n * 4)
        mask = Image.new("L", big.size, 0)
        ImageDraw.Draw(mask).rounded_rectangle((0, 0, big.width - 1, big.height - 1), radius=big.width * 0.22, fill=255)
        big.putalpha(mask)
        big.resize((n, n), Image.LANCZOS).save(RES / f"mipmap-{density}" / "ic_launcher.png", optimize=True)
    # the store icon: Google Play rounds the corners itself
    store = render(full, "18 18 72 72", 512)
    for locale in LISTINGS:
        store.save(META / locale / "images" / "icon.png", optimize=True)
    store.save(ROOT / "docs" / "img" / "icon.png", optimize=True)
    render(dino(0, 0, 1), "8 10 94 90", 940, 900).save(ROOT / "docs" / "img" / "dino.png", optimize=True)
    # banners
    for folder, name in (("", "Sillandia"), ("-ru", "Слогандия")):
        for density, width in (("xhdpi", 320), ("xxxhdpi", 640)):
            (RES / f"drawable{folder}-{density}").mkdir(exist_ok=True)
            banner(width, width * 9 // 16, name, "", LISTINGS["ru-RU" if folder else "it-IT"][2], []).save(
                RES / f"drawable{folder}-{density}" / "tv_banner.png", optimize=True)
    for locale, (name, tagline, sky, tiles) in LISTINGS.items():
        banner(1024, 500, name, tagline, sky, tiles).save(META / locale / "images" / "featureGraphic.png", optimize=True)
        banner(1280, 720, name, tagline, sky, tiles).save(META / locale / "images" / "tvBanner.png", optimize=True)
    print("icon, banners and store graphics drawn")
    if OTHER_FONT is None:
        print("make_art: WARNING: no system font with Cyrillic letters found; the Russian name may show empty boxes")


if __name__ == "__main__":
    main()
