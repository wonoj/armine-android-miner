#!/usr/bin/env python3
"""Package exact source and local validation artifacts."""
import argparse
from contextlib import contextmanager
import gzip
import hashlib
import os
from pathlib import Path, PurePosixPath
import re
import shutil
import stat
import tarfile
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SOURCE = "armine-android-miner-v0.2.0-source.tar.gz"
ALLOWLIST = "scripts/release-source.txt"
FILES = {
    "app/build/outputs/apk/debug/app-debug.apk": "armine-v0.2.0-debug.apk",
    "app/build/outputs/apk/release/app-release-unsigned.apk": "armine-v0.2.0-release-unsigned.apk",
    "build/cli/armine-cli-android-arm64": "armine-v0.2.0-cli-android-arm64",
    "build/inventory/armine.cdx.json": "armine-v0.2.0.cdx.json",
}
SOURCE_SUFFIXES = {".cpp", ".h", ".S", ".kt", ".xml", ".gradle", ".lockfile", ".properties",
                   ".jar", ".md", ".txt", ".json", ".png", ".py", ".sh", ".yml", ".bat"}
SOURCE_NAMES = {".gitignore", "CMakeLists.txt", "LICENSE", "NOTICE", "gradlew"}
SOURCE_EXCLUSIONS = {".git", ".gradle", ".cxx", ".kotlin", "__pycache__", "build", "out"}


@contextmanager
def open_input(relative):
    path = PurePosixPath(relative)
    if (not re.fullmatch(r"[A-Za-z0-9_./-]+", relative)
            or path.as_posix() != relative or path.is_absolute() or ".." in path.parts):
        raise ValueError(f"Invalid input path: {relative}")
    directory = os.open(ROOT, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW)
    try:
        for part in path.parts[:-1]:
            child = os.open(part, os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW, dir_fd=directory)
            os.close(directory)
            directory = child
        descriptor = os.open(path.name, os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK, dir_fd=directory)
        with os.fdopen(descriptor, "rb") as content:
            info = os.fstat(content.fileno())
            if not stat.S_ISREG(info.st_mode) or info.st_nlink != 1:
                raise ValueError(f"Input must be a regular file with one link: {relative}")
            yield content, info
    finally:
        os.close(directory)


def source_members():
    with open_input(ALLOWLIST) as (content, _):
        files = content.read().decode("ascii").splitlines()
    if files != sorted(set(files)) or ALLOWLIST not in files:
        raise ValueError("Source manifest must be sorted, unique and include itself")
    for name in files:
        path = PurePosixPath(name)
        if (SOURCE_EXCLUSIONS.intersection(path.parts) or path.name == "local.properties"
                or any(part.startswith(".env") for part in path.parts)
                or (path.suffix not in SOURCE_SUFFIXES and path.name not in SOURCE_NAMES)):
            raise ValueError(f"Unexpected source member: {name}")
    return files


def source_archive(target):
    with target.open("wb") as raw, gzip.GzipFile(
        fileobj=raw, mode="wb", filename="", mtime=0
    ) as compressed, tarfile.open(fileobj=compressed, mode="w") as archive:
        for name in source_members():
            with open_input(name) as (content, info):
                item = tarfile.TarInfo(f"armine-android-miner/{name}")
                item.mode = 0o755 if info.st_mode & 0o111 else 0o644
                item.size = info.st_size
                archive.addfile(item, content)


def package(source_only):
    parent = ROOT / "out"
    out = parent / ("security-source" if source_only else "v0.2.0")
    for directory in (parent, out):
        if directory.is_symlink():
            raise ValueError(f"Unexpected output link: {directory.name}")
        directory.mkdir(exist_ok=True)

    with tempfile.TemporaryDirectory(dir=out) as temp:
        staging = Path(temp)
        source_archive(staging / SOURCE)
        if not source_only:
            for relative, name in FILES.items():
                with open_input(relative) as (content, info), (staging / name).open("wb") as target:
                    shutil.copyfileobj(content, target)
                    os.fchmod(target.fileno(), 0o755 if info.st_mode & 0o111 else 0o644)

        artifacts = sorted(staging.iterdir())
        lines = []
        for artifact in artifacts:
            with artifact.open("rb") as content:
                digest = hashlib.file_digest(content, "sha256").hexdigest()
            lines.append(f"{digest}  {artifact.name}")
        checksums = "\n".join(lines) + "\n"
        checksum_file = staging / "SHA256SUMS"
        checksum_file.write_text(checksums)
        for item in [*artifacts, checksum_file]:
            item.replace(out / item.name)
        print(checksums, end="")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source-only", action="store_true", help="stage source without using build outputs")
    package(parser.parse_args().source_only)
