#!/usr/bin/env python3
"""Validate the machine-readable Phase 0A extraction inventory."""

from __future__ import annotations

import json
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
INVENTORY = ROOT / "docs" / "architecture" / "phase-0a-extraction-inventory.json"
EXPECTED_REVISION = "9c6d6792349b01d370aadaa8419fcc357b3cbd4d"
REQUIRED_IDS = {
    "app-dart",
    "app-tests",
    "android-scaffold",
    "web-shell",
    "rust-core",
    "rust-sqlcipher",
    "rust-types",
    "rust-omit-speech-jxl",
    "rust-bridge",
    "dart-bridge",
    "bridge-plugin-platform",
    "bridge-generator",
    "package-access",
    "package-design",
    "design-assets",
    "design-token-generator",
    "package-l10n",
    "package-vault-files",
    "package-web",
    "workspace-cargo",
    "license-and-provenance",
}
REQUIRED_ENTRY_FIELDS = {
    "id",
    "source_path",
    "target_path",
    "disposition",
    "rationale",
    "verification_gate",
}


def fail(message: str) -> None:
    print(f"FAIL: extraction inventory: {message}", file=sys.stderr)
    sys.exit(1)


def main() -> None:
    try:
        data = json.loads(INVENTORY.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        fail(f"cannot parse {INVENTORY}: {error}")

    if data.get("schema_version") != 1:
        fail("schema_version must be 1")
    if data.get("source", {}).get("revision") != EXPECTED_REVISION:
        fail("source revision does not match pinned PR #21 tip")
    if not data.get("reproducible_analysis", {}).get("cargo_commands"):
        fail("missing reproducible cargo analysis commands")
    if not data.get("reproducible_analysis", {}).get("dart_commands"):
        fail("missing reproducible Dart pub analysis commands")
    if not data.get("rust_feature_edges"):
        fail("missing Rust feature edges")
    if not data.get("dart_dependency_edges"):
        fail("missing Dart dependency edges")

    entries = data.get("entries")
    if not isinstance(entries, list) or not entries:
        fail("entries must be a non-empty list")
    ids = set()
    for index, entry in enumerate(entries, start=1):
        if not isinstance(entry, dict):
            fail(f"entry {index} is not an object")
        missing = REQUIRED_ENTRY_FIELDS - set(entry)
        if missing:
            fail(f"entry {index} missing fields: {', '.join(sorted(missing))}")
        entry_id = entry["id"]
        if entry_id in ids:
            fail(f"duplicate entry id {entry_id}")
        ids.add(entry_id)
        for field in sorted(REQUIRED_ENTRY_FIELDS):
            if not isinstance(entry[field], str) or not entry[field].strip():
                fail(f"entry {entry_id} has empty {field}")
    missing_ids = sorted(REQUIRED_IDS - ids)
    if missing_ids:
        fail(f"missing required entries: {', '.join(missing_ids)}")

    text = json.dumps(data)
    for required_text in ("dutiva-types", "dutiva-speech", "dutiva-jxl", "dutiva_web", "Lora-OFL.txt"):
        if required_text not in text:
            fail(f"missing required closure fact {required_text}")

    print(f"PASS: extraction inventory: {len(entries)} entries, revision {EXPECTED_REVISION[:12]}")


if __name__ == "__main__":
    main()
