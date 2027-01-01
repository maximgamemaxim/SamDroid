# Changelog

## 0.1.0 — experimental

- Imported the QubeVM Android/QEMU backend with a pinned source commit and GPL notices.
- Changed the application ID/name to SamDroid and removed the upstream test signing key.
- Made ARM64 `aarch64-softmmu` the reference native build and disabled KVM by default.
- Added KVM device capability checks and a TCG fallback.
- Added conservative ARM64 VM defaults for touch, networking and audio.
- Added the Compatibility screen and Samsung/TWRP VM-disk guard across main and QGE drive pickers.
- Added verified, pinned UEFI asset fetching and documentation.
- Explicitly documented that Samsung S7 firmware, model-specific TWRP, cellular and NFC are unsupported.
