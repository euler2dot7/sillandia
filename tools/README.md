# The voice recordings

Every syllable, word and phrase is one file in `app/src/main/assets/audio/<language>`,
named after its key: `syl_ba.mp3`, `word_luna.mp3`,
`praise_1.mp3`. Russian keys are written in Latin letters with the table in
`ClipFiles.java` (`ша` → `syl_sha`).

You do not need these scripts to build the app.

## Adding a word

1. Add it to the content table: `ItalianContent.java` or `RussianContent.java`.
2. Record the word, and each syllable that is new. About half a second for a
   syllable, with no silence at the start. Save it as MP3 in the folder of its
   language, named after its key (`word_luna.mp3`).
3. For new **open Russian syllables** that were recorded as closed ones, run
   `python tools/cut_ru_t.py` (it needs `ffmpeg`). Read alone, "во" or "ко" can be
   taken for a preposition with a weak vowel; recorded as "вот" the vowel is full,
   and this script cuts the final "т". Its list `KEYS` says which files it looks at.
4. `tests/run.sh` checks that nothing is missing. Then listen: no script can judge a
   syllable as well as you.
