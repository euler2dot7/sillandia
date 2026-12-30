#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Makes the Google Play kit: one folder, and one archive of it, with everything to upload.

    python tools/play_kit.py --build                 # builds the bundle first, then makes dist/sillandia-play-store
    python tools/play_kit.py --out ~/play --replace  # another place; --replace allows writing over a folder

What goes in, for Italian, Russian and English:
- the signed app bundle (.aab), the same file for phones, tablets and Android TV;
- title, short and full description, checked against Google's length limits;
- icon, feature graphic, TV banner;
- phone screenshots with a caption on a coloured background, tablet and TV screenshots as they are;
- a square picture and a short text for social networks;
- the "what's new" text, a copy of the privacy page and a guide to Play Console (README.txt).

Texts and pictures come from fastlane/metadata/android: change them there and run this again.
It needs Pillow (pip install pillow); keytool, from the JDK, is used to show who signed the bundle.
"""
import argparse
import re
import shutil
import subprocess
import sys
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
META = ROOT / "fastlane" / "metadata" / "android"
BUNDLE = ROOT / "app" / "build" / "outputs" / "bundle" / "release" / "app-release.aab"
MARKER = ".made-by-play-kit"
PRIVACY_URL = "https://euler2dot7.github.io/sillandia/privacy.html"

LANGUAGES = [("italian", "it-IT"), ("russian", "ru-RU"), ("english", "en-US")]   # the first is the default listing
GAMES = ["1-home", "2-listen", "3-build", "4-guess", "5-find", "6-river"]      # file names: 1-home, 2-game1 ... 6-game5

INK = (74, 59, 92)
# one background per screenshot, in the colours of the game cards
BACKGROUNDS = [(255, 240, 214), (255, 211, 222), (214, 245, 201), (232, 218, 255), (201, 233, 255), (255, 232, 179)]
CAPTIONS = {
    "italian": ["Con Dino nel paese delle sillabe", "Ascolta e tocca la sillaba giusta", "Costruisci le parole, pezzo per pezzo",
                "Con quale sillaba comincia?", "Ascolta la parola, trova il disegno", "Acchiappa le sillabe nel fiume"],
    "russian": ["С Дино в стране слогов", "Слушай и находи нужный слог", "Собирай слова по слогам",
                "С какого слога начинается?", "Послушай слово — найди картинку", "Лови слоги в реке"],
    "english": ["With Dino in the land of syllables", "Listen and touch the right syllable", "Build words piece by piece",
                "Which syllable does it start with?", "Hear the word, find the picture", "Catch syllables on the river"],
}
SOCIAL = {
    "italian": ("Sillandia", "il paese delle sillabe", ["ME", "LA", "LU"], "Per Android: telefono, tablet e TV",
                """🦕 È arrivata Sillandia, il paese delle sillabe!

Cinque giochi tranquilli per i più piccoli: Dino dice una sillaba o una parola e il bambino la trova, la costruisce, la acchiappa nel fiume. Tutto a voce: non serve saper leggere.

✅ Niente pubblicità, niente acquisti, nessun dato raccolto
✅ Funziona senza Internet, su telefono, tablet e Android TV
✅ In italiano, russo e inglese
✅ Software libero

Gratis su Google Play 👉 {link}

#sillabe #imparareleggere #scuoladellinfanzia #bambini #giochieducativi #prelettura #genitori #maestre"""),
    "russian": ("Слогандия", "страна слогов", ["МА", "МА", "ЛУ"], "Для Android: телефон, планшет и ТВ",
                """🦕 Встречайте Слогандию — страну слогов!

Пять спокойных игр для малышей: Дино называет слог или слово, а ребёнок находит его, собирает по слогам, ловит в реке. Все задания звучат вслух: уметь читать не нужно.

✅ Без рекламы, покупок и сбора данных
✅ Работает без Интернета: телефон, планшет и Android TV
✅ Русский, итальянский и английский
✅ Свободная программа

Бесплатно в Google Play 👉 {link}

#слоги #читаемпослогам #учимсячитать #дошкольники #развивающиеигры #обучениечтению #родителям #билингвы"""),
    "english": ("Sillandia", "the land of syllables", ["CAT", "PEN", "SUN"], "For Android phones, tablets and TV",
                """🦕 Meet Sillandia, the land of syllables!

Five calm games for small children: Dino says a syllable or a word, and your child finds it, builds it, catches it on the river. Everything is spoken, so no reading is needed.

✅ No ads, no purchases, no data collected
✅ Works offline on phones, tablets and Android TV
✅ English, Italian and Russian
✅ Free software

Free on Google Play 👉 {link}

#syllables #learntoread #preschool #phonics #kidsapps #earlyliteracy #parenting #bilingualkids"""),
}

