<p align="center">
  <img src="docs/logo.png" alt="Pro Motion" width="128">
</p>

# Pro Motion

<p align="center">
  **Nyílt forráskódú videó-, animáció- és motion graphics szerkesztő Androidra és asztali számítógépekre.**
</p>

<p align="center">
  <img alt="Version 6.1.1" src="https://img.shields.io/badge/version-6.1.1-6C63FF?style=for-the-badge">
  <img alt="Android" src="https://img.shields.io/badge/Android-API%2026%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white">
  <img alt="Windows x64" src="https://img.shields.io/badge/Desktop-Windows%20x64-0078D4?style=for-the-badge&logo=windows">
  <img alt="License Apache 2.0" src="https://img.shields.io/badge/license-Apache--2.0-2b2b33?style=for-the-badge">
</p>

<p align="center">
  <a href="https://github.com/AIDStudio/ProMotion/releases">Kiadások</a> ·
  <a href="https://github.com/AIDStudio/ProMotion/actions">Build folyamatok</a> ·
  <a href="docs/BUILD.md">Fordítási útmutató</a> ·
  <a href="docs/PRO_MOTION_BUILD.md">Pro Motion build dokumentáció</a>
</p>

---

# Magyar

## A projektről

A **Pro Motion** egy többplatformos videó-, animáció- és motion graphics szerkesztő. A projekt az AbsentMotion nyílt forráskódú kódbázisára épül, amelyet az AIDStudio Pro Motion néven fejleszt és alakít tovább.

A cél egy egységes szerkesztői élmény biztosítása Androidon és asztali számítógépeken. A projekt közös Kotlin/Compose és natív C++/Skia alapokra épít; az Android és a PC-s alkalmazás külön platformmodulból készül.

**Android alkalmazásazonosító:** `hu.aidstudio.promotion`

**Jelenlegi projektverzió:** `6.1.1`  
A verzióadatok forrása a gyökérben található `version.properties`.

## Főbb képességek

A kódbázisban elérhető szerkesztési rendszerek többek között:

- **Réteg- és timeline szerkesztés:** videó-, kép-, szöveg-, hang-, alakzat- és egyéb rétegek kezelése, vágás, rendezés, csoportosítás.
- **Keyframe animáció:** pozíció, méret, forgatás, átlátszóság, színek és effektparaméterek animálása, easing görbékkel.
- **Effektek és átmenetek:** színkorrekció, blur, torzítás, stilizálás, mozgásalapú és egyéb vizuális effektek.
- **Rajzolás és alakzatok:** vektoros útvonalak, maszkok, ecsetek, kitöltések, szegélyek, árnyékok és gradiensek.
- **Szöveganimáció:** szövegrétegek, betűnkénti animációk, tipográfiai beállítások.
- **Videós eszközök:** sebességmódosítás, freeze frame, követés, képkivágás és egyéb videófeldolgozási funkciók.
- **3D funkciók:** 3D objektumok, kamera, fények és térbeli rétegkezelés.
- **Hangkezelés:** hangsávok, hullámforma, hangerő, hanghatások és hanghoz kötött animációk.
- **Import és export:** projekt- és médiaimport, videó-, hang- és képkimenetek a platformon elérhető kodekek és funkciók szerint.
- **AI-alapú eszközök:** egyes feldolgozási funkciókhoz külön letölthető modellek szükségesek; a kompatibilitás eszköz- és platformfüggő.

A felsorolás a projekt kódbázisának képességeit mutatja be. Az egyes funkciók elérhetősége, teljesítménye és kompatibilitása platformonként eltérhet.

## Platformok és buildváltozatok

### Android

Az Android-alkalmazás a Gradle-alapú `android/` modulból készül, a közös forráskódot a `shared/` könyvtárral használja.

| Változat | Minimum Android | ABI / cél |
|---|---:|---|
| FOSS | Android 13 / API 33 | arm64-v8a vagy x86_64 |
| Compatible | Android 8 / API 26 | arm64-v8a vagy x86_64 |
| Compatible 32-bit | Android 8 / API 26 | armeabi-v7a |

A pontos támogatás a natív függőségektől és az eszköz képességeitől is függ. A FOSS és Compatible változatok funkciókészlete eltérhet.

