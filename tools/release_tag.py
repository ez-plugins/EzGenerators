#!/usr/bin/env python3
"""Normalize a stable version or tag to its Git tag form."""
import sys
from release_notes import VERSION


def normalize_tag(value: str) -> str:
    version = value[1:] if value.startswith("v") else value
    if not VERSION.fullmatch(version):
        raise ValueError("Expected a stable version such as 1.0.2 or v1.0.2")
    return "v" + version


if __name__ == "__main__":
    try:
        if len(sys.argv) != 2:
            raise ValueError("Provide one stable version or tag")
        print(normalize_tag(sys.argv[1]))
    except ValueError as error:
        print(error, file=sys.stderr)
        sys.exit(1)
