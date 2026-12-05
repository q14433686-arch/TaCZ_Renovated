#!/usr/bin/env python3
"""Exercise CI log capture without requiring Gradle, GitHub or network access."""
from pathlib import Path
import os
import subprocess
import tempfile
import unittest

ROOT = Path(__file__).resolve().parent.parent
RUNNER = ROOT / "scripts/run_logged.sh"
SUMMARY = ROOT / "scripts/summarize_junit_failures.py"


class LoggedCommandTests(unittest.TestCase):
    def run_command(self, exit_code):
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "reports" / "test.log"
            env = {**os.environ, "BUILD_COMMIT": "test-commit"}
            result = subprocess.run(
                ["bash", str(RUNNER), str(log), "bash", "-c",
                 f"echo out; echo err >&2; exit {exit_code}"],
                env=env, text=True, capture_output=True,
            )
            contents = log.read_text()
            self.assertEqual(exit_code, result.returncode)
            self.assertIn("commit: test-commit", contents)
            self.assertIn("out", contents)
            self.assertIn("err", contents)
            self.assertIn("out", result.stdout)
            self.assertIn("err", result.stdout)

    def test_success(self):
        self.run_command(0)

    def test_failure_is_not_hidden_by_tee(self):
        self.run_command(7)

    def test_missing_command_is_usage_error(self):
        result = subprocess.run(["bash", str(RUNNER)], capture_output=True)
        self.assertEqual(2, result.returncode)


class WorkflowLogPolicyTests(unittest.TestCase):
    def test_report_commit_opt_out_does_not_disable_ci_triggers(self):
        policies = {
            "build.yml": ("Publish isolated diagnostics", "Push full build log back via contents API"),
            "compile-check.yml": ("Push compile log back via contents API",),
        }
        for name, steps in policies.items():
            source = (ROOT / ".github/workflows" / name).read_text()
            self.assertIn("  push:", source)
            self.assertIn("  pull_request:", source)
            for step in steps:
                with self.subTest(workflow=name, step=step):
                    section = source.split(f"      - name: {step}\n", 1)[1].split("\n      - name:", 1)[0]
                    self.assertIn("github.event_name == 'push'", section)
                    self.assertIn("startsWith(github.ref_name, 'arena/')", section)
                    self.assertIn("!contains(github.event.head_commit.message, '[no-ci-log]')", section)

    def test_compile_log_is_retained_when_report_commit_is_suppressed(self):
        source = (ROOT / ".github/workflows/compile-check.yml").read_text()
        self.assertIn("id: compile_java", source)
        section = source.split("      - name: Upload compile diagnostic log\n", 1)[1].split("\n      - name:", 1)[0]
        self.assertIn("steps.compile_java.outcome", section)
        self.assertIn("actions/upload-artifact@v4", section)
        self.assertIn("path: build-reports/compile-java.log", section)


class JUnitSummaryTests(unittest.TestCase):
    def test_reports_failure_and_totals(self):
        with tempfile.TemporaryDirectory() as directory:
            report = Path(directory) / "TEST-example.xml"
            report.write_text('''<testsuite name="example" tests="2" failures="1" errors="0" skipped="0">
                <testcase classname="example" name="ok"/>
                <testcase classname="example" name="bad"><failure message="boom">boom\n  at example.test</failure></testcase>
                </testsuite>''')
            result = subprocess.run(["python3", str(SUMMARY), directory], text=True, capture_output=True, check=True)
            self.assertIn("FAILED example.bad", result.stdout)
            self.assertIn("boom", result.stdout)
            self.assertIn("TOTAL tests=2, failures=1, errors=0, skipped=0", result.stdout)

    def test_missing_reports_is_reported(self):
        with tempfile.TemporaryDirectory() as directory:
            result = subprocess.run(["python3", str(SUMMARY), directory], text=True, capture_output=True, check=True)
            self.assertIn("No JUnit XML reports found", result.stdout)


if __name__ == "__main__":
    unittest.main(verbosity=2)