### Windows asztali alkalmazás

A PC-s alkalmazás a `pc/` Compose Desktop modulra épül. A Windows x64 buildhez külön natív build- és csomagolófolyamat tartozik:

- Windows x64 desktop alkalmazás.
- Pro Motion nevű alkalmazásindító és telepítő.
- Windows telepítőcsomag: `Pro-Motion-<verzió>-windows-x64-setup.exe`.
- Frissítőcsomag: `Pro-Motion-<verzió>-windows-x64.ampack`.
- GitHub Actions workflow: [windows.yml](.github/workflows/windows.yml).

A Windows build infrastruktúrája be van állítva, de minden új forrásmódosítás után ellenőrizni kell a tényleges build eredményét. A workflow létrejötte önmagában nem jelent sikeres, tesztelt kiadást.

### Egyéb asztali platformok

A repository tartalmaz macOS- és Linux-specifikus buildkódot is. Ezek aktuális állapotát és kiadási készültségét külön kell ellenőrizni; ez a README nem állítja, hogy minden platformhoz jelenleg validált, letölthető Pro Motion kiadás tartozik.

## Fordítás Androidra

### Szükséges eszközök

- JDK 21
- Android SDK, Android Platform 37
- Android Build Tools 37.0.0
- Android NDK 30.0.16248370
- CMake 3.31.6
- Ninja
- Git és a repository submodule-jai

A repository gyökérkönyvtárából:

```bash
./gradlew :app:assembleFossRelease
```

Compatible változatok:

```bash
./gradlew :app:assembleCompatRelease :app:assembleCompat32Release
```

x86_64 buildhez:

```bash
./gradlew -PamAbi=x86_64 :app:assembleFossRelease :app:assembleCompatRelease
```

A teljes környezet és a további fordítási részletek: [docs/BUILD.md](docs/BUILD.md).

## Android AAB build

Az Android App Bundle build külön workflow-ban található:

- [AAB build workflow](.github/workflows/aab.yml)
- Kézi indítás a GitHub Actions felületéről.
- ABI választás: `arm64-v8a` vagy `x86_64`.
- Kimenetek: FOSS, Compatible és Compatible 32-bit AAB változatok.

A release aláírásához a repository GitHub Secrets beállításaiban az alábbi értékeket kell megadni:

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Ha bármelyik hiányzik, a workflow aláíratlan AAB fájlokat készít. A titkos kulcsot és jelszavakat ne commitold a repositoryba.

## Fordítás Windowsra

A Windows buildhez Windows x64 környezet és az alábbi eszközök szükségesek:

- JDK 21 / JetBrains Runtime
- Visual Studio C++ Build Tools, x64 C++ toolchain
- CMake és Ninja
- Git for Windows
- Python 3

A repository gyökérkönyvtárából PowerShellben:

```powershell
.\windows\ci_build.ps1 -Step all
```

A build külön lépésekben is futtatható:

```powershell
.\windows\ci_build.ps1 -Step skia
.\windows\ci_build.ps1 -Step libraries
.\windows\ci_build.ps1 -Step app
.\windows\ci_build.ps1 -Step installers
```

A Windows GitHub Actions workflow automatikusan elindul a `main` branch releváns push eseményeinél, `desktop-v*` tageknél, és kézzel is indítható. A részletes buildleírás: [docs/PRO_MOTION_BUILD.md](docs/PRO_MOTION_BUILD.md).

### Windows kódaláírás

Az aláírás opcionális. A workflow az alábbi repository Secrets értékeket használja:

- `WINDOWS_PFX_BASE64`
- `WINDOWS_PFX_PASSWORD`

Mindkettő beállítása esetén a Windows build aláírja a saját alkalmazásfájljait és a telepítőt. Beállításuk nélkül a build aláíratlanul készül. A tanúsítványt és a jelszót soha ne tárold a forráskódban.

## Projektstruktúra

| Könyvtár | Feladat |
|---|---|
| `android/` | Android alkalmazás és Gradle konfiguráció |
| `pc/` | Compose Desktop alkalmazás |
| `shared/` | Közös Kotlin/Compose források, natív C++ motor és erőforrások |
| `windows/` | Windows build, natív launcher és telepítő |
| `macos/` | macOS platformspecifikus fájlok |
| `linux/` | Linux platformspecifikus fájlok |
| `tools/` | Build- és fejlesztői segédeszközök |
| `third_party/` | Külső függőségek és alprojektek |
| `docs/` | Fejlesztői, build-, kompatibilitási és jogi dokumentáció |

