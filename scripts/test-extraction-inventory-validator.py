#!/usr/bin/env python3
"""Committed regression tests for the extraction-inventory consistency gate."""

from __future__ import annotations

import contextlib
import importlib.util
import io
import json
from pathlib import Path
import tempfile
import unittest

REPO = Path(__file__).resolve().parents[1]
CHECKER_PATH = REPO / "scripts" / "check-extraction-inventory.py"
INVENTORY_PATH = REPO / "docs" / "architecture" / "phase-0a-extraction-inventory.json"

spec = importlib.util.spec_from_file_location("check_extraction_inventory", CHECKER_PATH)
checker = importlib.util.module_from_spec(spec)
assert spec.loader is not None
spec.loader.exec_module(checker)


class ExtractionInventoryValidatorTest(unittest.TestCase):
    def run_checker(self, mutate=None) -> tuple[int, str]:
        data = json.loads(INVENTORY_PATH.read_text(encoding="utf-8"))
        if mutate:
            mutate(data)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "inventory.json"
            path.write_text(json.dumps(data), encoding="utf-8")
            old_inventory = checker.INVENTORY
            checker.INVENTORY = path
            stdout = io.StringIO()
            stderr = io.StringIO()
            try:
                with contextlib.redirect_stdout(stdout), contextlib.redirect_stderr(stderr):
                    try:
                        checker.main()
                        code = 0
                    except SystemExit as error:
                        code = int(error.code or 0)
            finally:
                checker.INVENTORY = old_inventory
        return code, stdout.getvalue() + stderr.getvalue()

    def assert_rejected(self, mutate, needle: str) -> None:
        code, output = self.run_checker(mutate)
        self.assertNotEqual(code, 0, output)
        self.assertIn(needle, output)

    def test_current_inventory_passes(self) -> None:
        code, output = self.run_checker()
        self.assertEqual(code, 0, output)
        self.assertIn("PASS: extraction inventory: 29 entries", output)

    def test_parent_escape_target_is_rejected(self) -> None:
        def mutate(data):
            data["entries"][0]["target_paths"] = ["../escape"]
        self.assert_rejected(mutate, "escapes or is not repository-relative")

    def test_ambiguous_alternative_target_is_rejected(self) -> None:
        def mutate(data):
            data["entries"][0]["target_paths"] = ["apps/economie/lib/ or deferred target directory"]
        self.assert_rejected(mutate, "ambiguous or non-concrete")

    def test_duplicate_target_is_rejected(self) -> None:
        def mutate(data):
            data["entries"][1]["target_paths"] = ["apps/economie/lib/"]
        self.assert_rejected(mutate, "duplicated by")

    def test_nested_target_collision_is_rejected(self) -> None:
        def mutate(data):
            data["entries"][1]["target_paths"] = ["apps/economie/lib/generated/"]
        self.assert_rejected(mutate, "is nested inside")

    def test_modern_legacy_app_collision_is_rejected(self) -> None:
        def mutate(data):
            data["entries"][0]["target_paths"] = ["app/lib/"]
        self.assert_rejected(mutate, "collides with legacy root app/")


if __name__ == "__main__":
    unittest.main()
