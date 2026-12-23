# JADX Mobile (Kotlin & Jetpack Compose)

[![Based on skylot/jadx](https://img.shields.io/badge/based%20on-skylot%2Fjadx%201.5.6-38bdf8)](https://github.com/skylot/jadx)
[![License: Apache-2.0](https://img.shields.io/badge/License-Apache%202.0-green.svg)](LICENSE)

**JADX Mobile** is a native **Kotlin + Jetpack Compose** Android decompiler, code browser, and APK patcher powered by `jadx-core 1.5.6`, 7 JADX input plugins, `baksmali`/`smali`, and `apksig`.

> **Attribution & License:** Based on **[skylot/jadx](https://github.com/skylot/jadx)** and licensed under the **Apache License 2.0** (see [LICENSE](LICENSE) and [NOTICE](NOTICE)).
> **Developer by Satyam Pandey**

---

## Key Features

- **Bilingual UI (English & हिन्दी):** Instant `EN / हिं` switcher in the top bar plus full Android `values` & `values-hi` string localization.
- **Native Embedded JADX 1.5.6 Engine:** Decompiles `APK`, `XAPK`, `APKM`, `AAB`, `DEX`, `JAR`, `CLASS`, and `SMALI` directly on-device in a foreground service (`JadxDecompilerService`) with live progress, logs, cancellation, and engine settings (mode toggle, deobfuscation, thread count).
- **Installed Apps & File Picker:** Decompile installed user apps directly or pick any APK/archive via the Android document picker.
- **Package Tree & Multi-Tab Code Editor:** Package-collapsed tree explorer, syntax-highlighted Java/Kotlin/Smali/XML/JSON viewer & editor, line wrapping, font size controls, in-file search, and image preview.
- **Global Project Search:** Search across Code, Class names, Resources, or All files with case-sensitive (`Aa`) and Regex (`.*`) filters.
- **Smali Extraction & APK Rebuild:** Extract `.smali` bytecode for any class via `Baksmali`, edit `.smali` or `resources/assets/`, recompile DEX via `Smali` + `DexPool`, and sign v1/v2/v3 APKs via `ApkSigner`.
- **ZIP Project Export:** Export any decompiled project to a `.zip` archive via Android's save dialog.

---

## Build & Install APK from GitHub

1. Push this repository to GitHub (the workflow at `.github/workflows/android-apk.yml` runs automatically on push or via **Actions -> Build Android APK -> Run workflow**).
2. Download the **`JADX-Mobile-debug-apk`** artifact from the completed GitHub Actions run.
3. Extract `app-debug.apk` and install it on any **Android 8.0+ (API 26+)** device.

### Building Locally

```bash
./gradlew assembleDebug
```

The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

### Customizing the App Launcher Icon

The adaptive launcher icon uses `app/src/main/res/drawable/img_launcher_portrait_1798052523877.jpg` (along with legacy `mipmap-*` icons). If you want to swap in an exact raw photo file from your local machine before running GitHub Actions, replace that drawable image and the `ic_launcher*.png` files in `app/src/main/res/mipmap-*`.

---

## Notes & Scope

- **On-device ART vs. Termux:** Embedded ART mode runs directly inside the app without external dependencies. Selecting **Termux / OpenJDK** in Engine Settings prepares the workspace for external Termux execution when Termux is installed on the device.
- **Rebuilding Modified Files:** On-device APK rebuild compiles edited `.smali` files and patches `resources/assets/` directly into the target APK; editing `.java` files requires using the **Smali** extraction button for bytecode patching on-device.

---

**Developer by Satyam Pandey**
