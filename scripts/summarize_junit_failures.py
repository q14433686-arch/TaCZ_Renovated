#!/usr/bin/env python3
"""Compact Gradle JUnit XML diagnostics for CI when the test task fails."""
import sys
from pathlib import Path
from xml.etree import ElementTree


def summarize(directory: Path) -> None:
    reports = sorted(directory.glob("TEST-*.xml"))
    print("\n== Gradle JUnit XML diagnostics ==")
    if not reports:
        print("No JUnit XML reports found (the test worker may not have started).")
        return
    totals = dict.fromkeys(("tests", "failures", "errors", "skipped"), 0)
    for report in reports:
        suite = ElementTree.parse(report).getroot()
        counts = {key: int(suite.get(key, "0")) for key in totals}
        for key, value in counts.items():
            totals[key] += value
        print(f"{suite.get('name', report.name)}: " + ", ".join(f"{k}={v}" for k, v in counts.items()))
        for case in suite.findall(".//testcase"):
            for failure in [*case.findall("failure"), *case.findall("error")]:
                print(f"  FAILED {case.get('classname', '')}.{case.get('name', '')}")
                lines = (failure.text or failure.get("message", "")).strip().splitlines()
                for line in lines[:10]:
                    print("    " + line[:500])
                for line in lines[10:]:
                    if line.lstrip().startswith("Caused by:"):
                        print("    " + line[:500])
    print("TOTAL " + ", ".join(f"{key}={value}" for key, value in totals.items()))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("usage: summarize_junit_failures.py TEST_RESULTS_DIR")
    summarize(Path(sys.argv[1]))
