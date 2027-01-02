#!/usr/bin/env python3
"""Validate static consistency of the Phase 0A extraction inventory.

This is a manifest/schema consistency gate only. Compiler-proven dependency
closure remains a Phase 0B extraction-trial requirement.
"""

from __future__ import annotations

import json
from pathlib import Path, PurePosixPath
import sys

ROOT = Path(__file__).resolve().parents[1]
INVENTORY = ROOT / "docs" / "architecture" / "phase-0a-extraction-inventory.json"
EXPECTED_REVISION = "9c6d6792349b01d370aadaa8419fcc357b3cbd4d"
LEGACY_ENTRY_ID = "legacy-android-root"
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
    LEGACY_ENTRY_ID,
    "workspace-cargo",
    "license-and-provenance",
}
REQUIRED_ENTRY_FIELDS = {
    "id",
    "source_path",
    "target_paths",
    "disposition",
    "rationale",
    "verification_gate",
    "condition",
}
REQUIRED_TARGET_MEMBERSHIP = {
    "app-dart": {"apps/economie/lib/"},
    "app-tests": {"apps/economie/test/widget_test.dart"},
    "android-scaffold": {"apps/economie/android/"},
    "rust-core": {"core/dutiva-core/src/economie.rs"},
    "rust-sqlcipher": {"core/dutiva-sqlcipher/"},
    "rust-types": {"core/dutiva-types/"},
    "rust-bridge": {"packages/dutiva_bridge/rust/"},
    "dart-bridge": {"packages/dutiva_bridge/lib/src/rust_economie/"},
    "bridge-generator": {"tool/gen_economie_bridge.sh"},
    "package-web": {"packages/dutiva_web/"},
    LEGACY_ENTRY_ID: {"app/"},
    "workspace-cargo": {"Cargo.toml", "Cargo.lock"},
}
AMBIGUOUS_MARKERS = (
    " or ",
    " and ",
    "same relative",
    "equivalent",
    "deferred target",
    "nowhere",
    "<",
    ">",
    "*",
    "?",
    "etc",
)
ALLOWED_ROOT_FILES = {"Cargo.toml", "Cargo.lock", "pubspec.yaml", "pubspec.lock"}
ALLOWED_TOP_LEVEL = {"apps", "core", "packages", "tool", "docs", "licenses"}


def fail(message: str) -> None:
    print(f"FAIL: extraction inventory: {message}", file=sys.stderr)
    sys.exit(1)


def validate_target_path(raw: str, entry_id: str) -> str:
    if not isinstance(raw, str) or not raw.strip():
        fail(f"entry {entry_id} has an empty target path")
    lowered = raw.lower()
    for marker in AMBIGUOUS_MARKERS:
        if marker in lowered:
            fail(f"entry {entry_id} target path {raw!r} is ambiguous or non-concrete")
    if raw.startswith(("/", "~")) or "\\" in raw or "//" in raw:
        fail(f"entry {entry_id} target path {raw!r} is not a normalized repository-relative path")
    parts = PurePosixPath(raw).parts
    if not parts or any(part in ("", ".", "..") for part in parts):
        fail(f"entry {entry_id} target path {raw!r} escapes or is not repository-relative")
    normalized = "/".join(parts) + ("/" if raw.endswith("/") and not raw.endswith("//") else "")
    if raw != normalized:
        fail(f"entry {entry_id} target path {raw!r} is not normalized")
    return raw


def main() -> None:
    try:
        data = json.loads(INVENTORY.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        fail(f"cannot parse {INVENTORY}: {error}")

    if data.get("schema_version") != 2:
        fail("schema_version must be 2")
    if "compiler-proven" not in data.get("validation_scope", "") or "Phase 0B" not in data.get("validation_scope", ""):
        fail("validation scope must distinguish static consistency from Phase 0B compiler-proven closure")
    if data.get("source", {}).get("revision") != EXPECTED_REVISION:
        fail("source revision does not match pinned PR #21 tip")
    layout = data.get("target_layout", {})
    if "apps/economie/" not in layout.get("authoritative_default", ""):
        fail("authoritative default layout must preserve upstream apps/economie/ paths")
    if "app/" not in layout.get("legacy_android", "") or "separate founder approval" not in layout.get("legacy_android", ""):
        fail("legacy root app/ and optional later move must be explicit")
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
    target_owner: dict[str, str] = {}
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
        for field in sorted(REQUIRED_ENTRY_FIELDS - {"target_paths"}):
            if not isinstance(entry[field], str) or not entry[field].strip():
                fail(f"entry {entry_id} has empty {field}")
        targets = entry["target_paths"]
        if not isinstance(targets, list) or any(not isinstance(item, str) for item in targets):
            fail(f"entry {entry_id} target_paths must be a list of strings")
        if not targets and "excluded" not in entry["condition"] and "nowhere" not in entry["disposition"]:
            fail(f"entry {entry_id} has no targets without an explicit exclusion condition")
        for raw in targets:
            target = validate_target_path(raw, entry_id)
            if target in target_owner:
                fail(f"target path {target} is duplicated by {target_owner[target]} and {entry_id}")
            target_owner[target] = entry_id
            if target == "app" or (target.startswith("app/") and target != "app/"):
                fail(f"entry {entry_id} target {target} collides with legacy root app/")
            if target == "app/" and entry_id != LEGACY_ENTRY_ID:
                fail(f"entry {entry_id} occupies legacy root app/")
            if target.startswith(("app/lib/", "app/test/", "app/android/", "app/web/")):
                fail(f"entry {entry_id} uses forbidden legacy root app target {target}")
            first = PurePosixPath(target).parts[0]
            if target not in ALLOWED_ROOT_FILES and first not in ALLOWED_TOP_LEVEL and target != "app/":
                fail(f"entry {entry_id} target {target} is outside the authoritative layout roots")

    target_items = sorted(target_owner.items())
    for first_target, first_owner in target_items:
        for second_target, second_owner in target_items:
            if first_target == second_target or not first_target.endswith("/"):
                continue
            if second_target.startswith(first_target):
                fail(
                    f"target path {second_target} from {second_owner} is nested inside "
                    f"{first_target} from {first_owner}"
                )

    missing_ids = sorted(REQUIRED_IDS - ids)
    if missing_ids:
        fail(f"missing required entries: {', '.join(missing_ids)}")

    by_id = {entry["id"]: entry for entry in entries}
    for entry_id, required_targets in REQUIRED_TARGET_MEMBERSHIP.items():
        actual = set(by_id[entry_id]["target_paths"])
        missing = sorted(required_targets - actual)
        if missing:
            fail(f"entry {entry_id} missing authoritative targets: {', '.join(missing)}")
    if by_id["rust-omit-speech-jxl"]["target_paths"]:
        fail("excluded speech/JXL inventory entry must have empty target_paths")

    text = json.dumps(data)
    for required_text in ("dutiva-types", "dutiva-speech", "dutiva-jxl", "dutiva_web", "Lora-OFL.txt"):
        if required_text not in text:
            fail(f"missing required closure fact {required_text}")

    print(f"PASS: extraction inventory: {len(entries)} entries, revision {EXPECTED_REVISION[:12]}")


if __name__ == "__main__":
    main()
