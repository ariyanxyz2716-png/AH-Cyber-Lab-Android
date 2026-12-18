# AH Cyber Lab — QA Report (v1.0.0, draft)

**Status: source complete, build NOT yet verified.** This project was built
locally on a VM with no JDK and no Android SDK installed, so no local Gradle
build or unit-test run was possible. The GitHub Actions build (push to the
`AH-Cyber-Lab-Android` repository) is the first real verification step and
must pass before any APK is delivered to the user. **Do not report the APK as
working until that build is green.**

## What was verified locally (without a build)

- [x] Full source tree created (see file list in the delivery report).
- [x] Gradle config reuses the proven pattern from AH Cyber Toolkit
      (AGP 8.13.2, Kotlin 2.3.21, JDK 17, Gradle 8.13, compilerOptions DSL —
      no `kotlinOptions { jvmTarget }`, no `android-actions/setup-android@v3`).
- [x] Brace/paren balance checked mechanically on every `.kt` file.
- [x] English/Bengali string-resource key parity checked mechanically
      (`values/strings.xml` vs `values-bn/strings.xml`).
- [x] Every `R.string.*` referenced in Kotlin exists in `strings.xml`.
- [x] Unit-test expectations checked by hand against the engine code and
      published hash vectors (SHA-256/SHA-512 of `"abc"` and `""`).
- [x] Synthetic AXML builder in `ApkAnalyzerTest` hand-checked against the
      AXML format the parser implements (string pool, start-element chunks,
      typed values).

## What was NOT tested (must be done before delivery)

- [ ] `gradle testDebugUnitTest` on GitHub Actions — **not run**.
- [ ] `gradle assembleDebug` on GitHub Actions — **not run**.
- [ ] APK install / launch on a physical device — **not tested**.
- [ ] SAF file picking, EXIF extraction on real photos, PDF export — **not
      tested on a device** (code paths written, unverified at runtime).
- [ ] APK parsing against a real-world APK (only a synthetic manifest/APK
      is covered by tests).
- [ ] Bengali strings rendered on-device (translations are written but not
      visually reviewed).

## Known limitations (honest)

- No INTERNET permission by design: redirect-chain analysis works only on
  chains the user pastes; URLs are never fetched or followed.
- QR inspection analyses pasted decoded QR content; there is no in-app
  camera QR scanner (no camera permission requested).
- LSB steganography output is a statistical hint only, never proof of
  hidden data.
- EXIF support depends on the image format; some formats carry no EXIF.
- APK parsing covers the standard binary-XML manifest; heavily obfuscated
  or non-standard manifests may parse partially (errors are reported, not hidden).
- The 4-button scenario row in the Phishing Lab may wrap/overflow on very
  narrow screens; visually verify on a phone.

## Intentionally excluded (would cross into real attack capability)

These were requested-adjacent capabilities that are **deliberately left out**
and must not be added without a separate, explicit safety review:

- Sending phishing pages or links to anyone, or hosting a phishing page.
- Collecting, storing, logging or transmitting any real credentials.
- Fetching/following suspicious URLs or redirect chains over the network.
- Executing imported APKs or any unknown file.
- Real malware/spyware samples, executable payloads, or persistence mechanisms.
- Network interception, covert surveillance, keystroke capture on the device.
- Automated upload of analysis results anywhere.

## Test plan for the GitHub build

1. Push to `AH-Cyber-Lab-Android`, watch the Actions run.
2. Confirm `testDebugUnitTest` passes (36 tests) and `assembleDebug` succeeds.
3. Download the APK artifact, record size + SHA-256.
4. Install on a physical phone; smoke-test each of the 8 modules:
   dashboard navigation, language toggle, URL analysis, phishing simulation,
   malware simulation, scenario walkthrough, APK import of a known APK,
   image import of a photo with EXIF, log analysis, PDF export, history
   search/clear.
5. Update this report with the real results.