## Közreműködés, biztonság és adatvédelem

- Közreműködés: [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md)
- Közösségi irányelvek: [docs/COMMUNITY_GUIDELINES.md](docs/COMMUNITY_GUIDELINES.md)
- Biztonsági hibák jelentése: [docs/SECURITY.md](docs/SECURITY.md)
- Adatvédelmi tájékoztató: [docs/PRIVACY.md](docs/PRIVACY.md)
- Változások és kiadási előzmények: [docs/CHANGELOG.md](docs/CHANGELOG.md)
- Külső komponensek és licencek: [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md)

Biztonsági problémát ne nyilvános issue-ban tegyél közzé; kövesd a biztonsági dokumentumban leírt eljárást.

## Licenc és eredet

A projekt forráskódja az [Apache License 2.0](LICENSE) feltételei szerint érhető el. A Pro Motion az AbsentMotion kódbázisára épülő, attól függetlenül továbbfejlesztett projekt. Az eredeti szerzői és attribúciós megjegyzéseket a [NOTICE](NOTICE) fájl tartalmazza; a külső komponensek licencadatai a [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md) dokumentumban találhatók.

A licenc és a NOTICE fájl megtartása a továbbterjesztés során kötelező. A Pro Motion nem állítja, hogy kapcsolatban állna vagy hivatalosan képviselné az Adobe, Alight Motion vagy CapCut termékeket.

---

# English

## About

**Pro Motion** is a cross-platform video, animation and motion graphics editor. It is built on the open-source AbsentMotion codebase and is being continued and adapted by AIDStudio under the Pro Motion name.

The project aims to provide a consistent editing experience on Android and desktop computers. It uses shared Kotlin/Compose code and a native C++/Skia engine, with separate Android and PC application modules.

**Android application ID:** `hu.aidstudio.promotion`

**Current project version:** `6.1.1`  
The version is defined in the root `version.properties` file.

## Main capabilities

The codebase includes editing systems such as:

- **Layers and timeline editing:** video, image, text, audio, shape and other layers, with trimming, arranging and grouping.
- **Keyframe animation:** animate position, size, rotation, opacity, colours and effect parameters with easing curves.
- **Effects and transitions:** colour, blur, distortion, stylization, motion-based and other visual effects.
- **Drawing and shapes:** vector paths, masks, brushes, fills, borders, shadows and gradients.
- **Text animation:** text layers, per-character animation and typography controls.
- **Video tools:** speed changes, freeze frames, tracking, reframing and other video-processing features.
- **3D features:** 3D objects, cameras, lights and spatial layer handling.
- **Audio editing:** audio tracks, waveforms, volume, audio effects and audio-driven animation.
- **Import and export:** project and media import, plus video, audio and image output depending on platform codecs and capabilities.
- **AI-assisted tools:** some processing features require separately downloaded models; compatibility depends on the device and platform.

This list describes capabilities present in the codebase. Availability, performance and compatibility can vary between platforms.

## Platforms and build variants

### Android

The Android app is built from the Gradle-based `android/` module and uses shared sources from `shared/`.

| Variant | Minimum Android | ABI / target |
|---|---:|---|
| FOSS | Android 13 / API 33 | arm64-v8a or x86_64 |
| Compatible | Android 8 / API 26 | arm64-v8a or x86_64 |
| Compatible 32-bit | Android 8 / API 26 | armeabi-v7a |

Actual support also depends on native dependencies and device capabilities. The FOSS and Compatible variants may have different feature sets.

### Windows desktop app

The PC application is based on the `pc/` Compose Desktop module. Windows x64 uses a dedicated native build and packaging pipeline:

- Windows x64 desktop application.
- Pro Motion application launcher and installer.
- Windows installer: `Pro-Motion-<version>-windows-x64-setup.exe`.
- Update package: `Pro-Motion-<version>-windows-x64.ampack`.
- GitHub Actions workflow: [windows.yml](.github/workflows/windows.yml).

