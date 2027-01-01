#!/usr/bin/env python3
"""Fetch only the pinned QubeVM UEFI assets needed by the Android backend.

No archive member is executed and no path from the archive is extracted blindly.
The four output files are generic QEMU/UEFI firmware, not Samsung firmware.
"""
from __future__ import annotations

import argparse
import hashlib
import os
from pathlib import Path, PurePosixPath
import tarfile
import tempfile
import urllib.request

PINNED_COMMIT = "2470507510ef9cb33169e71cea9f7ff95894a584"
PINNED_ARCHIVE_SHA256 = "629e36c7c27adb4417e56ccb1b38fdc1d4d5024acedcc9fdf09f9349d75800fa"
ARCHIVE_URL = (
    "https://codeload.github.com/rhn-1k/QubeVM/tar.gz/" + PINNED_COMMIT
)
MAX_ARCHIVE_BYTES = 16 * 1024 * 1024
ASSET_SHA256 = {
    "QUBE_ARM_EFI.fd": "7d2e79177dc586230facac5c1f9a82366e2ee6e4a6e8188362e86c2be9d7c932",
    "QUBE_ARM_VARS.fd": "b3b855c5a80310168051164986855692d1bdb06e67619856177965cd87c6774f",
    "QUBE_x86_EFI.fd": "4887c87dc8822b0802eca4f74ab77410a197f7fd18955372545f51d60371ba8b",
    "QUBE_x86_VARS.fd": "5d2ac383371b408398accee7ec27c8c09ea5b74a0de0ceea6513388b15be5d1e",
}
ASSET_SUFFIX = "/qubevm/src/main/assets/roms/"


class AssetError(RuntimeError):
    pass


def sha256_file(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def download_archive(destination: Path, url: str = ARCHIVE_URL,
                     expected_sha256: str = PINNED_ARCHIVE_SHA256) -> Path:
    """Download to a temporary file and verify before returning it."""
    destination.parent.mkdir(parents=True, exist_ok=True)
    request = urllib.request.Request(url, headers={"User-Agent": "SamDroid-backend-fetch/0.1"})
    try:
        with urllib.request.urlopen(request, timeout=120) as response, destination.open("wb") as output:
            remaining = MAX_ARCHIVE_BYTES + 1
            while remaining > 0:
                chunk = response.read(min(1024 * 1024, remaining))
                if not chunk:
                    break
                output.write(chunk)
                remaining -= len(chunk)
            if remaining == 0:
                raise AssetError("backend source archive exceeds the safety size limit")
    except Exception as exc:
        destination.unlink(missing_ok=True)
        if isinstance(exc, AssetError):
            raise
        raise AssetError(f"could not download backend source: {exc}") from exc
    actual = sha256_file(destination)
    if actual != expected_sha256:
        destination.unlink(missing_ok=True)
        raise AssetError(f"archive SHA-256 mismatch: expected {expected_sha256}, got {actual}")
    return destination


def _member_asset_name(member: tarfile.TarInfo,
                       expected_assets: dict[str, str]) -> str | None:
    if not member.isfile():
        return None
    path = PurePosixPath(member.name)
    if path.is_absolute() or ".." in path.parts:
        return None
    name = path.name
    if name in expected_assets and member.name.endswith(ASSET_SUFFIX + name):
        return name
    return None


def extract_assets(archive: Path, destination: Path,
                   expected_assets: dict[str, str] | None = None) -> list[Path]:
    """Extract verified assets, returning their output paths.

    expected_assets is injectable for small offline tests; production uses the
    pinned hashes above. Existing files are replaced only after a complete
    verified temporary file has been written.
    """
    expected = ASSET_SHA256 if expected_assets is None else expected_assets
    destination.mkdir(parents=True, exist_ok=True)
    found: dict[str, Path] = {}
    temporary: list[Path] = []
    try:
        with tarfile.open(archive, "r:gz") as bundle:
            for member in bundle:
                name = _member_asset_name(member, expected)
                if name is None or name not in expected or name in found:
                    continue
                source = bundle.extractfile(member)
                if source is None:
                    continue
                fd, temp_name = tempfile.mkstemp(prefix=".backend-", dir=destination)
                temp = Path(temp_name)
                temporary.append(temp)
                digest = hashlib.sha256()
                with os.fdopen(fd, "wb") as output:
                    for chunk in iter(lambda: source.read(1024 * 1024), b""):
                        output.write(chunk)
                        digest.update(chunk)
                if digest.hexdigest() != expected[name]:
                    raise AssetError(f"asset SHA-256 mismatch for {name}")
                found[name] = temp
        missing = sorted(set(expected) - set(found))
        if missing:
            raise AssetError("archive is missing assets: " + ", ".join(missing))
        outputs = []
        for name in sorted(expected):
            temp = found[name]
            target = destination / name
            os.replace(temp, target)
            temporary.remove(temp)
            outputs.append(target)
        return outputs
    finally:
        for temp in temporary:
            temp.unlink(missing_ok=True)


def main() -> int:
    root = Path(__file__).resolve().parents[1]
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", type=Path,
                        help="use an existing pinned source archive instead of downloading")
    parser.add_argument("--output", type=Path,
                        default=root / "qubevm/src/main/assets/roms")
    args = parser.parse_args()
    archive = args.archive
    temporary_archive = None
    try:
        if archive is None:
            fd, temp_name = tempfile.mkstemp(prefix="samdroid-backend-", suffix=".tar.gz")
            os.close(fd)
            temporary_archive = Path(temp_name)
            archive = download_archive(temporary_archive)
        elif sha256_file(archive) != PINNED_ARCHIVE_SHA256:
            raise AssetError("the supplied archive is not the pinned backend archive")
        outputs = extract_assets(archive, args.output)
        for output in outputs:
            print(output)
        print("Generic QEMU/UEFI assets installed; Samsung firmware is not included.")
        return 0
    except (AssetError, OSError, tarfile.TarError) as exc:
        print(f"error: {exc}", file=os.sys.stderr)
        return 1
    finally:
        if temporary_archive is not None:
            temporary_archive.unlink(missing_ok=True)


if __name__ == "__main__":
    raise SystemExit(main())
