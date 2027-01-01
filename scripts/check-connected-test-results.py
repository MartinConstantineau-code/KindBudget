#!/usr/bin/env python3
"""Fail when connected Android test output is absent, empty, or unsuccessful."""

from pathlib import Path
import sys
import xml.etree.ElementTree as ET

roots = [
    Path("app/build/outputs/androidTest-results/connected"),
    Path("app/build/outputs/androidTest-results"),
]
xml_files = []
for root in roots:
    if root.is_dir():
        xml_files.extend(root.rglob("*.xml"))
        if xml_files:
            break

if not xml_files:
    print("FAIL: no connected Android test XML results were produced", file=sys.stderr)
    sys.exit(1)

tests = failures = errors = skipped = 0
malformed = []
for path in sorted(set(xml_files)):
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError:
        malformed.append(str(path))
        continue
    if root.tag == "testsuite":
        suites = [root]
    elif root.tag == "testsuites":
        suites = list(root.iter("testsuite"))
        if not suites and "tests" in root.attrib:
            suites = [root]
    else:
        continue
    for suite in suites:
        tests += int(suite.attrib.get("tests", 0))
        failures += int(suite.attrib.get("failures", 0))
        errors += int(suite.attrib.get("errors", 0))
        skipped += int(suite.attrib.get("skipped", 0))

if malformed:
    print("FAIL: malformed connected-test XML: " + ", ".join(malformed), file=sys.stderr)
    sys.exit(1)
if tests == 0:
    print("FAIL: connectedDebugAndroidTest produced zero executed tests", file=sys.stderr)
    sys.exit(1)
if failures or errors:
    print(
        f"FAIL: connected Android tests: {tests} tests, {failures} failures, {errors} errors, {skipped} skipped",
        file=sys.stderr,
    )
    sys.exit(1)

print(f"PASS: connected Android tests: {tests} tests, 0 failures, 0 errors, {skipped} skipped")
