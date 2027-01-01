# SamDroid

SamDroid — экспериментальное open-source приложение для запуска QEMU‑виртуальных машин на Android. Этот репозиторий содержит Android‑модуль, native‑аддоны QEMU и инструменты подготовки backend для ARM64.

> **Важно:** это не готовый эмулятор Samsung Galaxy S7. Стандартный QEMU не имеет машины Exynos 8890/Snapdragon 820 и драйверов Galaxy S7. Стоковая прошивка Samsung, TWRP для конкретной модели и кастомный ROM для настоящего телефона не станут рабочими в виртуальной машине только потому, что их подключить как диск. NFC, cellular‑модем и физические драйверы телефона также не передаются в гость.

## Что уже есть

- Android‑приложение `com.maximgamemaxim.samdroid`, Android 11+ (minSdk 30), reference target — ARM64, например Infinix Smart 10.
- QEMU backend на основе **QubeVM** (GPL‑3.0), pinned source commit `2470507510ef9cb33169e71cea9f7ff95894a584`.
- Виртуальный экран QGE или VNC, тач/клавиатура, виртуальные диски, AAudio в QGE и сеть SLIRP — при наличии совместимого guest‑образа и native backend.
- ARM64 native build по умолчанию: `aarch64-softmmu`; KVM по умолчанию выключен, потому что стоковый Android обычно не предоставляет `/dev/kvm` приложению.
- Новые ARM64 VM получают консервативный профиль: 1 vCPU, 1024 MB RAM, `usb-tablet`, user networking и virtual HDA audio.
- Экран **Compatibility / Совместимость** в главном меню.
- Защита от выбора Samsung TAR/MD5, installer ZIP и TWRP‑образов как диска ВМ. Это помощник по имени файла, а не гарантия совместимости или security boundary.
- Скрипт загрузки четырёх generic UEFI‑assets с проверкой SHA‑256. Крупные бинарники и test keystore не добавлены в Git.

## Что не реализовано

| Возможность | Статус |
| --- | --- |
| Экран, тач, клавиатура | Эмуляция есть в backend; зависит от guest OS |
| Звук | AAudio через QGE; зависит от собранного backend |
| Интернет | SLIRP user networking; не cellular LTE/5G |
| NFC | Не эмулируется; secure element и NFC‑контроллер не доступны гостю |
| Galaxy S7 / Exynos 8890 / Snapdragon 820 | Не эмулируется стандартным QEMU |
| Samsung stock firmware / model-specific TWRP | Не поддерживается; предназначены для реального устройства |
| KVM на стоковом Infinix | Обычно недоступен; нужен кастомный kernel и права на `/dev/kvm` |
| Максимальная производительность | Не обещается: TCG без KVM будет медленным |

## Сборка

Нужны Linux x86_64, JDK 17, Android SDK platform 37, Android NDK `30.0.16248370`, Meson/Ninja и зависимости native backend. Полный список и патчи находятся в [docs/QUBEVM-BUILD.md](docs/QUBEVM-BUILD.md); короткая инструкция — [docs/BUILD.md](docs/BUILD.md). Архитектура Java/JNI/QEMU описана в [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

```bash
# 1. Загрузить generic UEFI assets (их SHA-256 проверяются).
python3 tools/fetch_backend_assets.py

# 2. Поместить исходники QEMU/glib/libffi/pixman/libslirp/libepoxy/
#    virglrenderer/dxvk в qubevm/src/main/jni и применить upstream-патчи.
#    Это не входит в репозиторий из-за размера и сложной кросс-сборки.

# 3. Собрать native ARM64 backend.
cd qubevm/src/main/jni
NDK_ROOT=/path/to/android-ndk-r30 \
BUILD_HOST=arm64-v8a \
BUILD_GUEST=aarch64-softmmu \
USE_QEMU_VERSION=11.2.0 \
USE_KVM=false \
make qube
cd ../../../..

# 4. Собрать Android APK.
./gradlew :qubevm:assembleDebug
```

APK будет записан в `qubevm/build/outputs/apk/debug/`. Для release нужен собственный signing keystore; тестовый keystore upstream не включён.

Не запускайте native `make qube` без подготовки зависимостей: upstream makefile очищает и перезаписывает native output directories. Сначала прочитайте [docs/BUILD.md](docs/BUILD.md).

## Проверка на Infinix Smart 10

1. Соберите **ARM64** APK и установите его на телефон.
2. Проверьте ABI и наличие KVM:

   ```bash
   adb shell getprop ro.product.cpu.abi
   adb shell ls -l /dev/kvm
   ```

   Отсутствие `/dev/kvm` — нормальная причина использовать TCG, а не пытаться включить KVM насильно.
3. Создайте VM с совместимым generic ARM64 guest image:
   - Architecture: `aarch64`
   - Machine: `virt`
   - Display: `QGE`, VGA: `ramfb`
   - Mouse: `usb-tablet` для тача
   - Network: `User`
   - Начните с 1 vCPU и умеренного объёма RAM (например, 1024–2048 MB в зависимости от варианта телефона)
   - Audio: подходящий virtual HDA card из списка backend
4. Guest kernel/initrd/system image должны быть собраны именно для выбранной QEMU machine. Образ для реального Infinix или Samsung также не подойдёт автоматически.
5. Откройте **Compatibility** в главном меню, чтобы увидеть ABI, guest architecture и статус KVM.

## Образы и безопасность

- Не используйте Samsung TAR/MD5, TWRP или device-specific ZIP как виртуальный диск.
- `SamsungFirmwareGuard` проверяет только имя файла. Переименование не делает образ совместимым; всегда проверяйте architecture, machine, kernel и drivers.
- Не подключайте внешний VNC/QMP сервер к недоверенной сети: upstream settings позволяют это включить, но трафик не шифрован.
- Не включайте high priority/MTTCG на телефоне без проверенной стабильности: это может перегреть устройство.

## Лицензия и attribution

GPL‑3.0, см. [LICENSE](LICENSE). Backend содержит код QubeVM, Limbo PC Emulator и QEMU; см. [NOTICE.md](NOTICE.md) и [docs/qubevm](docs/qubevm). Samsung и Galaxy — торговые марки Samsung Electronics; проект не аффилирован с Samsung.

Тесты инструментов подготовки backend:

```bash
python3 -m unittest -v tools/test_fetch_backend_assets.py
```

Android unit tests для firmware guard:

```bash
./gradlew :qubevm:testDebugUnitTest
```
