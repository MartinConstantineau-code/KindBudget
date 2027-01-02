#!/usr/bin/env python3
"""Committed regression tests for the JUnit connected-test result gate."""

from __future__ import annotations

import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest

REPO = Path(__file__).resolve().parents[1]
VERIFIER = REPO / "scripts" / "check-connected-test-results.py"
WRAPPER = REPO / "scripts" / "test-connected.sh"
SHARED_RUNNER = REPO / "scripts" / "run-shared-repository-gradle.sh"


def suite_xml(
    tests: int = 1,
    failures: int = 0,
    errors: int = 0,
    skipped: int = 0,
    cases: str = '<testcase classname="com.example.ExampleInstrumentedTest" name="passes"/>',
    root: str = "testsuite",
) -> str:
    attrs = f'tests="{tests}" failures="{failures}" errors="{errors}" skipped="{skipped}"'
    if root == "testsuite":
        return f'<testsuite name="com.example.ExampleInstrumentedTest" {attrs}>{cases}</testsuite>'
    return (
        f'<testsuites {attrs}>'
        f'<testsuite name="com.example.ExampleInstrumentedTest" {attrs}>{cases}</testsuite>'
        "</testsuites>"
    )


class VerifierRegressionTest(unittest.TestCase):
    def run_verifier(self, xml: str, *extra: str) -> subprocess.CompletedProcess[str]:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "results"
            root.mkdir()
            (root / "TEST-device.xml").write_text(xml, encoding="utf-8")
            return subprocess.run(
                [
                    sys.executable,
                    str(VERIFIER),
                    "--results-root",
                    str(root),
                    "--label",
                    "synthetic",
                    *extra,
                ],
                text=True,
                capture_output=True,
                check=False,
            )

    def run_verifier_with_files(self, files: dict[str, str], *extra: str) -> subprocess.CompletedProcess[str]:
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "results"
            root.mkdir()
            for name, xml in files.items():
                target = root / name
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_text(xml, encoding="utf-8")
            return subprocess.run(
                [
                    sys.executable,
                    str(VERIFIER),
                    "--results-root",
                    str(root),
                    "--label",
                    "synthetic",
                    *extra,
                ],
                text=True,
                capture_output=True,
                check=False,
            )

    def assert_fails(self, xml: str, needle: str) -> None:
        result = self.run_verifier(xml)
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn(needle, output)

    def test_valid_single_case_passes(self) -> None:
        result = self.run_verifier(suite_xml())
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("1 cases, 1 executed, 1 passed", result.stdout)

    def test_all_skipped_fails_closed(self) -> None:
        xml = suite_xml(
            tests=2,
            skipped=2,
            cases=(
                '<testcase classname="com.example.ExampleInstrumentedTest" name="a"><skipped/></testcase>'
                '<testcase classname="com.example.ExampleInstrumentedTest" name="b"><skipped/></testcase>'
            ),
        )
        self.assert_fails(xml, "only 0 executed cases")

    def test_declared_tests_without_case_evidence_fails(self) -> None:
        self.assert_fails(suite_xml(tests=4, cases=""), "has no testcase elements")

    def test_failure_tag_with_zero_declared_failures_fails_as_inconsistent(self) -> None:
        xml = suite_xml(
            cases='<testcase classname="com.example.ExampleInstrumentedTest" name="fails"><failure/></testcase>'
        )
        self.assert_fails(xml, "declares failures=0")

    def test_failure_tag_with_consistent_count_fails(self) -> None:
        xml = suite_xml(
            failures=1,
            cases='<testcase classname="com.example.ExampleInstrumentedTest" name="fails"><failure/></testcase>',
        )
        self.assert_fails(xml, "1 failed")

    def test_nested_suite_structure_fails(self) -> None:
        xml = (
            '<testsuites tests="1" failures="0" errors="0" skipped="0">'
            '<testsuite name="outer" tests="1" failures="0" errors="0" skipped="0">'
            '<testsuite name="inner" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.ExampleInstrumentedTest" name="same"/>'
            "</testsuite></testsuite></testsuites>"
        )
        self.assert_fails(xml, "nested testsuite structure")

    def test_malformed_xml_fails(self) -> None:
        self.assert_fails("<testsuite>", "malformed XML")

    def test_empty_testsuites_fails(self) -> None:
        self.assert_fails('<testsuites tests="0" failures="0" errors="0" skipped="0"/>', "empty testsuites")

    def test_real_agp_aggregate_shape_passes(self) -> None:
        xml = (
            '<testsuites tests="2" failures="0" errors="0" skipped="0">'
            '<testsuite name="com.example.ExampleInstrumentedTest" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.ExampleInstrumentedTest" name="useAppContext"/>'
            "</testsuite>"
            '<testsuite name="com.example.data.sync.LocalFilesystemSyncTransportInstrumentedTest" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.data.sync.LocalFilesystemSyncTransportInstrumentedTest" name="writeIfAbsentIsAtomicEnoughForAndroidApplicationStorage"/>'
            "</testsuite></testsuites>"
        )
        result = self.run_verifier(xml)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertIn("2 cases, 2 executed, 2 passed", result.stdout)

    def test_aggregate_count_inconsistency_fails(self) -> None:
        xml = (
            '<testsuites tests="2" failures="0" errors="0" skipped="0">'
            '<testsuite name="com.example.ExampleInstrumentedTest" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.ExampleInstrumentedTest" name="useAppContext"/>'
            "</testsuite></testsuites>"
        )
        self.assert_fails(xml, "aggregate @tests=2")

    def test_required_class_coverage_is_enforced(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            expectations = Path(directory) / "expectations.json"
            expectations.write_text(
                '{"require_exact_classes": true, "required_classes": {"com.example.MissingTest": 1}}',
                encoding="utf-8",
            )
            result = self.run_verifier(suite_xml(), "--expectations", str(expectations))
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("missing required test classes", output)

    def test_unexpected_class_is_rejected_when_exact_coverage_is_required(self) -> None:
        xml = (
            '<testsuites tests="2" failures="0" errors="0" skipped="0">'
            '<testsuite name="com.example.ExampleInstrumentedTest" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.ExampleInstrumentedTest" name="passes"/>'
            "</testsuite>"
            '<testsuite name="com.example.UnexpectedTest" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.UnexpectedTest" name="alsoRuns"/>'
            "</testsuite></testsuites>"
        )
        with tempfile.TemporaryDirectory() as directory:
            expectations = Path(directory) / "expectations.json"
            expectations.write_text(
                '{"require_exact_classes": true, "required_classes": {"com.example.ExampleInstrumentedTest": 1}}',
                encoding="utf-8",
            )
            result = self.run_verifier(xml, "--expectations", str(expectations))
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("unexpected test classes", output)

    def test_duplicate_identity_across_files_fails(self) -> None:
        xml = suite_xml(
            cases='<testcase classname="com.example.ExampleInstrumentedTest" name="same"/>'
        )
        with tempfile.TemporaryDirectory() as directory:
            expectations = Path(directory) / "expectations.json"
            expectations.write_text(
                '{"require_exact_classes": true, "required_classes": {"com.example.ExampleInstrumentedTest": 2}}',
                encoding="utf-8",
            )
            result = self.run_verifier_with_files(
                {"TEST-one.xml": xml, "nested/TEST-two.xml": xml},
                "--expectations",
                str(expectations),
            )
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("duplicate testcase identity", output)

    def test_duplicate_identity_across_sibling_suites_fails(self) -> None:
        case = '<testcase classname="com.example.ExampleInstrumentedTest" name="same"/>'
        xml = (
            '<testsuites tests="2" failures="0" errors="0" skipped="0">'
            '<testsuite name="one" tests="1" failures="0" errors="0" skipped="0">'
            f"{case}</testsuite>"
            '<testsuite name="two" tests="1" failures="0" errors="0" skipped="0">'
            f"{case}</testsuite></testsuites>"
        )
        result = self.run_verifier(xml)
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("duplicate testcase identity", output)

    def test_out_of_suite_failure_evidence_fails(self) -> None:
        xml = (
            '<testsuites tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.HiddenTest" name="hidden"><failure/></testcase>'
            '<testsuite name="com.example.ExampleInstrumentedTest" tests="1" failures="0" errors="0" skipped="0">'
            '<testcase classname="com.example.ExampleInstrumentedTest" name="passes"/>'
            "</testsuite></testsuites>"
        )
        self.assert_fails(xml, "misplaced <testcase> evidence")

    def test_nested_wrapper_failure_evidence_fails(self) -> None:
        xml = suite_xml(
            cases=(
                '<testcase classname="com.example.ExampleInstrumentedTest" name="passes">'
                "<wrapper><failure/></wrapper>"
                "</testcase>"
            )
        )
        self.assert_fails(xml, "unexpected <wrapper> element inside testcase")

    def test_legitimate_junit_metadata_passes(self) -> None:
        xml = suite_xml(
            cases=(
                '<testcase classname="com.example.ExampleInstrumentedTest" name="passes">'
                "<system-out>ordinary text output</system-out>"
                "<system-err>ordinary diagnostic text</system-err>"
                "</testcase>"
                "<system-out>suite output</system-out>"
            )
        )
        xml = xml.replace(
            '><testcase',
            '><properties><property name="device" value="emulator"/></properties><testcase',
            1,
        )
        result = self.run_verifier(xml)
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)

    def make_fake_wrapper_repo(self, temp: Path) -> tuple[Path, Path, Path]:
        fake = temp / "fake-repo"
        shutil.copytree(REPO / "scripts", fake / "scripts")
        results = fake / "app/build/outputs/androidTest-results/connected/debug"
        results.mkdir(parents=True)
        gradle = temp / "stub-gradle"
        gradle.write_text("#!/usr/bin/env bash\nexit 0\n", encoding="utf-8")
        gradle.chmod(0o755)
        return fake, results, gradle

    def run_copied_wrapper(self, wrapper: Path, cwd: Path, gradle: Path, extra_env: dict[str, str] | None = None) -> subprocess.CompletedProcess[str]:
        env = os.environ.copy()
        env["GRADLEW_BIN"] = str(gradle)
        if extra_env:
            env.update(extra_env)
        return subprocess.run(
            ["bash", str(wrapper)],
            cwd=cwd,
            env=env,
            text=True,
            capture_output=True,
            check=False,
        )

    def test_wrapper_removes_stale_xml_before_gradle_invocation(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            temp = Path(directory)
            fake, results, gradle = self.make_fake_wrapper_repo(temp)
            (results / "TEST-stale.xml").write_text(suite_xml(), encoding="utf-8")
            result = self.run_copied_wrapper(fake / "scripts/test-connected.sh", fake, gradle)
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("no XML results were produced", output)
        self.assertNotIn("PASS:", output)

    def test_wrapper_ignores_outside_results_override_and_preserves_marker(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            temp = Path(directory)
            fake, _results, gradle = self.make_fake_wrapper_repo(temp)
            gradle.write_text("#!/usr/bin/env bash\nexit 1\n", encoding="utf-8")
            outside = temp / "outside-not-test-results"
            outside.mkdir()
            marker = outside / "marker.txt"
            marker.write_text("must survive", encoding="utf-8")
            result = self.run_copied_wrapper(
                fake / "scripts/test-connected.sh",
                fake,
                gradle,
                {"CONNECTED_RESULTS_DIR": "../outside-not-test-results"},
            )
            self.assertTrue(marker.exists(), result.stdout + result.stderr)
            self.assertTrue((outside / "marker.txt").read_text(encoding="utf-8") == "must survive")
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)

    def test_wrapper_refuses_symlinked_results_path_and_preserves_target(self) -> None:
        with tempfile.TemporaryDirectory() as directory:
            temp = Path(directory)
            fake, _results, gradle = self.make_fake_wrapper_repo(temp)
            external = temp / "external-target"
            external.mkdir()
            marker = external / "marker.txt"
            marker.write_text("must survive", encoding="utf-8")
            build_link = fake / "app/build"
            shutil.rmtree(build_link)
            build_link.symlink_to(external, target_is_directory=True)
            result = self.run_copied_wrapper(fake / "scripts/test-connected.sh", fake, gradle)
            self.assertTrue(marker.exists(), result.stdout + result.stderr)
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("is a symlink", output)

    def test_shared_repository_runner_refuses_missing_emulator_host(self) -> None:
        env = os.environ.copy()
        env.pop("FIRESTORE_EMULATOR_HOST", None)
        env.pop("FIREBASE_AUTH_EMULATOR_HOST", None)
        result = subprocess.run(
            ["bash", str(SHARED_RUNNER)],
            cwd=REPO,
            env=env,
            text=True,
            capture_output=True,
            check=False,
        )
        output = result.stdout + result.stderr
        self.assertNotEqual(result.returncode, 0, output)
        self.assertIn("not a local synthetic emulator host", output)


if __name__ == "__main__":
    unittest.main(verbosity=2)
