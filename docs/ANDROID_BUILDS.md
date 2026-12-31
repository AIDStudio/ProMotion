# Android APK build system

Pro Motion has two independent Android APK workflows. Use the Debug workflow for development and the Release workflow for distribution builds.

## 1. Debug APKs

Workflow: [Android Debug APK Build](../.github/workflows/debug.yml)

1. Open the repository's **Actions** tab.
2. Select **Android Debug APK Build**.
3. Select the 64-bit ABI:
   - `arm64-v8a` (default; most modern Android phones)
   - `x86_64` (Intel/AMD Android devices and emulators)
4. Select **Run workflow**.
5. Open the completed workflow run and find **Artifacts** at the bottom.
6. Download `pro-motion-debug-apks-<abi>`.

The downloaded archive contains:

- `ProMotion-debug-foss-<abi>.apk`
- `ProMotion-debug-compat-<abi>.apk`
- `ProMotion-debug-compat32-armeabi-v7a.apk`
- `SHA256SUMS.txt`

Debug APKs use Android's debug signing key. They are intended for development and testing, not public distribution. The 32-bit compatibility APK always targets `armeabi-v7a`, regardless of the selected 64-bit ABI.

## 2. Release APKs

Workflow: [Android Release APK Build](../.github/workflows/build.yml)

The release workflow can be started manually from **Actions**, and it also runs for version tags matching `v*`.

The build produces separate artifacts:

- `pro-motion-release-foss-arm64-v8a`
- `pro-motion-release-compat-arm64-and-32bit`
- `pro-motion-release-x86_64`

Open the completed workflow run and download the required artifact from its **Artifacts** section. Release builds are optimized and minified. The current APK workflow validates unsigned APK packaging; it does not automatically sign APKs with a private release key. Do not treat an unsigned APK as a signed production release.

## 3. Release signing

The Gradle Android module reads `android/signing.properties` when that file exists. Keep the keystore and passwords out of Git.

The separate AAB workflow supports these repository secrets:

- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

The AAB workflow writes a temporary `android/signing.properties` file and removes the signing material after the build. The APK release workflow currently produces unsigned APKs; configure an equivalent protected signing step before distributing signed APKs.

## 4. Local build output locations

When building locally from the repository root, Gradle writes APKs under:

```text
android/build/outputs/apk/
├── foss/
│   ├── debug/
│   └── release/
├── compat/
│   ├── debug/
│   └── release/
└── compat32/
    ├── debug/
    └── release/
```

For example:

- Debug FOSS: `android/build/outputs/apk/foss/debug/`
- Release FOSS: `android/build/outputs/apk/foss/release/`
- Debug Compatible: `android/build/outputs/apk/compat/debug/`
- Release Compatible: `android/build/outputs/apk/compat/release/`
- 32-bit Compatible: `android/build/outputs/apk/compat32/<buildType>/`

The CI workflows upload the APKs as GitHub Actions artifacts. They are not automatically copied to your phone or to the repository. Download the artifact from the workflow run to get the built files.

## 5. Which workflow should I use?

| Goal | Workflow |
|---|---|
| Test a development change | Android Debug APK Build |
| Install a debug build on a device | Android Debug APK Build |
| Create optimized APKs for a release candidate | Android Release APK Build |
| Build Android App Bundles | AAB release build |

Always test the downloaded APK on a real device or emulator. A successful CI build verifies compilation and packaging, not every runtime feature.
