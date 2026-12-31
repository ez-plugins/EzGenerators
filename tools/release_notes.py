#!/usr/bin/env python3
"""Extract a single Keep a Changelog section for a stable release."""
import argparse
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

VERSION = re.compile(r"(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)")
HEADER = re.compile(r"^## \[([^\]]+)\](?:\s.*)?$")


def extract_notes(changelog: str, version: str) -> str:
    if not VERSION.fullmatch(version):
        raise ValueError(f"Invalid stable version: {version}")
    sections = []
    current = None
    for line in changelog.splitlines():
        if line.startswith("## "):
            if current is not None:
                sections.append("\n".join(current).strip())
                current = None
            match = HEADER.fullmatch(line)
            if match and match.group(1) == version:
                current = []
        elif current is not None:
            current.append(line)
    if current is not None:
        sections.append("\n".join(current).strip())
    if len(sections) != 1:
        raise ValueError(f"Expected exactly one changelog section for {version}, found {len(sections)}")
    notes = sections[0].strip()
    if not notes or notes == "---":
        raise ValueError(f"Changelog section for {version} is empty")
    return notes + "\n"


def pom_version(path: Path) -> str:
    root = ET.parse(path).getroot()
    namespace = {"m": "http://maven.apache.org/POM/4.0.0"}
    version = root.findtext("m:version", namespaces=namespace)
    if not version:
        raise ValueError("Project version missing from pom.xml")
    return version.strip()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("version")
    parser.add_argument("--changelog", type=Path, default=Path("CHANGELOG.md"))
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--check-pom", action="store_true")
    args = parser.parse_args()
    try:
        if args.check_pom and pom_version(Path("pom.xml")) != args.version:
            raise ValueError("Release tag version must match the project version in pom.xml")
        notes = extract_notes(args.changelog.read_text(encoding="utf-8"), args.version)
        args.output.write_text(notes, encoding="utf-8")
    except (OSError, ValueError, ET.ParseError) as error:
        print(error, file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
