# QEMU firmware assets

The large UEFI `.fd` files are intentionally not committed. Run
`python3 tools/fetch_backend_assets.py` from the repository root to fetch the
pinned QubeVM source assets, or build the native backend as described in
`docs/BUILD.md`.

These files are QEMU/UEFI firmware for a **generic virtual machine**. They are
not a Samsung Galaxy S7 bootloader and cannot make a Samsung TAR/MD5 package or
TWRP image bootable.
