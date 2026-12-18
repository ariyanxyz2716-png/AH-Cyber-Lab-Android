# AH Cyber Lab — Android Edition

A native Android cybersecurity research lab for **isolated, local-only, fictional
training and analysis**. Everything runs on-device. Nothing is uploaded, no
real credentials are ever collected, and no real attack is ever performed.

- **App:** AH Cyber Lab
- **Package:** `com.ahsan.cyberlab`
- **Platform:** Native Android, Kotlin, Jetpack Compose, MVVM
- **minSdk 26 · targetSdk 35 · compileSdk 36 · AGP 8.13.2 · Kotlin 2.3.21 · JDK 17**
- **Languages:** Bengali and English (in-app toggle)
- **Permissions requested:** none

## Modules (8)

1. **Phishing Lab** — fictional local-only login simulations (`.example-train`
   domains that cannot resolve). Dummy credentials are accepted and immediately
   discarded — never stored, logged or sent. Suspicious-form detection and
   educational walkthroughs.
2. **Malware Behavior Lab** — synthetic datasets only. Simulated ransomware,
   trojan, spyware and keylogger behaviour, file-modification visualisation,
   detection rules, severity scoring, incident timeline. No real malware.
3. **Malicious URL Lab** — real `java.net.URI` parsing, punycode/IDN detection,
   `@` and hex-IP obfuscation, subdomain/TLD/keyword analysis, brand
   impersonation, redirect-chain analysis on pasted chains (nothing is fetched),
   fictional malicious-URL generator, QR-content inspection.
4. **Attack Scenario Center** — credential theft, ransomware, spyware and
   malicious-attachment scenarios with interactive attack-lifecycle steps and
   defensive-response training.
5. **APK Security Analyzer** — import a real APK via the Storage Access
   Framework, parse the binary `AndroidManifest.xml` (AXML), extract package,
   permissions, activities/services/receivers, SDK versions, suspicious
   permissions, META-INF signing info and v2 signature-block detection.
   **Imported APKs are never executed.**
6. **Image Security Analyzer** — EXIF via `androidx.exifinterface`, file
   signatures (magic bytes), SHA-256/SHA-512, integrity comparison, LSB
   steganography statistics exercise, embedded-metadata warnings.
7. **Digital Forensics Lab** — hash verification against known vectors,
   file-type identification, log parsing (timestamps, levels, suspicious
   patterns), evidence timeline, duplicate detection by hash, PDF forensic
   reports (`android.graphics.pdf.PdfDocument`).
8. **Security Intelligence Dashboard** — local analysis history (file-based,
   private storage), totals, threat indicators, risk statistics, search/filter,
   exportable PDF reports.

## Safety rules (by design)

- No `INTERNET` permission, no background services, no uploads.
- No credential collection or transmission; dummy training credentials are
  discarded immediately.
- No executable malware, spyware, covert surveillance, persistence or network
  interception. Features that would cross into a real attack capability are
  intentionally excluded — see `QA-REPORT.md`.
- Imported files are read-only; user files are never modified.

## Build

GitHub Actions (`.github/workflows/android-build.yml`): JDK 17, Gradle 8.13,
`testDebugUnitTest` then `assembleDebug`, APK uploaded as an artifact.
No `android-actions/setup-android` step — the runner's preinstalled SDK is used.

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

## Tests

Unit tests in `app/src/test/java/com/ahsan/cyberlab/` cover SHA-256/SHA-512
known vectors, URL analysis (punycode, `@` obfuscation, IP/hex-IP hosts,
brand impersonation), AXML parsing with a synthetic binary manifest, APK
analysis with a synthetic APK, malware rule scoring, log parsing, file-type
detection, LSB statistics and phishing-form analysis. All pure JVM.

## Project layout

```
app/src/main/java/com/ahsan/cyberlab/
  MainActivity.kt                # Compose navigation (9 routes)
  core/                          # Pure-Kotlin engines (testable, no Android UI dep)
    HashUtils.kt  FileTypeDetector.kt  UrlAnalyzer.kt  PhishingLab.kt
    MalwareBehaviorLab.kt  AttackScenarioCenter.kt
    AxmlParser.kt  ApkAnalyzer.kt
    ImageAnalyzerCore.kt  ForensicsLab.kt
  data/                          # Android wrappers: HistoryStore, ImageAnalyzer (EXIF),
                                 # PdfReportGenerator, LanguageManager
  ui/theme/  ui/components/  ui/screens/ (8 module screens + dashboard)
  ui/viewmodel/LabViewModel.kt   # MVVM, Dispatchers.IO for file work
app/src/main/res/values/strings.xml        # English
app/src/main/res/values-bn/strings.xml     # Bengali
```
