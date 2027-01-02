#!/usr/bin/env python3
"""Fail when JUnit test output is absent, stale-shaped, inconsistent, or unsuccessful."""

from __future__ import annotations

import argparse
import json
from collections import Counter, defaultdict
from pathlib import Path
import sys
import xml.etree.ElementTree as ET


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--results-root",
        default="app/build/outputs/androidTest-results/connected/debug",
        help="Scoped directory containing XML from the current invocation.",
    )
    parser.add_argument(
        "--expectations",
        help="JSON coverage baseline with required_classes and require_exact_classes.",
    )
    parser.add_argument(
        "--label",
        default="connectedDebugAndroidTest",
        help="Human-readable test invocation name used in messages.",
    )
    parser.add_argument(
        "--min-executed",
        type=int,
        default=1,
        help="Minimum number of non-skipped test cases required overall.",
    )
    return parser.parse_args()


def fail(message: str) -> None:
    print(f"FAIL: {message}", file=sys.stderr)
    sys.exit(1)


def int_attribute(element: ET.Element, name: str, context: str) -> int:
    raw = element.attrib.get(name)
    if raw is None:
        fail(f"{context} is missing required @{name}")
    try:
        value = int(raw)
    except ValueError:
        fail(f"{context} has non-integer @{name}: {raw!r}")
    if value < 0:
        fail(f"{context} has negative @{name}: {value}")
    return value


def direct_testsuites(root: ET.Element, path: Path) -> list[ET.Element]:
    if root.tag == "testsuite":
        if root.findall("./testsuite") or root.findall(".//testsuite"):
            fail(f"{path}: nested testsuite structure is ambiguous")
        return [root]
    if root.tag != "testsuites":
        fail(f"{path}: unsupported JUnit root element <{root.tag}>")

    suites = root.findall("./testsuite")
    nested = root.findall(".//testsuite//testsuite")
    if nested:
        fail(f"{path}: nested testsuite structure is ambiguous")
    if not suites:
        if root.findall(".//testcase"):
            fail(f"{path}: testcase elements outside a direct testsuite")
        if "tests" in root.attrib and int_attribute(root, "tests", str(path)) > 0:
            fail(f"{path}: aggregate declares tests without direct testsuite evidence")
        fail(f"{path}: empty testsuites document")
    return suites


def testcase_outcome(case: ET.Element, context: str) -> str:
    skipped = case.findall("./skipped")
    failures = case.findall("./failure")
    errors = case.findall("./error")
    marked = sum(bool(items) for items in (skipped, failures, errors))
    if marked > 1:
        fail(f"{context}: testcase has multiple mutually exclusive outcome markers")
    if skipped:
        return "skipped"
    if failures:
        return "failed"
    if errors:
        return "errored"
    return "passed"


def validate_structure(root: ET.Element, path: Path, suites: list[ET.Element]) -> None:
    """Reject test or outcome evidence outside the intentionally supported shape."""
    valid_cases = {id(case) for suite in suites for case in suite.findall("./testcase")}
    outcome_tags = {"failure", "error", "skipped"}
    testcase_metadata_tags = {"system-out", "system-err"}
    suite_metadata_tags = {"properties", "system-out", "system-err"}

    def walk(element: ET.Element, parent: ET.Element | None) -> None:
        location = f"{path}: misplaced <{element.tag}> evidence"
        if element.tag == "testcase" and id(element) not in valid_cases:
            fail(location)
        if element.tag in outcome_tags and (
            parent is None or parent.tag != "testcase" or id(parent) not in valid_cases
        ):
            fail(location)

        if parent is not None:
            if parent.tag == "testcase" and element.tag not in outcome_tags | testcase_metadata_tags:
                fail(f"{path}: unexpected <{element.tag}> element inside testcase")
            if parent.tag == "testsuite" and element.tag not in {"testcase"} | suite_metadata_tags:
                fail(f"{path}: unexpected <{element.tag}> element inside testsuite")
            if parent.tag == "testsuites" and element.tag != "testsuite":
                fail(f"{path}: unexpected <{element.tag}> element inside testsuites")
            if parent.tag == "properties" and element.tag != "property":
                fail(f"{path}: unexpected <{element.tag}> element inside properties")
            if parent.tag in {"property", "system-out", "system-err"} | outcome_tags:
                fail(f"{path}: unexpected nested element inside {parent.tag}")

        for child in element:
            walk(child, element)

    walk(root, None)


