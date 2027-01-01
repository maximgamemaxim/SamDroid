# SamDroid architecture

```text
QubeActivity / SamsungCompatibilityActivity
        |
        v
MachineController + SamDroidMachineProfile
        |
        v
VMExecutor (Java/JNI argument construction)
        |
        v
libqemu-system-aarch64.so + QubeVM native addons
        |
        +--- QGE framebuffer / VNC
        +--- QubeInput (touch and keyboard)
        +--- QubeAudio (AAudio)
        +--- SLIRP user networking
        +--- QMP / serial control
```

The Java package names under `com.max2idea.android.qube` and the `com.qube.emu.lib` namespace are retained deliberately: JNI symbol names and the upstream native build refer to them. The application ID is `com.maximgamemaxim.samdroid`.

`SamDroidMachineProfile` runs only when a new VM is created. It does not rewrite saved machines and does not define a Samsung machine. It selects conservative generic ARM64 defaults: one vCPU, 1024 MB RAM, `usb-tablet`, user networking, and `intel-hda` audio. The board defaults already select `virt`, `ramfb`, and UEFI for `aarch64`.

`SamsungFirmwareGuard` is the filename heuristic. `VmDiskGuard` applies it at the main activity, QGE removable-drive dialog, `MachineController`, and immediately before QEMU argument generation (including resolved paths), so the QGE picker or an imported saved configuration cannot bypass it. It is a compatibility blocking helper, not a firmware parser or a security sandbox.

The native backend is built separately from the pinned QubeVM source and its external dependencies. No prebuilt native library or Samsung firmware is committed.
