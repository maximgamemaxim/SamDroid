# SamDroid

SamDroid — экспериментальный open-source проект для запуска QEMU‑виртуальных машин на Android. В репозитории находятся Android‑интерфейс, native‑аддоны и инструменты подготовки backend.

> **Статус:** текущая версия — тестовая ARM64‑сборка. Это не готовый эмулятор конкретного физического телефона.

## Что реализовано

- Android‑интерфейс для ARM64‑устройств, Android 11+ (`minSdk 30`).
- Backend на основе QubeVM/QEMU с pinned source commit.
- Виртуальный экран QGE или VNC, тач и клавиатура, виртуальные диски и user networking — при наличии совместимого guest‑образа и native backend.
- Консервативный профиль новых ARM64 VM: 1 vCPU, 1024 MB RAM, `usb-tablet`, user networking и virtual HDA audio.
- Экран совместимости и проверка доступности KVM.
- Помощник, блокирующий вероятные firmware/TWRP‑образы при выборе диска VM. Это проверка по имени файла, а не security boundary.
- Скрипт загрузки generic UEFI‑assets с проверкой SHA‑256.

## Ограничения

| Возможность | Статус |
| --- | --- |
| Аудио, видео и тач | Интерфейсы backend есть; результат зависит от guest OS и драйверов |
| Камера | Не реализована в текущем backend |
| Cellular, NFC и физические датчики | Не эмулируются |
| Firmware, TWRP и ROM конкретного телефона | Не загружаются как готовый bootable VM только потому, что их подключили как диск |
| KVM | Включается только при поддержке устройства, ядра и прав доступа |
| Производительность | Не измерена; TCG без KVM может быть медленным |

Для эмуляции конкретного телефона нужны отдельные machine model, kernel, драйверы и guest image. Стандартный QEMU не предоставляет их автоматически.

## Тестовый релиз

[Скачать ARM64 test build](https://github.com/maximgamemaxim/SamDroid/releases/tag/v0.1.0-debug)

Это debug-signed pre-release только для ARM64. Сборка прошла CI и проверку подписи, но не проверялась на реальном устройстве или эмуляторе.

## Сборка

### CI

Workflow [`.github/workflows/build.yml`](.github/workflows/build.yml) скачивает pinned ARM64 backend, проверяет его SHA-256, собирает debug APK и запускает unit tests. Artifact: `samdroid-arm64-test`.

### Локальная сборка

Для Android-сборки нужны JDK 17 и Android SDK platform 37. Для пересборки native backend дополнительно нужны Android NDK, Meson/Ninja, компилятор и зависимости QEMU/glib/libffi/pixman/libslirp/libepoxy/virglrenderer/dxvk. Их исходники не включены в репозиторий.

```bash
# Загрузить generic UEFI assets с проверкой хешей.
python3 tools/fetch_backend_assets.py

# Собрать Android module и запустить unit tests.
./gradlew :qubevm:assembleDebug :qubevm:testDebugUnitTest
```

Без собранного или скачанного native backend APK можно собрать, но виртуальная машина не будет работать. Подробности — в [docs/BUILD.md](docs/BUILD.md) и [docs/QUBEVM-BUILD.md](docs/QUBEVM-BUILD.md).

## Безопасность

- Не подключайте firmware, TWRP или device-specific ZIP как виртуальный диск.
- Не включайте высокий приоритет/MTTCG без проверки стабильности: это может нагревать устройство.
- Не открывайте внешний VNC/QMP в недоверенной сети: upstream-настройки не шифруют трафик.

## Тесты

```bash
python3 -m unittest -v tools/test_fetch_backend_assets.py
./gradlew :qubevm:testDebugUnitTest
```

## Лицензия и attribution

GPL‑3.0; см. [LICENSE](LICENSE). Backend содержит код QubeVM, Limbo PC Emulator и QEMU; см. [NOTICE.md](NOTICE.md) и [docs/qubevm](docs/qubevm).
