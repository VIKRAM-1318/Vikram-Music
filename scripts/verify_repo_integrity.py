"""Verify Vikram-Music repository integrity: XML resources, JSON manifests, module layout, and secrets hygiene."""

from __future__ import annotations

import json
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

EXPECTED_MODULES = [
    "app",
    "innertube",
    "paxsenixlyrics",
    "kugou",
    "betterlyrics",
    "lrclib",
    "simpmusic",
    "youlyplus",
    "shazamkit",
    "artistvideo",
    "canvas",
    "echomusiccanvas",
    "applecanvas",
    "unison",
    "core",
    "lyrics",
    "playback",
    "usbaudio",
    "metadata",
    "dsp-core",
    "audio-dsp",
    "domain",
]

SECRET_PATTERNS = [
    ("GITHUB_PAT", re.compile(r"\bgh[pousr]_[A-Za-z0-9_]{20,}\b")),
    ("AWS_ACCESS_KEY", re.compile(r"\bAKIA[0-9A-Z]{16}\b")),
    ("PRIVATE_KEY", re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----")),
]


def main() -> int:
    missing_modules = [m for m in EXPECTED_MODULES if not (ROOT / m).is_dir()]
    if missing_modules:
        print(f"ERROR: Missing Gradle modules: {missing_modules}", file=sys.stderr)
        return 1

    xml_count = 0
    json_count = 0
    errors: list[str] = []

    for path in ROOT.rglob("*"):
        if ".git" in path.parts or not path.is_file():
            continue
        ext = path.suffix.lower()
        if ext not in {".xml", ".json", ".kt", ".kts", ".properties"}:
            continue
        text = path.read_text(encoding="utf-8", errors="replace")
        rel = path.relative_to(ROOT).as_posix()

        for label, pat in SECRET_PATTERNS:
            if pat.search(text):
                errors.append(f"Secret pattern {label} matched in {rel}")

        if ext == ".xml":
            try:
                ET.fromstring(text)
                xml_count += 1
            except ET.ParseError as exc:
                errors.append(f"Invalid XML in {rel}: {exc}")
        elif ext == ".json":
            try:
                json.loads(text)
                json_count += 1
            except json.JSONDecodeError as exc:
                errors.append(f"Invalid JSON in {rel}: {exc}")

    if errors:
        for err in errors:
            print(f"ERROR: {err}", file=sys.stderr)
        return 1

    print(
        f"OK: modules={len(EXPECTED_MODULES)} xml_valid={xml_count} json_valid={json_count} secret_hits=0"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
