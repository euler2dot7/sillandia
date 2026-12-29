# The voice recordings

Every syllable, word and phrase is one file in `app/src/main/assets/audio/<language>`,
named after its key: `syl_ba.mp3`, `word_luna.mp3`, `praise_1.mp3`. Russian keys are
written in Latin letters with the table in `ClipFiles.java` (`ша` → `syl_sha`).

You do not need these scripts to build the app. Read [NOTICE.md](../NOTICE.md)
before you use them: they call Microsoft's voices through an unofficial client.

## Adding a word

1. Add it to the content table, and to the lists in `gen_audio.py`.
2. `pip install edge-tts`, then `python tools/gen_audio.py`. Existing files are kept, so
   only the new ones are made.
3. For new **open Russian syllables** run `python tools/cut_ru_t.py` as well (it needs
   `ffmpeg`). Read alone, "во" or "ко" is taken for a preposition with a weak vowel, so
   the voice says "вот" and this script cuts the final "т".
4. `tests/run.sh` checks that nothing is missing. Then listen: no script can judge a
   syllable as well as you.

A recording of a real person works just as well: MP3 or Opus (`.ogg`), about half a
second for a syllable, no silence at the start.