# ---------------------------------------------------------------- drawing ----

LATIN_FONT = ROOT / "app" / "src" / "main" / "assets" / "fonts" / "Baloo2.ttf"


def other_font():
    """A bold system font for the letters the app's own typeface lacks (Cyrillic)."""
    for name in ("Noto Sans:style=Black", "sans:bold:lang=ru"):
        try:
            path = subprocess.run(["fc-match", "-f", "%{file}", name], capture_output=True, text=True).stdout.strip()
        except OSError:
            return None
        if path and Path(path).is_file():
            return path
    return None


OTHER_FONT = other_font()


def font(text, size):
    latin = all(ord(c) < 0x250 or c in "…—–’‘“”" for c in text)
    if latin or OTHER_FONT is None:
        f = ImageFont.truetype(str(LATIN_FONT), size)
        try:
            f.set_variation_by_axes([800])   # extra bold, as on the tiles of the game
        except (OSError, AttributeError):
            pass
        return f
    return ImageFont.truetype(OTHER_FONT, size)


def wrap(draw, text, size, width, max_lines=2):
    """The text on at most max_lines lines, at the largest size up to `size` that fits `width`."""
    while True:
        f = font(text, size)
        lines, line = [], ""
        for word in text.split():
            trial = (line + " " + word).strip()
            if draw.textlength(trial, font=f) <= width or not line:
                line = trial
            else:
                lines.append(line)
                line = word
        lines.append(line)
        if (len(lines) <= max_lines and all(draw.textlength(l, font=f) <= width for l in lines)) or size <= 24:
            return lines, f, size
        size -= 2


def rounded(image, radius):
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, image.width - 1, image.height - 1), radius=radius, fill=255)
    out = image.convert("RGBA")
    out.putalpha(mask)
    return out


def phone_promo(shot, caption, background):
    """A 1080x1920 picture: the caption above, the real screenshot below, on the game's colour."""
    w, h = 1080, 1920
    canvas = Image.new("RGBA", (w, h), background + (255,))
    draw = ImageDraw.Draw(canvas)
    lines, f, size = wrap(draw, caption, 78, w - 120)
    step = int(size * 1.12)
    top = 150 - step * (len(lines) - 1) // 2
    for i, line in enumerate(lines):
        draw.text((w / 2, top + i * step), line, font=f, fill=INK, anchor="mm")
    width = 880
    screen = rounded(shot.convert("RGB").resize((width, round(shot.height * width / shot.width)), Image.LANCZOS), 46)
    x, y = (w - width) // 2, 300
    shadow = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + 16, x + width, y + screen.height + 16), radius=46, fill=(74, 59, 92, 90))
    canvas.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(18)))
    frame = Image.new("RGBA", (width + 16, screen.height + 16), (0, 0, 0, 0))
    ImageDraw.Draw(frame).rounded_rectangle((0, 0, frame.width - 1, frame.height - 1), radius=54, fill=(255, 255, 255, 255))
    canvas.alpha_composite(frame, (x - 8, y - 8))
    canvas.alpha_composite(screen, (x, y))
    return canvas.convert("RGB")


def tile(text, size, fill, edge, tilt):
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


