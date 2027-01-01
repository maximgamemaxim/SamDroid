#!/usr/bin/env python3
import hashlib
import io
from pathlib import Path
import tarfile
import tempfile
import unittest
import sys

sys.path.insert(0, str(Path(__file__).resolve().parent))
import fetch_backend_assets as backend


class BackendAssetsTest(unittest.TestCase):
    def make_archive(self, directory: Path, payloads: dict[str, bytes]) -> Path:
        archive = directory / "fixture.tar.gz"
        with tarfile.open(archive, "w:gz") as bundle:
            for name, payload in payloads.items():
                info = tarfile.TarInfo("QubeVM-test/qubevm/src/main/assets/roms/" + name)
                info.size = len(payload)
                bundle.addfile(info, io.BytesIO(payload))
        return archive

    def test_extracts_only_verified_assets(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            payloads = {name: (name + " payload").encode() for name in backend.ASSET_SHA256}
            archive = self.make_archive(root, payloads)
            hashes = {name: hashlib.sha256(data).hexdigest() for name, data in payloads.items()}
            output = backend.extract_assets(archive, root / "out", hashes)
            self.assertEqual(4, len(output))
            for name, data in payloads.items():
                self.assertEqual(data, (root / "out" / name).read_bytes())

    def test_rejects_hash_mismatch_without_replacing_output(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            name = next(iter(backend.ASSET_SHA256))
            archive = self.make_archive(root, {name: b"bad"})
            hashes = {name: hashlib.sha256(b"good").hexdigest()}
            target = root / "out" / name
            target.parent.mkdir()
            target.write_bytes(b"original")
            with self.assertRaises(backend.AssetError):
                backend.extract_assets(archive, target.parent, hashes)
            self.assertEqual(b"original", target.read_bytes())

    def test_rejects_missing_assets(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            archive = self.make_archive(root, {})
            with self.assertRaises(backend.AssetError):
                backend.extract_assets(archive, root / "out", {"QUBE_ARM_EFI.fd": "00"})


if __name__ == "__main__":
    unittest.main()
