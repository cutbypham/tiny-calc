# tiny-calc

A tiny, zero-dependency, pure black-and-white OLED calculator for Android with persistent calculation history.

## Features

- Pure `#000000` OLED black and `#FFFFFF` white UI
- Always-visible scrollable history right above the current expression
- Tap any history item to reuse its result, or tap `CLEAR` to wipe history
- Live result preview as you type
- Accurate decimal arithmetic (`BigDecimal` — no floating-point `0.1 + 0.2` glitches)
- Basic operations only: `+`, `−`, `×`, `÷`, `%`, `( )`, backspace, clear
- Zero external libraries, zero permissions, instant startup

## Build

Requires JDK 17, Gradle 8.10+, and Android SDK 35.

```bash
gradle assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

## License

[MIT](LICENSE)
