# AH Cyber Lab — Release Notes v1.0.0

**Version:** 1.0.0 (versionCode 1)
**Package:** com.ahsan.cyberlab
**Build:** debug APK via GitHub Actions (`assembleDebug`)

## Implemented

- Premium dark cybersecurity dashboard with 8 functional module cards and
  Bengali/English toggle.
- **Phishing Lab:** 4 fictional training scenarios, local mock login,
  dummy credentials discarded immediately, form-structure analysis, walkthroughs.
- **Malware Behavior Lab:** 4 synthetic simulations (ransomware, trojan,
  spyware, keylogger) with timeline, file-change visualisation, 12 detection
  rules and severity scoring.
- **Malicious URL Lab:** real URI parsing, punycode, `@`/hex-IP obfuscation,
  subdomain/TLD/keyword/brand checks, pasted redirect-chain analysis,
  fictional URL generator, QR-content inspection.
- **Attack Scenario Center:** 4 scenarios with full attack lifecycle and
  defensive-response training.
- **APK Security Analyzer:** SAF import, binary AndroidManifest.xml parsing,
  permissions/components/SDK extraction, suspicious-permission flags,
  signing info, static report.
- **Image Security Analyzer:** EXIF, magic-byte signatures, SHA-256/SHA-512,
  LSB steganography exercise, metadata warnings.
- **Digital Forensics Lab:** hash verification, file-type ID, log parsing,
  evidence timeline, duplicate detection, PDF reports.
- **Security Intelligence Dashboard:** local history, risk statistics,
  search/filter, PDF export.
- Unit tests for hashing, URL analysis, AXML/APK parsing, malware rules,
  log parsing, file types and phishing analysis.

## Known limitations

- No INTERNET permission by design: redirect analysis works only on chains
  the user pastes; URLs are never fetched.
- QR inspection analyses pasted decoded QR content; there is no in-app
  camera QR scanner (no camera permission requested).
- LSB steganography output is a statistical hint only, never proof of
  hidden data.
- EXIF support depends on the image format; some formats carry no EXIF.
- APK parsing covers the standard binary-XML manifest; heavily obfuscated
  or non-standard manifests may parse partially (errors are reported, not hidden).
- Not yet tested on a physical device — see QA-REPORT.md.