The Windows build infrastructure is configured, but actual build results must be verified after source changes. Having a workflow in the repository does not, by itself, mean that a tested release is available.

### Other desktop platforms

The repository also contains macOS- and Linux-specific build code. Their current state and release readiness must be checked separately; this README does not claim that validated, downloadable Pro Motion releases are currently available for every platform.

## Building for Android

### Requirements

- JDK 21
- Android SDK, Android Platform 37
- Android Build Tools 37.0.0
- Android NDK 30.0.16248370
- CMake 3.31.6
- Ninja
- Git and the repository submodules

From the repository root:

```bash
./gradlew :app:assembleFossRelease
```

Compatible variants:

```bash
./gradlew :app:assembleCompatRelease :app:assembleCompat32Release
```

For x86_64:

```bash
./gradlew -PamAbi=x86_64 :app:assembleFossRelease :app:assembleCompatRelease
```

See [docs/BUILD.md](docs/BUILD.md) for the full environment setup and additional build details.

## Android AAB builds

Android App Bundle builds are handled by a separate workflow:

- [AAB build workflow](.github/workflows/aab.yml)
- Start it manually from the GitHub Actions interface.
- Select ABI: `arm64-v8a` or `x86_64`.
- Outputs: FOSS, Compatible and Compatible 32-bit AAB variants.

To sign release bundles, configure these repository GitHub Secrets:

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

If any value is missing, the workflow creates unsigned AAB files. Never commit signing keys or passwords to the repository.

## Building for Windows

The Windows build requires a Windows x64 environment with:

- JDK 21 / JetBrains Runtime
- Visual Studio C++ Build Tools with the x64 C++ toolchain
- CMake and Ninja
- Git for Windows
- Python 3

From the repository root, run in PowerShell:

```powershell
.\windows\ci_build.ps1 -Step all
```

The build can also be run in separate steps:

```powershell
.\windows\ci_build.ps1 -Step skia
.\windows\ci_build.ps1 -Step libraries
.\windows\ci_build.ps1 -Step app
.\windows\ci_build.ps1 -Step installers
```

The Windows GitHub Actions workflow runs on relevant pushes to the `main` branch, on `desktop-v*` tags, and can also be started manually. See [docs/PRO_MOTION_BUILD.md](docs/PRO_MOTION_BUILD.md) for details.

### Windows code signing

Signing is optional. The workflow uses these repository Secrets:

- `WINDOWS_PFX_BASE64`
- `WINDOWS_PFX_PASSWORD`

When both are configured, the workflow signs the app's own executable files and the installer. Without them, the build is unsigned. Never store the certificate or password in source control.

## Repository structure

| Directory | Purpose |
|---|---|
| `android/` | Android app and Gradle configuration |
| `pc/` | Compose Desktop application |
| `shared/` | Shared Kotlin/Compose sources, native C++ engine and resources |
| `windows/` | Windows build, native launcher and installer |
| `macos/` | macOS-specific files |
| `linux/` | Linux-specific files |
| `tools/` | Build and development utilities |
| `third_party/` | External dependencies and subprojects |
| `docs/` | Developer, build, compatibility and legal documentation |

## Contributing, security and privacy

- Contributing: [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md)
- Community guidelines: [docs/COMMUNITY_GUIDELINES.md](docs/COMMUNITY_GUIDELINES.md)
- Reporting security issues: [docs/SECURITY.md](docs/SECURITY.md)
- Privacy policy: [docs/PRIVACY.md](docs/PRIVACY.md)
- Changelog and release history: [docs/CHANGELOG.md](docs/CHANGELOG.md)
- Third-party components and licences: [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md)

Do not disclose security vulnerabilities in public issues. Follow the process described in the security document.

## Licence and origins

The project source code is available under the terms of the [Apache License 2.0](LICENSE). Pro Motion is an independently developed continuation based on the AbsentMotion codebase. Original copyright and attribution notices are retained in [NOTICE](NOTICE); third-party component licence information is available in [docs/THIRD_PARTY_NOTICES.md](docs/THIRD_PARTY_NOTICES.md).

The licence and NOTICE file must be retained when redistributing the project. Pro Motion does not claim affiliation with or official endorsement by Adobe, Alight Motion or CapCut.
