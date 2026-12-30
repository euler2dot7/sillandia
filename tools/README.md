# The voice recordings

Every syllable, word and phrase is one file in `app/src/main/assets/audio/<language>`,
in Opus at 32 kbit/s, named after its key: `syl_ba.ogg`, `word_luna.ogg`,
`praise_1.ogg`. Russian keys are written in Latin letters with the table in
`ClipFiles.java` (`ша` → `syl_sha`).

You do not need these scripts to build the app.

## Adding a word

1. Add it to the content table: `ItalianContent.java`, `RussianContent.java` or
   `EnglishContent.java`.
2. Record the word, and each syllable that is new. About half a second for a
   syllable, with no silence at the start. Save it as MP3 in the folder of its
   language, named after its key (`word_luna.mp3`).
3. For new **open Russian syllables** that were recorded as closed ones, run
   `python tools/cut_ru_t.py` (it needs `ffmpeg`). Read alone, "во" or "ко" can be
   taken for a preposition with a weak vowel; recorded as "вот" the vowel is full,
   and this script cuts the final "т". Its list `KEYS` says which files it looks at.
4. `python tools/to_opus.py` turns the new MP3 files into Opus (it needs `ffmpeg` too).
5. `tests/run.sh` checks that nothing is missing. Then listen: no script can judge a
   syllable as well as you.

## The icon and the store graphics

`python tools/make_art.py` draws the launcher icon in every size, the TV banner inside the
app, and the store icon, feature graphic and TV banner of each language. Dino is drawn
there as vector shapes: change him in one place and run the script again. It needs
`rsvg-convert` (librsvg), Pillow and fontTools.

`python tools/play_kit.py --build` then makes the folder to upload to Google Play
(see [docs/RELEASING.md](../docs/RELEASING.md)).
