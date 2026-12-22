"""Publish the APK's actual Gradle version and checksum for the hosted and GitHub releases."""

import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path


ROOT = Path(__file__).resolve().parent.parent
CHANGES = "androidApp/src/main/assets/changes.txt"
# The app reads a manifest of at most 64 KiB; so many lines of this length, listed twice, stay below it.
MAX_CHANGES = 100
MAX_CHANGE_LENGTH = 200


def read_changes(text: str) -> list:
    """The newest changes with their dates, newest first. The file has the newest date first, but under a date the oldest."""
    days = []
    for line in map(str.strip, text.splitlines()):
        if line.startswith("- "):
            days[-1][1].append(line[2:].strip()[:MAX_CHANGE_LENGTH])
        elif line:
            days.append((line, []))
    return [(date, line) for date, lines in days for line in reversed(lines)][:MAX_CHANGES]


def build_number(version: str) -> int:
    return int(version.rpartition(".")[2] or 0)


def git(*arguments: str) -> subprocess.CompletedProcess:
    return subprocess.run(["git", "-C", str(ROOT), *arguments], capture_output=True, text=True, encoding="utf-8")


def published_lists() -> list:
    """The version of each release that had a list of changes, and its list, oldest first."""
    versions = re.findall(r"^v(\d+\.\d+\.\d+)$", git("tag").stdout, re.MULTILINE)
    if not versions:
        raise ValueError("The release tags are missing; get them with: git fetch --tags")
    lists = [(version, git("show", f"v{version}:{CHANGES}")) for version in sorted(versions, key=build_number)]
    return [(version, shown.stdout) for version, shown in lists if shown.returncode == 0]


def group_by_release(text: str, version: str, published: list) -> list:
    """The changes by the release that first had them, newest first; those that none had yet come with this version."""
    first_in = {}
    for name, listed in published:
        for _, line in read_changes(listed):
            first_in.setdefault(line, name)
    # The first list also had the changes of the releases before it, so those are only known by their date.
    start = published[0][0] if published else None
    releases = {}
    for date, line in read_changes(text):
        name = first_in.get(line, version)
        if name == start:
            name = ""
        release = releases.setdefault(name or date, {"version": name, "date": date, "changes": []})
        release["changes"].append(line)
    return sorted(releases.values(), key=lambda release: build_number(release["version"]), reverse=True)


def build_manifest(metadata_path: Path, apk_path: Path, commit: str) -> dict:
    metadata = json.loads(metadata_path.read_text(encoding="utf-8"))
    elements = metadata["elements"]
    if len(elements) != 1:
        raise ValueError("The updater needs exactly one universal APK")
    element = elements[0]
    if metadata["applicationId"] != "com.notebookplush":
        raise ValueError("Only the regular release package may be published")
    if not re.fullmatch(r"[0-9a-fA-F]{40}", commit):
        raise ValueError("A full commit SHA is required")
    if not 0 < apk_path.stat().st_size <= 200 * 1024 * 1024:
        raise ValueError("APK size is outside the updater's accepted range")
    if not 0 < element["versionCode"] <= 2_100_000_000:
        raise ValueError("APK versionCode is invalid")
    original = metadata_path.parent / element["outputFile"]
    with original.open("rb") as stream:
        original_digest = hashlib.file_digest(stream, "sha256").hexdigest()
    with apk_path.open("rb") as stream:
        digest = hashlib.file_digest(stream, "sha256").hexdigest()
    if digest != original_digest:
        raise ValueError("Published APK differs from the Gradle output")
    releases = group_by_release((ROOT / CHANGES).read_text(encoding="utf-8"), element["versionName"], published_lists())
    return {
        "schema": 1,
        "applicationId": metadata["applicationId"],
        "versionCode": element["versionCode"],
        "versionName": element["versionName"],
        "sha256": digest,
        "size": apk_path.stat().st_size,
        "commit": commit.lower(),
        "releases": releases,
        # For the versions of the app that do not know releases yet.
        "changes": [line for release in releases for line in release["changes"]],
    }


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--metadata", type=Path, required=True)
    parser.add_argument("--apk", type=Path, required=True)
    parser.add_argument("--commit", required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    args.output.write_text(
        json.dumps(build_manifest(args.metadata, args.apk, args.commit), indent=2) + "\n",
        encoding="utf-8",
    )
