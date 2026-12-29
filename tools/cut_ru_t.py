#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Cuts the helper /т/ off open Russian syllables recorded as closed ones.

An open syllable such as "во" may have been recorded as "вот", to keep its vowel
full: this script leaves only the "во".

Before a /т/ is heard the mouth is closed for about 120 ms: the cut goes into that
silence, with a short fade. Trim outer silence first (ffmpeg silenceremove).
Clips shorter than half a second are already cut and are left alone, and so are
the finished .ogg files: run this before tools/to_opus.py.
"""
import re
import subprocess
import sys
from pathlib import Path

AUDIO_RU = Path(__file__).resolve().parent.parent / "app" / "src" / "main" / "assets" / "audio" / "ru"

# consonant + vowel, and the other open syllables spoken with a helper "т"
CONS = ["m", "p", "l", "n", "t", "d", "b", "v", "r", "s", "k", "g", "z", "h", "sh"]
VOW = ["a", "o", "u", "y", "i"]
SKIP = {"ky", "gy", "hy", "shy"}
KEYS = [c + v for c in CONS for v in VOW if c + v not in SKIP]
KEYS += ["ca", "gru", "co", "re", "kni", "ke"]

FALLBACK_CUT = 0.14  # seconds, when the silence is not found


def closure_start(f):
    r = subprocess.run(
        ["ffmpeg", "-i", str(f), "-af", "silencedetect=noise=-30dB:d=0.06", "-f", "null", "-"],
        capture_output=True, text=True).stderr
    starts = [float(s) for s in re.findall(r"silence_start: ([\d.]+)", r)]
    for s in starts:
        if s > 0.12:
            return s
    return None


def main():
    for key in KEYS:
        f = AUDIO_RU / f"syl_{key}.mp3"
        if f.with_suffix(".ogg").exists() and not f.exists():
            continue  # finished
        if not f.exists():
            print(f"MISSING {f.name}")
            continue
        dur = float(subprocess.run(
            ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(f)],
            capture_output=True, text=True).stdout)
        if dur < 0.5:  # already cut
            print(f"{f.name}: {dur:.2f}s SKIP (already cut)")
            continue
        cs = closure_start(f)
        end = cs if cs else dur - FALLBACK_CUT
        tmp = f.with_suffix(".cut.mp3")
        # a sudden cut of the vowel would sound like an unfinished /т/
        subprocess.run(
            ["ffmpeg", "-loglevel", "error", "-y", "-i", str(f), "-af",
             f"atrim=0:{end:.3f},afade=t=out:st={end - 0.09:.3f}:d=0.09",
             "-codec:a", "libmp3lame", "-q:a", "4", str(tmp)], check=True)
        tmp.replace(f)
        print(f"{f.name}: {dur:.2f}s -> {end:.2f}s ({'closure' if cs else 'fallback'})")


if __name__ == "__main__":
    main()
