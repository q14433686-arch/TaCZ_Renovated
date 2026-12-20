#!/usr/bin/env python3
"""Compact Gradle JUnit XML diagnostics and a bounded CI summary annotation."""
import os
import sys
from pathlib import Path
from xml.etree import ElementTree


def escape_workflow_data(text: str) -> str:
    return text.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")


def bounded_workflow_data(text: str, budget: int = 3000) -> str:
    """Escape one annotation without splitting UTF-8 or a workflow escape."""
    escaped = escape_workflow_data(text)
    if len(escaped.encode("utf-8")) <= budget:
        return escaped
    suffix = " [truncated]"
    available = budget - len(suffix.encode("utf-8"))
    pieces: list[str] = []
    used = 0
    for char in text:
        piece = escape_workflow_data(char)
        size = len(piece.encode("utf-8"))
        if used + size > available:
            break
        pieces.append(piece)
        used += size
    return "".join(pieces) + suffix


def emit_github_failures(failures: list[str]) -> None:
    # Keep under GitHub's per-step annotation limit even on a large failure run.
    limit = 20
    for failure in failures[:limit]:
        print("::error title=Gradle JUnit failure::" + bounded_workflow_data(failure))
    if len(failures) > limit:
        print(f"::notice title=Gradle JUnit failures::{len(failures) - limit} additional JUnit failures omitted; see full log")


def emit_github_notices(total_line: str, suite_summaries: list[str]) -> None:
    # GitHub currently truncates individual annotation messages at 4096 chars.
    # Bound *escaped UTF-8 bytes* instead, and split at suite boundaries.
    budget = 3000
    chunks: list[str] = []
    current = total_line
    for line in suite_summaries:
        if len(escape_workflow_data(line).encode("utf-8")) > budget - 100:
            line = "[oversized suite name omitted; see full log]"
        candidate = current + "\n" + line
        if len(escape_workflow_data(candidate).encode("utf-8")) > budget:
            if len(chunks) == 7:
                marker = "[remaining suites omitted; see full log]"
                while "\n" in current and len(escape_workflow_data(current + "\n" + marker).encode("utf-8")) > budget:
                    current = current.rsplit("\n", 1)[0]
                current = current + "\n" + marker
                break
            chunks.append(current)
            current = line
        else:
            current = candidate
    chunks.append(current)
    for index, chunk in enumerate(chunks, 1):
        print(f"::notice title=Gradle JUnit results {index}/{len(chunks)}::" + escape_workflow_data(chunk))


def summarize(directory: Path) -> None:
    reports = sorted(directory.glob("TEST-*.xml"))
    print("\n== Gradle JUnit XML diagnostics ==")
    if not reports:
        print("No JUnit XML reports found (the test worker may not have started).")
        return
    totals = dict.fromkeys(("tests", "failures", "errors", "skipped"), 0)
    suite_summaries = []
    failure_summaries = []
    for report in reports:
        suite = ElementTree.parse(report).getroot()
        counts = {key: int(suite.get(key, "0")) for key in totals}
        for key, value in counts.items():
            totals[key] += value
        name = suite.get('name', report.name)
        printable_name = name.replace("\r", "\\r").replace("\n", "\\n")
        print(f"{printable_name}: " + ", ".join(f"{k}={v}" for k, v in counts.items()))
        suite_summaries.append(f"{name}: tests={counts['tests']}, skipped={counts['skipped']}")
        for case in suite.findall(".//testcase"):
            for failure in [*case.findall("failure"), *case.findall("error")]:
                case_name = f"{case.get('classname', '')}.{case.get('name', '')}"
                printable_case = case_name.replace("\r", "\\r").replace("\n", "\\n")
                print(f"  FAILED {printable_case}")
                lines = (failure.text or failure.get("message", "")).strip().splitlines()
                for line in lines[:10]:
                    print("    " + line[:500])
                for line in lines[10:]:
                    if line.lstrip().startswith("Caused by:"):
                        print("    " + line[:500])
                causes = [line.strip() for line in lines[4:] if line.lstrip().startswith("Caused by:")]
                failure_summaries.append("\n".join([case_name, *lines[:4], *causes[-3:]]))
    total_line = "TOTAL " + ", ".join(f"{key}={value}" for key, value in totals.items())
    print(total_line)
    if os.environ.get("GITHUB_ACTIONS") == "true":
        # Logs may be unavailable to some clients; expose totals and discovered
        # suites without allowing a test name to inject a workflow command.
        emit_github_notices(total_line, suite_summaries)
        emit_github_failures(failure_summaries)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("usage: summarize_junit_failures.py TEST_RESULTS_DIR")
    summarize(Path(sys.argv[1]))
