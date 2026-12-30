# How to release

## On GitHub

1. In `app/build.gradle` raise `versionCode` by one and set `versionName`.
2. Describe the changes in `CHANGELOG.md` and in
   `fastlane/metadata/android/*/changelogs/<versionCode>.txt`.
3. Commit, then push a tag with the same version:

   ```sh
   git tag v1.1
   git push origin v1.1
   ```

The *Release* workflow tests the app, builds and signs the APK, and publishes it
with its SHA-256 checksum. It needs these repository secrets
(*Settings → Secrets and variables → Actions*):

| Secret | What |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | the key file: `base64 -w0 release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | its password, also used for the key |
| `ANDROID_KEY_ALIAS` | the name of the key in the file |

Never commit the key. If you lose it, installed copies cannot be updated.

## The web page

*Settings → Pages → Deploy from a branch → `main`, folder `/docs`.* The privacy policy
is then at `https://euler2dot7.github.io/sillandia/privacy.html`, the address Google
Play asks for.

## On Google Play

The whole kit is made by one command (it needs Python with Pillow):

```sh
python tools/play_kit.py --build
```

It builds the signed bundle and writes `dist/sillandia-play-store/`, and a `.zip` of it,
with the bundle, the texts, the graphics and the screenshots for the three languages,
captioned phone screenshots, pictures and posts for social networks, and a `README.txt`
that goes through Play Console step by step.

To build only the bundle, run `./gradlew bundleRelease` and upload
`app/build/outputs/bundle/release/app-release.aab`. The application id,
`it.golovchenko.sillandia`, can never change after the first upload.

Texts and pictures are in `fastlane/metadata/android/`, one folder per language. In
Play Console, add each language as a translation of the store listing.

- **Rights:** Google Play asks you to have the rights to everything in the app.
- **Ads:** no. **App access:** everything available without a login.
- **Target audience:** only "Ages 5 and under", which applies the Families policy.
- **Data safety:** no data collected or shared.
- **Content rating:** a game, "no" to every question. **Category:** Educational.
- **Closed test:** personal accounts created after 13 November 2023 need at least 12
  testers for 14 days in a row.
- **Android TV:** add it under *Advanced settings → Form factors*, with `tvBanner.png`
  and `tvScreenshots`.
