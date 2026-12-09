import importlib.util
from pathlib import Path
import tarfile
import tempfile
import unittest

spec = importlib.util.spec_from_file_location(
    "armine_packager", Path(__file__).resolve().parents[1] / "scripts/package-local.py"
)
packager = importlib.util.module_from_spec(spec)
spec.loader.exec_module(packager)


class PackagingTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.addCleanup(setattr, packager, "ROOT", packager.ROOT)
        packager.ROOT = self.root
        (self.root / "scripts").mkdir()
        (self.root / "approved.txt").write_text("source fixture")
        self.archive_path = self.root / "source.tar.gz"
        self.allow("approved.txt", packager.ALLOWLIST)

    def allow(self, *paths):
        (self.root / packager.ALLOWLIST).write_text("\n".join(sorted(paths)) + "\n")

    def test_only_explicit_members_and_deterministic_archive(self):
        (self.root / "unreviewed.txt").write_text("excluded fixture")
        packager.source_archive(self.archive_path)
        first = self.archive_path.read_bytes()
        with tarfile.open(self.archive_path) as archive:
            self.assertEqual(archive.getnames(), [
                "armine-android-miner/approved.txt", "armine-android-miner/scripts/release-source.txt"
            ])
            self.assertTrue(all(member.isfile() for member in archive))
        packager.source_archive(self.archive_path)
        self.assertEqual(first, self.archive_path.read_bytes())

    def test_rejects_hard_link(self):
        (self.root / "copy.txt").hardlink_to(self.root / "approved.txt")
        with self.assertRaisesRegex(ValueError, "one link"):
            packager.source_archive(self.archive_path)

    def test_rejects_file_and_directory_symlinks(self):
        for name, target in (("link.txt", "approved.txt"), ("dir/approved.txt", ".")):
            link = self.root / name.split("/")[0]
            link.symlink_to(target)
            self.allow(name, packager.ALLOWLIST)
            with self.assertRaises(OSError):
                packager.source_archive(self.archive_path)
            link.unlink()

    def test_rejects_traversal_and_key_extensions(self):
        for name in ("../approved.txt", "/approved.txt", "private.p12", "app/.env.local"):
            with self.subTest(name=name):
                self.allow(name, packager.ALLOWLIST)
                with self.assertRaises(ValueError):
                    packager.source_archive(self.archive_path)
