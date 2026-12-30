# Contributing

Thank you! You can help without writing code: tell us about a wrong word, a
syllable that sounds bad or something a child did not understand. Open an
[issue](https://github.com/euler2dot7/sillandia/issues).

## Changing the code

1. Fork the repository and make a branch.
2. Make one change at a time.
3. Run the checks:

   ```sh
   tests/run.sh
   ./gradlew lintDebug assembleDebug
   ```

   If you changed a game or a screen, also play it on a device or an emulator
   with `tests/device/drive.py`.
4. Open a pull request that says what changes for the child or the parent.

## Rules of the project

- **For four-year-olds.** Everything is spoken. No timers, no punishments, no
  flashing, nothing to read.
- **Nothing leaves the device.** No permissions, network, ads, analytics or links
  out of the app.
- **No libraries.** Only Java and the Android SDK.
- **Layers.** `domain` and `presentation` never import an Android class;
  `tests/run.sh` compiles them without Android to make sure.
- **All languages.** A new game or rule works in Italian, Russian and English.

## Licence of your contributions

By contributing you agree that your work is published under GPL-3.0-or-later.
Do not add pictures, sounds or fonts unless their licence allows it; list them in
[NOTICE.md](NOTICE.md).