def social_square(name, tagline, tiles, footer):
    """A 1080x1080 picture for social networks, drawn like the feature graphic."""
    n = 1080
    image = Image.new("RGBA", (n, n), (223, 243, 220, 255))
    draw = ImageDraw.Draw(image)
    draw.ellipse((-n * 0.35, n * 0.62, n * 0.85, n * 1.7), fill=(169, 219, 142, 255))
    draw.ellipse((n * 0.2, n * 0.72, n * 1.45, n * 1.9), fill=(127, 196, 104, 255))
    size = 190
    while draw.textlength(name, font=font(name, size)) > n * 0.86:
        size -= 4
    draw.text((n / 2, 170), name, font=font(name, size), fill=INK, anchor="mm")
    draw.text((n / 2, 170 + size * 0.74), tagline, font=font(tagline, int(size * 0.34)), fill=INK, anchor="mm")
    icon = Image.open(ROOT / "app" / "src" / "main" / "res" / "drawable-xxxhdpi" / "ic_launcher_foreground.png").convert("RGBA")
    dino = icon.crop(icon.getbbox())
    dino = dino.resize((round(dino.width * 460 / dino.height), 460), Image.LANCZOS)
    image.alpha_composite(dino, (40, 470))
    colours = [((255, 211, 222), (231, 152, 175)), ((255, 232, 179), (232, 192, 110)), ((232, 218, 255), (191, 163, 236))]
    for i, text in enumerate(tiles):
        t = tile(text, 150, *colours[i], tilt=(6, -5, 7)[i])
        image.alpha_composite(t, (650 + i * 150 - t.width // 2, 520 + (30, 0, 40)[i]))
    lines, footer_font, _ = wrap(draw, footer, 46, n - 120, 1)
    draw.text((n / 2, n - 70), lines[0], font=footer_font, fill=(255, 255, 255), anchor="mm")
    return image.convert("RGB")


# ------------------------------------------------------------------ files ----

def fail(message):
    sys.exit("play_kit: " + message)


def gradle_value(name):
    text = (ROOT / "app" / "build.gradle").read_text(encoding="utf-8")
    found = re.search(name + r"\s+'?([^'\s]+)'?", text)
    if not found:
        fail(f"{name} not found in app/build.gradle")
    return found.group(1)


def read_text(locale, name, limit):
    path = META / locale / (name + ".txt")
    if not path.is_file():
        fail(f"missing {path.relative_to(ROOT)}")
    text = path.read_text(encoding="utf-8").strip()
    if len(text) > limit:
        fail(f"{path.relative_to(ROOT)} has {len(text)} characters, Google allows {limit}")
    return text


def picture(path, size):
    """The picture as RGB without transparency, after checking its size."""
    if not path.is_file():
        fail(f"missing {path.relative_to(ROOT)}")
    image = Image.open(path)
    if image.size != size:
        fail(f"{path.relative_to(ROOT)} is {image.size[0]}x{image.size[1]}, expected {size[0]}x{size[1]}")
    return image.convert("RGB")


def signer(bundle):
    try:
        out = subprocess.run(["keytool", "-printcert", "-jarfile", str(bundle)], capture_output=True, text=True).stdout
    except OSError:
        return None
    found = re.search(r"SHA256:\s*([0-9A-F:]+)", out)
    return found.group(1) if found else None


def main():
    parser = argparse.ArgumentParser(description="Makes the folder and the archive to upload to Google Play.")
    parser.add_argument("--build", action="store_true", help="run ./gradlew bundleRelease first")
    parser.add_argument("--bundle", type=Path, default=BUNDLE, help="the .aab to use (default: the one Gradle builds)")
    parser.add_argument("--out", type=Path, default=ROOT / "dist" / "sillandia-play-store", help="the folder to make")
    parser.add_argument("--replace", action="store_true", help="write over a folder this script did not make")
    args = parser.parse_args()

    version, code, app_id = gradle_value("versionName"), gradle_value("versionCode"), gradle_value("applicationId")
    if args.build:
        subprocess.run([str(ROOT / "gradlew"), "bundleRelease"], cwd=ROOT, check=True)
    if not args.bundle.is_file():
        fail(f"no bundle at {args.bundle}: run with --build")
    fingerprint = signer(args.bundle)
    if fingerprint is None:
        print("play_kit: WARNING: the bundle is not signed (or keytool is missing); Google Play refuses unsigned bundles")

    out = args.out.expanduser().resolve()
    if out.exists():
        if not out.is_dir():
            fail(f"{out} is not a folder")
        if any(out.iterdir()) and not (out / MARKER).exists() and not args.replace:
            fail(f"{out} exists and was not made by this script: use --replace to write over it")
        shutil.rmtree(out)
    out.mkdir(parents=True)
    (out / MARKER).write_text("made by tools/play_kit.py; the folder is replaced at every run\n", encoding="utf-8")

    shutil.copy(args.bundle, out / f"app-sillandia-{version}.aab")
    picture(META / LANGUAGES[0][1] / "images" / "icon.png", (512, 512))
    shutil.copy(META / LANGUAGES[0][1] / "images" / "icon.png", out / "icon-512x512.png")   # the icon keeps its transparency
    shutil.copy(ROOT / "docs" / "privacy.html", out / "privacy-policy-copy.html")

    notes = []
    for name, locale in LANGUAGES:
        images = META / locale / "images"
        for text, limit in (("title", 30), ("short_description", 80), ("full_description", 4000)):
            (out / f"{name}-text-{text.replace('_', '-')}.txt").write_text(read_text(locale, text, limit) + "\n", encoding="utf-8")
        notes.append(f"<{locale}>\n{read_text(locale, 'changelogs/' + code, 500)}\n</{locale}>")
        picture(images / "featureGraphic.png", (1024, 500)).save(out / f"{name}-feature-graphic-1024x500.png", optimize=True)
        picture(images / "tvBanner.png", (1280, 720)).save(out / f"{name}-tv-banner-1280x720.png", optimize=True)
        for i, game in enumerate(GAMES):
            source = "1-home" if i == 0 else f"{i + 1}-game{i}"
            shot = picture(images / "phoneScreenshots" / f"{source}.png", (1080, 1920))
            phone_promo(shot, CAPTIONS[name][i], BACKGROUNDS[i]).save(out / f"{name}-screenshot-phone-{game}.png", optimize=True)
            picture(images / "tenInchScreenshots" / f"{source}.png", (2560, 1440)).save(out / f"{name}-screenshot-tablet-{game}.png", optimize=True)
            picture(images / "tvScreenshots" / f"{source}.png", (1920, 1080)).save(out / f"{name}-screenshot-tv-{game}.png", optimize=True)
        title, tagline, tiles, footer, post = SOCIAL[name]
        social_square(title, tagline, tiles, footer).save(out / f"{name}-social-picture-1080x1080.png", optimize=True)
        (out / f"{name}-social-post.txt").write_text(post.format(link=f"https://play.google.com/store/apps/details?id={app_id}") + "\n", encoding="utf-8")
    (out / "release-notes-all-languages.txt").write_text("\n".join(notes) + "\n", encoding="utf-8")
    (out / "README.txt").write_text(guide(version, code, app_id, fingerprint), encoding="utf-8")

    files = sorted(p.name for p in out.iterdir() if p.name != MARKER)
    archive = out.with_name(out.name + ".zip")
    with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED) as z:
        for name in files:
            z.write(out / name, out.name + "/" + name)
    print(f"{out}: {len(files)} files, version {version} ({code}), id {app_id}")
    print(f"{archive}: {Path(archive).stat().st_size // 1000} KB")
    if OTHER_FONT is None:
        print("play_kit: WARNING: no system font with Cyrillic letters found; the Russian captions may show empty boxes")


def guide(version, code, app_id, fingerprint):
    first = LANGUAGES[0][0]
    return f"""Sillandia / Слогандия - Google Play kit
=======================================
App id: {app_id}     Version: {version} (version code {code})
One app for phones, tablets and Android TV, in Italian, Russian and English.
The app id can never change after the first upload.

Made by tools/play_kit.py: change texts and pictures in fastlane/metadata/android and run it again.

BEFORE YOU PUBLISH
  * RIGHTS. Google Play asks you to have the rights to everything in the app.
  * PRIVACY PAGE. Paste this address in Play Console (open it once to see that it works):
        {PRIVACY_URL}
  * TRY IT. Upload to Internal testing first and play on your own phone.

WHAT IS IN THIS FOLDER (sorted by name; <language> is italian, russian or english)
  {('app-sillandia-' + version + '.aab').ljust(38)} The app, the same file for phones, tablets and TV.
                                         Signed by: {fingerprint or 'NOT SIGNED'}
  icon-512x512.png                       App icon, the same for every language.
  release-notes-all-languages.txt        "What's new", ready to paste into the release.
  privacy-policy-copy.html               Only a copy: Play Console wants the address above.
  <language>-text-title.txt              App name (max 30 characters).
  <language>-text-short-description.txt  Max 80 characters.
  <language>-text-full-description.txt   Max 4000 characters.
  <language>-feature-graphic-1024x500.png
  <language>-screenshot-phone-*.png      6 pictures, 1080x1920, each with a caption.
  <language>-screenshot-tablet-*.png     6 pictures, 2560x1440, for both 7-inch and 10-inch.
  <language>-screenshot-tv-*.png         6 pictures, 1920x1080, for Android TV.
  <language>-tv-banner-1280x720.png      Banner for Android TV (mandatory there).
  <language>-social-picture-1080x1080.png and <language>-social-post.txt
                                         For social networks, NOT for Play Console.

STEPS IN PLAY CONSOLE (play.google.com/console; the names of the menus may change a little)
  1. Create app
       App name: the text of {first}-text-title.txt     Default language: Italian (it-IT)
       Type: Game     Price: Free (a free app can never become a paid one)
  2. Main store listing
       Paste the three {first}-text-* files, then upload icon-512x512.png, the {first} feature
       graphic and the {first}-screenshot-phone-* and {first}-screenshot-tablet-* pictures.
       Upload the pictures one group at a time: every kind has its own box.
       Manage translations > add Russian (ru-RU) and English (en-US), and do the same with the
       russian-* and english-* files. Every language has its own pictures.
  3. Store settings
       Category: Games > Educational. Tags: choose the ones about education and language.
       Contact e-mail: required and shown PUBLICLY, so choose one you are happy to publish.
  4. App content
       Privacy policy            the address above
       Ads                       No
       App access                All functionality is available without special access
       Content rating            Category "Game"; "No" to every question
       Target audience           ONLY "Ages 5 and under" (the Families policy then applies)
       Data safety               No data collected, no data shared
       Advertising ID            No
       Government, financial, health, news app     No
  5. Release
       Test and release > Testing > Internal testing > Create new release.
       Accept Play App Signing, upload app-sillandia-{version}.aab, paste
       release-notes-all-languages.txt, start the release, and install it from the test link.
       If yours is a personal account created after 13 November 2023, you then need a Closed test
       with at least 12 testers for 14 days in a row before you can ask for Production.
       Production: choose the countries, then send it for review.
  6. Android TV
       The same bundle works on TV: there is no separate file to upload.
       a. Main store listing > Android TV: upload <language>-tv-banner-1280x720.png and the six
          <language>-screenshot-tv-* pictures, for each language.
       b. Advanced settings > Form factors > Add form factor > Android TV, and accept the terms.
       c. Send the changes for review. TV gets an extra review of its own, so it can be approved
          later than phones and tablets.

HOW TO HELP PEOPLE FIND IT
  The listing
  * The first screenshots, the icon and the short description decide most installs: keep the
    captioned phone screenshots in the order given (home first), in all three languages.
  * The words people search for are already in the titles and descriptions (syllables, reading,
    preschool; sillabe, bambini; слоги, читаем по слогам). Do not add lists of keywords: Google
    lowers or rejects listings that do.
  * Never write "best", "#1", "free" or prices in the title, the icon or the developer name:
    Google's rules forbid it.
  * Publish in every country you can: three languages reach Italian, Russian and English speakers
    everywhere, and bilingual families are the natural public of this app.
  After the release
  * Post the <language>-social-picture and <language>-social-post in parents' and teachers'
    groups, on your own profiles and where bilingual families meet. The link in the posts works
    only once the app is public.
  * Ask the families who try it for an honest review on Google Play. Never pay for reviews or
    offer anything in exchange: Google removes them and can remove the app.
  * Answer every review in Play Console, also the critical ones, and fix what they report.
  * Add the Google Play link to the project's GitHub page and web page.
  * Update the app now and then, also with small improvements: recently updated apps with good
    ratings and few uninstalls are shown more.
  * Look at Statistics and Store performance in Play Console after a few weeks: the countries and
    search words that bring visitors show where to put more effort.

GOOD TO KNOW
  * The copy on Google Play and the APK on GitHub have different signatures: neither can update
    the other without uninstalling it first.
  * For every new version raise versionCode and versionName in app/build.gradle, add
    fastlane/metadata/android/<language>/changelogs/<versionCode>.txt, then run
        python tools/play_kit.py --build
  * Back up the signing key and its password.
"""


if __name__ == "__main__":
    main()
