# Pro Motion build rendszer

## Android

Az Android alkalmazás Gradle buildje a repository gyökeréből fut. Az Android package ID: `hu.aidstudio.promotion`. A normál APK workflow és az AAB workflow külön marad; a Windows desktop átállás nem módosítja az Android build feladatait.

## Windows x64 desktop

A Windows desktop alkalmazás a `pc/` Compose Desktop projektből készül, a közös Kotlin/Compose források és a natív Skia/FFamp motor felhasználásával.

A GitHub Actions workflow:

- Fájl: `.github/workflows/windows.yml`
- Trigger: push a `main` branchre, `desktop-v*` tag vagy kézi indítás.
- Kimenet: Pro Motion Windows x64 telepítő és frissítőcsomag.
- Telepítőnév: `Pro-Motion-<version>-windows-x64-setup.exe`
- Frissítőcsomag: `Pro-Motion-<version>-windows-x64.ampack`
- Artifact: `pro-motion-windows-x64-<version>`

Lokális Windows buildhez JDK 21 (JetBrains Runtime ajánlott), Visual Studio C++ Build Tools, Git for Windows, Python 3, CMake, Ninja és a workflow által letöltött/fordított Skia és FFamp függőségek szükségesek.

A repository gyökeréből:

```powershell
./windows/ci_build.ps1 -Step all
```

A lépések külön is futtathatók: `skia`, `libraries`, `app`, `installers`.

## Windows kódaláírás

Az aláírás opcionális. A GitHub Actions repository secrets között az alábbi két érték adható meg:

- `WINDOWS_PFX_BASE64`: a kódaláíró PFX tanúsítvány Base64 formában.
- `WINDOWS_PFX_PASSWORD`: a PFX jelszava.

Ha mindkettő be van állítva, a workflow aláírja a Pro Motion saját EXE/DLL fájljait és a telepítőt, majd ellenőrzi az aláírásokat. Ha nincsenek beállítva, a build aláíratlanul készül el. A korábbi ProMotion SignPath projektazonosítóra már nem támaszkodik.

## Belső kompatibilitási nevek

A Kotlin forráscsomagok és néhány belső asset-/projektformátum-azonosító továbbra is az eredeti upstream `hu.aidstudio.promotion` és `application/x-absentmotion-project` neveket használja. Ezek nem a felhasználó által látott alkalmazásnevek és nem az Android package ID-k. Átnevezésük külön kompatibilitási migrációt igényelne, ezért a buildrendszer-átállás nem változtatja meg őket.
