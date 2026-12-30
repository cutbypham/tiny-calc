# tiny-calc

A tiny, zero-dependency, pure black-and-white OLED calculator for Android with persistent calculation history.

> **23.25 KB.** Smaller than a photo of a receipt. #1 class tiny Android calculator.

<p align="center">
  <img src="docs/screenshot.png" width="240" alt="tiny-calc app screenshot" />
</p>

## Features

- Pure `#000000` OLED black and `#FFFFFF` white UI
- Always-visible scrollable history right above the current expression
- Tap any history item to reuse its result, or long-press to copy it (long-press `AC` to clear history)
- Tap `COPY` in the top bar (or the live preview) to copy the current result straight to the clipboard
- Live result preview as you type
- Accurate decimal arithmetic (`BigDecimal` — no floating-point `0.1 + 0.2` glitches)
- Basic operations only: `+`, `−`, `×`, `÷`, `%`, backspace, `AC` (long-press `0` to toggle `+/−`)
- Zero external libraries, instant startup
- Quiet update check via GitHub Releases (checks at most every 12 hours; shows `UPDATE vX.Y.Z` link only when a newer release exists)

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
