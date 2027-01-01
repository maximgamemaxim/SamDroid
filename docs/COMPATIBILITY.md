# Совместимость и ограничения

## Галактика S7 против виртуальной машины

Galaxy S7 uses different SoCs (Exynos 8890 or Snapdragon 820), GPU, bootloader, baseband and vendor drivers. QEMU's ARM documentation lists boards such as Exynos4 (`nuri`, `smdkc210`) and the generic `virt` board, not an Exynos 8890 Galaxy S7 machine. A Samsung `.tar.md5` package contains partitions and signed/device-specific components; writing it to a QCOW2/raw disk does not emulate those components.

TWRP images are also model-specific. A TWRP image for `herolte`, `heroltexx`, or another Samsung model cannot be attached to a generic `virt` VM and expected to boot. The same applies to custom ROM ZIPs intended for a physical phone.

## Что может работать

При правильном guest image и native backend:

- QGE framebuffer или VNC display;
- touch/keyboard through emulated input devices;
- QCOW2/raw virtual disks and removable media;
- AAudio output in the QGE build;
- SLIRP user-mode network (guest has Internet through the phone, not a cellular modem);
- QMP control and serial console where enabled.

These are virtual devices. They do not prove support for the physical Infinix screen, touch controller, audio codec, NFC chip, or cellular modem.

## Что не может работать

- Samsung Galaxy S7 stock firmware or model-specific TWRP/custom ROM as a bootable VM;
- Exynos 8890/Snapdragon 820 hardware emulation;
- NFC controller, secure element, or host NFC passthrough;
- cellular modem/LTE/5G;
- camera and physical sensor passthrough;
- direct host GPU access (virtual 3D acceleration is a separate, limited feature);
- KVM on a stock kernel without `/dev/kvm` and permission.

## KVM и производительность

Stock Android generally does not expose `/dev/kvm` to ordinary apps. SamDroid therefore checks the device node and permissions before advertising KVM, and the reference native build uses `USE_KVM=false`. TCG is software emulation and can be very slow on a phone. Enabling MTTCG or high priority does not create KVM and may reduce phone stability or cause heating.

## Firmware guard

`SamsungFirmwareGuard` blocks likely Samsung Odin packages and TWRP images when they are selected as VM disks. It is intentionally conservative and filename-based:

- `.tar` and `.tar.md5` → Samsung/Odin package;
- any `.zip` installer/archive → device-specific package, not a raw VM disk;
- TWRP `.img`/archives → recovery image;
- `.qcow2`, `.raw`, `.iso` → potentially usable generic VM media, still requiring verification;
- other names → unknown, not automatically compatible.

The guard runs in both drive pickers, in the machine controller, and before QEMU arguments are generated so imported configurations are checked too. It can still be bypassed by renaming a file and is not a security sandbox. Always verify the guest image yourself.
