# Third-party material

The [GNU GPL](LICENSE) covers the code, the graphics and the texts of this
project. It does not cover the material below.

## Voice recordings

`app/src/main/assets/audio/it` and `app/src/main/assets/audio/ru`

Synthesized with Microsoft's neural voices `it-IT-ElsaNeural` and
`ru-RU-SvetlanaNeural`, through the unofficial client
[edge-tts](https://github.com/rany2/edge-tts). Any rights Microsoft has in this
audio stay with Microsoft, and its terms apply. The authors of Sillandia know of
no statement by Microsoft that allows redistributing it, and grant no licence
for it.

If you want to redistribute the app and need certainty, replace the recordings
with your own, keeping the file names. `tests/run.sh` tells you if one is
missing. MP3 and Opus (`.ogg`) files both work.

## Baloo 2 typeface

`app/src/main/assets/fonts/Baloo2.ttf`, cut down to the glyphs the app shows.

Copyright 2019 The Baloo 2 Project Authors (https://github.com/EkType/Baloo2),
SIL Open Font License 1.1: see `app/src/main/assets/fonts/OFL.txt`.

## Gradle wrapper

`gradlew` and `gradle/wrapper`, Apache License 2.0. Used only to build.
