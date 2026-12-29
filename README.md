<div align="center">

<img src="docs/img/icon.png" width="120" alt="Dino, the baby dinosaur">

# Sillandia · Слогандия

**Five spoken syllable games for small children, in Italian and Russian.**

[![CI](https://github.com/euler2dot7/sillandia/actions/workflows/ci.yml/badge.svg)](https://github.com/euler2dot7/sillandia/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/euler2dot7/sillandia)](https://github.com/euler2dot7/sillandia/releases/latest)
[![License: GPL v3+](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)
![Android 6.0+](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)
![Java 17](https://img.shields.io/badge/Java-17-orange)
![Dependencies: none](https://img.shields.io/badge/dependencies-none-brightgreen)
![Permissions: none](https://img.shields.io/badge/permissions-none-brightgreen)

<img src="docs/img/home-tablet-it.png" width="410" alt="Main screen in Italian"> <img src="docs/img/home-tablet-ru.png" width="410" alt="Main screen in Russian">

</div>

Dino, a baby dinosaur, helps children of about four take their first steps
towards reading. Every task is spoken, so nothing has to be read. It is an app
for Android phones, tablets and TV, with no ads, no tracking, no network access
and no permissions.

*🇮🇹 Cinque giochi con Dino per scoprire le sillabe, in italiano e in russo.*
*🇷🇺 Пять игр с Дино для первых шагов к чтению, на русском и итальянском.*

## The games

| Listen | Build | Guess | Find | River |
|:---:|:---:|:---:|:---:|:---:|
| <img src="docs/img/phone-2-game1.png" width="150" alt="Listen"> | <img src="docs/img/phone-3-game2.png" width="150" alt="Build"> | <img src="docs/img/phone-4-game3.png" width="150" alt="Guess"> | <img src="docs/img/phone-5-game4.png" width="150" alt="Find"> | <img src="docs/img/phone-6-game5.png" width="150" alt="River"> |
| Ascolta · Слушай | Costruisci · Собери | Indovina · Угадай | Trova · Найди | Fiume · Река |
| Touch the syllable you hear | Put the syllables of a word in order | Which syllable does it begin with? | Touch the picture of the word | Catch the syllable drifting on the water |

Tapping at random does not pay, but nothing is ever punished:

- tiles stay off until the task has been spoken;
- a mistake freezes the board for a moment;
- a star comes only for an answer right at the first try, praise always;
- after two mistakes the right tile pulses as a hint;
- what was hard comes back a few rounds later, also in later sessions.

## Install

Download the APK from the [latest release](https://github.com/euler2dot7/sillandia/releases/latest)
and open it on the device.

The game starts in Russian on a Russian device and in Italian on any other. To
change it, touch **i** in the corner of the main screen and choose the language.
The choice is remembered.

## Build

You need JDK 17 or newer and the Android SDK (platform 36).

```sh
git clone https://github.com/euler2dot7/sillandia.git
cd sillandia
./gradlew assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
```

`assembleRelease` makes the small APK (about 2 MB) and `bundleRelease` the `.aab`
for Google Play. They are signed when `RELEASE_STORE_FILE`,
`RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` are in
`~/.gradle/gradle.properties`, and unsigned otherwise.

## Test

```sh
tests/run.sh                                   # the rules; needs only a JDK
tests/device/drive.py <adb-serial> [it|ru]     # plays every game by touch
tests/device/drive_tv.py <adb-serial> [it|ru]  # plays with the TV remote's keys only
```

`tests/run.sh` runs 30 tests on the rules, with fakes for the voice, the clock
and the storage. It also checks that every recording the games can ask for exists.

The device scripts need Python 3 and a debug build, which writes each round and
its right answer to the log. Start an emulator with `-gpu host`: with the
software renderer the Android 14 phone image often crashed part-way.

## Architecture

Plain Java and the Android SDK, no libraries. Dependencies point inwards only:
the rules of the games know nothing about Android, so they are tested without it.

```mermaid
flowchart TD
    app["<b>app</b><br>App: builds and connects everything"]
    ui["<b>ui</b><br>MainActivity, screens, widgets, theme"]
    data["<b>data</b><br>voice, sounds, storage, word tables"]
    presentation["<b>presentation</b><br>one controller per game, languages"]
    domain["<b>domain</b><br>rounds, review queue, progress, ports"]

    ui -- "gets its services from" --> app
    app -- "builds" --> data
    ui --> presentation
    ui --> domain
    data --> presentation
    data -- "implements the ports" --> domain
    presentation --> domain

    classDef pure fill:#D6F5C9,stroke:#4CAF66,color:#222
    classDef android fill:#C9E9FF,stroke:#8FC4E8,color:#222
    class domain,presentation pure
    class app,ui,data android
```

Green layers are pure Java; blue ones use Android.

| Package | What is inside |
|---|---|
| `domain` | `RoundFactory` makes the rounds, `ReviewQueue` brings mistakes back, `ProgressTracker` keeps stars and mistakes |
| `domain.port` | What the rules need from outside: `ContentRepository`, `SpeechService`, `SoundEffects`, `ProgressStore`, `Scheduler` |
| `presentation` | `GameController` holds the flow shared by all games (listen first, freeze, hint, star, party), with one subclass per game; `AppLang` and `UiStrings` hold the languages |
| `data` | `AssetSpeechService` plays the recordings, `ChimeSoundEffects` synthesizes the chimes, `ItalianContent` and `RussianContent` are the word tables, `Prefs…Store` save on the device |
| `ui` | `MainActivity` decides what is on screen; each screen observes a controller and redraws |
| `app` | `App`, the only place that picks a concrete class for each port |

Scenery, Dino, tiles and confetti are drawn in code. The pictures of the words
are the system's emoji; a word whose emoji the device cannot draw is left out.

### Where to change things

- **Words and syllables:** `ItalianContent.java` and `RussianContent.java`. Every
  new one needs a recording in `app/src/main/assets/audio/<language>`
  ([`tools/README.md`](tools/README.md)); `tests/run.sh` fails if one is missing.
- **A new language:** a value in `AppLang`, its words in `UiStrings`, a content
  table, one line in `App` and a folder of recordings.
- **Timing of the rules:** constants at the top of `GameController.java`.
- **A new game:** a round in `Rounds`, a method in `RoundFactory`, a controller, a
  body in `ui/screen`, and a line each in `GameScreen.bodyFor` and `MainActivity.newGame`.

## Repository layout

| Folder | What |
|---|---|
| [`app/`](app/) | The Android app |
| [`tests/`](tests/) | Tests of the rules, and scripts that play the games on a device |
| [`tools/`](tools/) | How the voice recordings were made |
| [`fastlane/`](fastlane/metadata/android/) | Texts, graphics and screenshots for the app stores |
| [`docs/`](docs/) | Web page, [privacy policy](docs/privacy.html), [how to release](docs/RELEASING.md) |

## Contributing

Corrections to the Italian and Russian words are as welcome as code: see
[CONTRIBUTING.md](CONTRIBUTING.md). Changes are listed in [CHANGELOG.md](CHANGELOG.md).

## Licence

Copyright © 2026 euler2dot7. The code and the graphics are free software under the
[GNU General Public License](LICENSE), version 3 or (at your option) any later version.

**Two things are not under the GPL** (details in [NOTICE.md](NOTICE.md)):

- the **voice recordings**, made with Microsoft's synthetic voices, whose terms apply;
- the **Baloo 2** typeface, under the SIL Open Font License 1.1.
