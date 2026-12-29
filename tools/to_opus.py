#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Turns the MP3 recordings into Opus, 32 kbit/s (see README.md). Needs ffmpeg.

Every app/src/main/assets/audio/<language>/*.mp3 becomes an .ogg file next to it,
and the MP3 is removed once the new file is known to be good.
"""
import subprocess
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

AUDIO = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "audio"


def seconds(path):
    """Length of the sound, decoding all of it."""
    pcm = subprocess.run(
        ["ffmpeg", "-v", "error", "-xerror", "-i", str(path), "-f", "s16le", "-ar", "48000", "-ac", "1", "-"],
        check=True, stdout=subprocess.PIPE).stdout
    return len(pcm) / 2 / 48000


def convert(mp3):
    ogg = mp3.with_suffix(".ogg")
    subprocess.run(
        ["ffmpeg", "-y", "-v", "error", "-i", str(mp3), "-map_metadata", "-1", "-ac", "1",
         "-c:a", "libopus", "-b:a", "32k", str(ogg)], check=True)
    if abs(seconds(ogg) - seconds(mp3)) > 0.05:
        ogg.unlink()
        raise SystemExit(f"{mp3.name}: the Opus file has a different length, MP3 kept")
    before, after = mp3.stat().st_size, ogg.stat().st_size
    mp3.unlink()
    return before, after


def main():
    clips = sorted(AUDIO.glob("*/*.mp3"))
    with ThreadPoolExecutor(4) as pool:
        sizes = list(pool.map(convert, clips))
    print(f"{len(sizes)} recordings: {sum(b for b, _ in sizes) // 1000} KB -> {sum(a for _, a in sizes) // 1000} KB")


if __name__ == "__main__":
    main()