def parse_file(path: Path, seen_cases: set[tuple[str, str]]) -> tuple[Counter[str], Counter[str], dict[str, Counter[str]]]:
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError as error:
        fail(f"malformed XML in {path}: {error}")

    suites = direct_testsuites(root, path)
    validate_structure(root, path, suites)
    totals: Counter[str] = Counter()
    classes: Counter[str] = Counter()
    per_class: dict[str, Counter[str]] = defaultdict(Counter)
    aggregate = Counter()

    for suite_index, suite in enumerate(suites, start=1):
        suite_name = suite.attrib.get("name") or f"{path}#suite{suite_index}"
        cases = suite.findall("./testcase")
        if not cases:
            fail(f"{path}: testsuite {suite_name!r} has no testcase elements")

        declared_total = int_attribute(suite, "tests", suite_name)
        actual: Counter[str] = Counter()

        for case_index, case in enumerate(cases, start=1):
            classname = case.attrib.get("classname", "").strip()
            name = case.attrib.get("name", "").strip()
            context = f"{path}: {suite_name} testcase {case_index}"
            if not classname or not name:
                fail(f"{context} is missing a non-empty classname or name")
            identity = (classname, name)
            if identity in seen_cases:
                fail(f"{path}: duplicate testcase identity {classname}.{name} within scoped invocation")
            seen_cases.add(identity)

            outcome = testcase_outcome(case, context)
            actual["total"] += 1
            actual[outcome] += 1
            classes[classname] += 1
            per_class[classname]["total"] += 1
            per_class[classname][outcome] += 1

        if declared_total != actual["total"]:
            fail(
                f"{path}: {suite_name} declares tests={declared_total} "
                f"but contains {actual['total']} testcase elements"
            )
        for outcome, declared_name in (("failed", "failures"), ("errored", "errors"), ("skipped", "skipped")):
            if int_attribute(suite, declared_name, suite_name) != actual[outcome]:
                fail(
                    f"{path}: {suite_name} declares {declared_name}="
                    f"{int_attribute(suite, declared_name, suite_name)} but testcase elements show {actual[outcome]}"
                )
        for key in ("total", "failed", "errored", "skipped", "passed"):
            totals[key] += actual[key]
            aggregate[key] += actual[key]

    if root.tag == "testsuites":
        aggregate_keys = {
            "total": "tests",
            "failed": "failures",
            "errored": "errors",
            "skipped": "skipped",
        }
        for actual_key, attribute in aggregate_keys.items():
            if attribute in root.attrib:
                declared = int_attribute(root, attribute, str(path))
                if declared != aggregate[actual_key]:
                    fail(
                        f"{path}: aggregate @{attribute}={declared} does not match "
                        f"sum of suite testcase evidence {aggregate[actual_key]}"
                    )
    return totals, classes, per_class


def load_expectations(path: str | None) -> tuple[dict[str, int], bool]:
    if not path:
        return {}, False
    try:
        data = json.loads(Path(path).read_text(encoding="utf-8"))
        required = data.get("required_classes", {})
        if not isinstance(required, dict) or not all(
            isinstance(name, str) and isinstance(count, int) and count >= 0
            for name, count in required.items()
        ):
            raise ValueError("required_classes must map class names to nonnegative integers")
        return dict(required), bool(data.get("require_exact_classes", False))
    except (OSError, json.JSONDecodeError, ValueError) as error:
        fail(f"cannot load expectations {path}: {error}")


def main() -> None:
    args = parse_args()
    root = Path(args.results_root)
    if not root.is_dir():
        fail(f"{args.label}: no XML results were produced in scoped directory {root} (directory missing)")
    xml_files = sorted(root.rglob("*.xml"))
    if not xml_files:
        fail(f"{args.label}: no XML results were produced in scoped directory {root}")

    totals: Counter[str] = Counter()
    classes: Counter[str] = Counter()
    per_class: dict[str, Counter[str]] = defaultdict(Counter)
    seen_cases: set[tuple[str, str]] = set()
    for path in xml_files:
        file_totals, file_classes, file_per_class = parse_file(path, seen_cases)
        totals.update(file_totals)
        classes.update(file_classes)
        for classname, counts in file_per_class.items():
            per_class[classname].update(counts)

    total = totals["total"]
    failed = totals["failed"]
    errored = totals["errored"]
    skipped = totals["skipped"]
    passed = totals["passed"]
    executed = total - skipped

    if failed or errored:
        fail(
            f"{args.label}: {total} cases, {executed} executed, {passed} passed, "
            f"{failed} failed, {errored} errored, {skipped} skipped"
        )
    if executed < args.min_executed:
        fail(
            f"{args.label}: only {executed} executed cases; required at least "
            f"{args.min_executed} (total={total}, skipped={skipped})"
        )

    required, exact = load_expectations(args.expectations)
    if required:
        actual_names = set(per_class)
        required_names = set(required)
        missing = sorted(required_names - actual_names)
        unexpected = sorted(actual_names - required_names)
        if missing:
            fail(f"{args.label}: missing required test classes: {', '.join(missing)}")
        if exact and unexpected:
            fail(f"{args.label}: unexpected test classes: {', '.join(unexpected)}")
        insufficient = []
        for classname, minimum in sorted(required.items()):
            counts = per_class[classname]
            class_executed = counts["total"] - counts["skipped"]
            if class_executed < minimum:
                insufficient.append(f"{classname}: {class_executed} executed, required {minimum}")
        if insufficient:
            fail(f"{args.label}: required class coverage lost: {'; '.join(insufficient)}")

    print(
        f"PASS: {args.label}: {total} cases, {executed} executed, {passed} passed, "
        f"{failed} failed, {errored} errored, {skipped} skipped across {len(per_class)} classes"
    )
    for classname in sorted(per_class):
        counts = per_class[classname]
        class_executed = counts["total"] - counts["skipped"]
        print(
            f"CLASS {classname}: {counts['total']} cases, {class_executed} executed, "
            f"{counts['passed']} passed, {counts['failed']} failed, {counts['errored']} errored, {counts['skipped']} skipped"
        )


if __name__ == "__main__":
    main()
