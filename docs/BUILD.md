# Сборка SamDroid / QEMU backend

## Требования

- Linux x86_64 (upstream native build не поддерживает Windows);
- JDK 17;
- Android SDK platform 37 и build-tools;
- Android NDK `30.0.16248370`;
- Python 3, Meson, Ninja, make, clang, pkg-config, flex, bison, gettext, rsync и native build dependencies listed in `docs/QUBEVM-BUILD.md`.

Native source dependencies are not vendored: QEMU, glib, libffi, pixman, libslirp, libepoxy, virglrenderer and dxvk have separate licenses and large source trees. Use the pinned upstream instructions and patches in `docs/QUBEVM-BUILD.md`.

## 1. Generic UEFI assets

```bash
python3 tools/fetch_backend_assets.py
```

The script downloads the source archive for QubeVM commit `2470507510ef9cb33169e71cea9f7ff95894a584`, verifies the archive SHA-256, and extracts only four files into `qubevm/src/main/assets/roms/`. Each output file is also SHA-256 checked. The files are ignored by Git.

Offline reproduction is possible with the same pinned archive:

```bash
python3 tools/fetch_backend_assets.py --archive /path/to/pinned-archive.tar.gz
```

These are generic QEMU/UEFI files, **not Samsung firmware**.

## 2. Native backend

Prepare the external source directories under `qubevm/src/main/jni/` as described in `docs/QUBEVM-BUILD.md`, then apply the upstream patches. The reference configuration in this repository is:

```make
BUILD_HOST=arm64-v8a
BUILD_GUEST=aarch64-softmmu
USE_QEMU_VERSION=11.2.0
USE_KVM=false
```

Build from the native directory:

```bash
cd qubevm/src/main/jni
NDK_ROOT=/path/to/android-ndk-r30 \
BUILD_HOST=arm64-v8a \
BUILD_GUEST=aarch64-softmmu \
USE_QEMU_VERSION=11.2.0 \
USE_KVM=false \
BUILD_THREADS=4 \
make qube
```

The upstream makefile has cleaning targets that remove native output and generated asset directories. Back up anything important and do not run `distclean`/`clean-qemu` blindly. `make` and `make all` build only the configured host/guest combination; multi-guest output requires an explicit `BUILD_GUEST` list. Native `.so` files and `jniLibs` are intentionally ignored by Git.

For a different host/guest combination, override both `BUILD_HOST` and `BUILD_GUEST`, and enable the corresponding Android ABI in `qubevm/build.gradle`. Do not use an ARM64 APK on an x86_64 phone or vice versa.

KVM must be enabled consistently in both builds: native `USE_KVM=true` and Gradle `-PuseKvm=true`, only after verifying the target kernel and `/dev/kvm` permissions. The default `USE_KVM=false` / absent Gradle property produces a TCG-only backend and hides KVM in the UI.

## 3. Android APK

From the repository root:

```bash
./gradlew :qubevm:assembleDebug
./gradlew :qubevm:testDebugUnitTest
```

Debug APK: `qubevm/build/outputs/apk/debug/`. Release builds are unsigned until the distributor supplies a signing configuration; no test key is committed.

## 4. Device checks

On the Infinix:

```bash
adb shell getprop ro.product.cpu.abi
adb shell getprop ro.build.version.release
adb shell ls -l /dev/kvm
```

If `/dev/kvm` is absent or inaccessible, use TCG. A custom kernel with KVM is a separate, advanced project; installing SamDroid does not add KVM support.

## Verification performed in the development sandbox

- Python backend asset unit tests pass.
- The pinned source archive and all four UEFI asset hashes were verified.
- Android/native compilation was not run because this sandbox has no JDK, Android SDK, NDK, or prepared QEMU dependency tree. An APK is not included.
