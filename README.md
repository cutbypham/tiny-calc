<div align="center">
  <img src="docs/icon.svg" width="84" height="84" alt="tiny-calc icon" />
  <h1>tiny-calc</h1>
  <p><b>A tiny, zero-dependency, pure black-and-white OLED calculator for Android with persistent calculation history.</b></p>
  <blockquote><b>23.25 KB.</b> Smaller than a photo of a receipt. #1 class tiny Android calculator.</blockquote>
</div>

## Screenshot

<p align="center">
  <img src="docs/screenshot.png" width="240" alt="tiny-calc app screenshot" />
</p>

## Why tiny-calc?

- **Pure OLED monochrome:** `#000000` black and `#FFFFFF` white UI with zero clutter and instant startup.
  *(Why was the calculator sad? Someone told it it couldn't count on anyone.)*
- **Always-visible history:** scrollable calculation history sits right above the current expression. Tap any item to reuse its result, long-press to copy it, or long-press `AC` to clear.
- **One-tap copy & live preview:** tap `COPY` in the top bar (or the live preview) to send the result straight to your clipboard.
- **Real decimal math:** uses `BigDecimal` so `0.1 + 0.2` actually equals `0.3`, not a philosophical crisis.
- **Just the basics:** `+`, `-`, `×`, `÷`, `%`, backspace, `AC` (long-press `0` to toggle `+/-`).
- **Zero external libraries:** plus a quiet GitHub Releases update check (at most every 12 hours; shows `UPDATE vX.Y.Z` only when a newer release exists).

## Releases

Push a version tag (e.g. `v1.0.1`) to trigger the GitHub Action that builds and attaches the release APK automatically.

## Build

Requires JDK 17, Gradle 8.10+, and Android SDK 35.

```bash
gradle assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

## License

[MIT](LICENSE)
