#!/usr/bin/env python3
"""Compact Gradle JUnit XML diagnostics and a bounded CI summary annotation."""
import os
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
    suite_summaries = []
    for report in reports:
        suite = ElementTree.parse(report).getroot()
        counts = {key: int(suite.get(key, "0")) for key in totals}
        for key, value in counts.items():
            totals[key] += value
        name = suite.get('name', report.name)
        print(f"{name}: " + ", ".join(f"{k}={v}" for k, v in counts.items()))
        suite_summaries.append(f"{name}: tests={counts['tests']}, skipped={counts['skipped']}")
        for case in suite.findall(".//testcase"):
            for failure in [*case.findall("failure"), *case.findall("error")]:
                print(f"  FAILED {case.get('classname', '')}.{case.get('name', '')}")
                lines = (failure.text or failure.get("message", "")).strip().splitlines()
                for line in lines[:10]:
                    print("    " + line[:500])
                for line in lines[10:]:
                    if line.lstrip().startswith("Caused by:"):
                        print("    " + line[:500])
    total_line = "TOTAL " + ", ".join(f"{key}={value}" for key, value in totals.items())
    print(total_line)
    if os.environ.get("GITHUB_ACTIONS") == "true":
        # The Actions log/artifact store may be inaccessible to some clients.
        # Publish counts and discovered suites as one bounded check annotation;
        # escape workflow-command data to prevent names from injecting commands.
        lines = [total_line]
        length = len(total_line)
        for line in suite_summaries:
            if length + len(line) + 1 > 12000:
                lines.append("[remaining suites omitted; see full log]")
                break
            lines.append(line)
            length += len(line) + 1
        message = "\n".join(lines).replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
        print("::notice title=Gradle JUnit results::" + message)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("usage: summarize_junit_failures.py TEST_RESULTS_DIR")
    summarize(Path(sys.argv[1]))
