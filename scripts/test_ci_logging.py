#!/usr/bin/env python3
"""Exercise CI log capture without requiring Gradle, GitHub or network access."""
from pathlib import Path
import json
import os
import re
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

    def test_github_failure_annotation_escapes_output_and_preserves_status(self):
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "test.log"
            env = {**os.environ, "BUILD_COMMIT": "test-commit", "GITHUB_ACTIONS": "true"}
            result = subprocess.run(
                ["bash", str(RUNNER), str(log), "bash", "-c",
                 "printf 'first 20%%\\n::warning::not-a-command\\n'; exit 7"],
                env=env, text=True, capture_output=True,
            )
            self.assertEqual(7, result.returncode)
            self.assertIn("first 20%\n::warning::not-a-command\n", log.read_text())
            self.assertIn("::error title=Command failed (exit 7) - log tail::", result.stderr)
            self.assertIn("first 20%25%0A::warning::not-a-command", result.stderr)
            self.assertEqual(1, len(result.stderr.splitlines()))

    def test_github_failure_keeps_the_diagnostic_from_before_a_long_stacktrace(self):
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "test.log"
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            command = (
                "import sys; print('src/Example.java:42: error: useful compiler diagnostic'); "
                "print('  symbol: missingMethod'); print('stacktrace line\\n' * 2000); sys.exit(7)"
            )
            result = subprocess.run(
                ["bash", str(RUNNER), str(log), "python3", "-c", command],
                env=env, text=True, capture_output=True,
            )
            self.assertEqual(7, result.returncode)
            self.assertIn("error: useful compiler diagnostic", result.stderr)
            self.assertIn("symbol: missingMethod", result.stderr)
            self.assertLess(len(result.stderr), 4000)
            self.assertEqual(1, len(result.stderr.splitlines()))

    def test_github_failure_includes_the_last_nested_cause(self):
        with tempfile.TemporaryDirectory() as directory:
            log = Path(directory) / "test.log"
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            command = (
                "import sys; print('FAILURE: Build failed'); "
                "print('Caused by: generic wrapper\\n' * 20); "
                "print('stacktrace line\\n' * 2000); "
                "print('Caused by: java.lang.ClassNotFoundException: specific root cause'); "
                "print('end stack line\\n' * 1000); sys.exit(3)"
            )
            result = subprocess.run(
                ["bash", str(RUNNER), str(log), "python3", "-c", command],
                env=env, text=True, capture_output=True,
            )
            self.assertEqual(3, result.returncode)
            self.assertIn("Caused by: java.lang.ClassNotFoundException: specific root cause", result.stderr)
            self.assertLess(len(result.stderr), 4000)
            self.assertEqual(1, len(result.stderr.splitlines()))

    def test_github_success_does_not_emit_an_error_annotation(self):
        with tempfile.TemporaryDirectory() as directory:
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            result = subprocess.run(
                ["bash", str(RUNNER), str(Path(directory) / "ok.log"), "printf", "fine\\n"],
                env=env, text=True, capture_output=True,
            )
            self.assertEqual(0, result.returncode)
            self.assertNotIn("::error", result.stderr)


class WorkflowLogPolicyTests(unittest.TestCase):
    def test_junit_test_packages_do_not_overlap_reserved_mixin_namespaces(self):
        mixin_packages = set()
        resources = ROOT / "src/main/resources"
        for config in resources.glob("*mixins*.json"):
            mixin_package = json.loads(config.read_text(encoding="utf-8")).get("package")
            if mixin_package:
                mixin_packages.add(mixin_package)
        self.assertIn("com.tacz.guns.mixin", mixin_packages)
        violations = []
        for java_file in (ROOT / "src/test/java").rglob("*.java"):
            match = re.search(r"(?m)^\s*package\s+([\w.]+)\s*;", java_file.read_text(encoding="utf-8"))
            if match and any(match.group(1) == p or match.group(1).startswith(p + ".") for p in mixin_packages):
                violations.append(str(java_file.relative_to(ROOT)))
        self.assertEqual([], violations, "JUnit classes cannot load in an active Mixin-owned namespace")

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

    def test_isolated_ci_explicitly_selects_the_hash_verified_mirror(self):
        source = (ROOT / ".github/workflows/build.yml").read_text(encoding="utf-8")
        section = source.split("      - name: Isolated JUnit contracts and known-issue probes\n", 1)[1].split("\n      - name:", 1)[0]
        commands = [line.strip() for line in section.splitlines()
                    if line.strip().startswith("bash scripts/run_logged.sh")]
        self.assertEqual(1, len(commands))
        self.assertIn("python3 scripts/run_isolated_tests.py --fetch-junit-github --with-static", commands[0])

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

    def test_github_annotation_reports_totals_and_escapes_suite_names(self):
        with tempfile.TemporaryDirectory() as directory:
            report = Path(directory) / "TEST-example.xml"
            report.write_text('''<testsuite name="example%0A::error::bad" tests="2" failures="0" errors="0" skipped="1"/>''')
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            result = subprocess.run(["python3", str(SUMMARY), directory], env=env,
                                    text=True, capture_output=True, check=True)
            notice = next(line for line in result.stdout.splitlines() if line.startswith("::notice title=Gradle JUnit results "))
            self.assertIn("TOTAL tests=2, failures=0, errors=0, skipped=1", notice)
            self.assertIn("%0Aexample%250A::error::bad: tests=2, skipped=1", notice)
            self.assertEqual(1, len([line for line in result.stdout.splitlines() if line.startswith("::notice")]))

    def test_non_github_output_has_no_workflow_command(self):
        with tempfile.TemporaryDirectory() as directory:
            (Path(directory) / "TEST-example.xml").write_text('<testsuite name="example" tests="1"/>')
            env = {**os.environ, "GITHUB_ACTIONS": "false"}
            result = subprocess.run(["python3", str(SUMMARY), directory], env=env,
                                    text=True, capture_output=True, check=True)
            self.assertNotIn("::notice", result.stdout)
            self.assertNotIn("::error", result.stdout)

    def test_github_failure_includes_escaped_case_and_nested_cause(self):
        with tempfile.TemporaryDirectory() as directory:
            report = Path(directory) / "TEST-example.xml"
            report.write_text('''<testsuite name="example" tests="1" failures="1">
                <testcase classname="example.Fixture" name="bad&#10;::warning::injected">
                    <failure message="bad">AssertionError: failed 50%&#10;at line&#10;at line&#10;at line&#10;at line&#10;Caused by: specific missing class</failure>
                </testcase></testsuite>''')
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            result = subprocess.run(["python3", str(SUMMARY), directory], env=env,
                                    text=True, capture_output=True, check=True)
            errors = [line for line in result.stdout.splitlines()
                      if line.startswith("::error title=Gradle JUnit failure::")]
            self.assertEqual(1, len(errors))
            self.assertIn("example.Fixture.bad%0A::warning::injected", errors[0])
            self.assertIn("failed 50%25", errors[0])
            self.assertIn("Caused by: specific missing class", errors[0])
            self.assertFalse(any(line.startswith("::warning::injected") for line in result.stdout.splitlines()))

    def test_github_failure_annotations_are_bounded_and_capped(self):
        with tempfile.TemporaryDirectory() as directory:
            report = Path(directory) / "TEST-many.xml"
            case = '<testcase classname="Fixture" name="bad"><failure>' + '界%0A' * 5000 + '</failure></testcase>'
            report.write_text('<testsuite name="many" tests="35" failures="35">' + case * 35 + '</testsuite>')
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            result = subprocess.run(["python3", str(SUMMARY), directory], env=env,
                                    text=True, capture_output=True, check=True)
            errors = [line for line in result.stdout.splitlines()
                      if line.startswith("::error title=Gradle JUnit failure::")]
            self.assertEqual(20, len(errors))
            self.assertTrue(all(len(line.encode("utf-8")) < 3100 for line in errors))
            self.assertTrue(all("[truncated]" in line for line in errors))
            self.assertIn("15 additional JUnit failures omitted", result.stdout)

    def test_github_annotation_is_bounded(self):
        with tempfile.TemporaryDirectory() as directory:
            (Path(directory) / "TEST-long.xml").write_text('<testsuite name="' + 'x' * 13000 + '" tests="1"/>')
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            result = subprocess.run(["python3", str(SUMMARY), directory], env=env,
                                    text=True, capture_output=True, check=True)
            notice = next(line for line in result.stdout.splitlines() if line.startswith("::notice"))
            self.assertLess(len(notice), 13000)
            self.assertIn("[oversized suite name omitted; see full log]", notice)

    def test_github_annotations_split_before_the_platform_limit(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            for index in range(150):
                (root / f"TEST-{index:03}.xml").write_text(
                    f'<testsuite name="example.Suite{index:03}'+ 'x' * 35 + '" tests="1"/>')
            env = {**os.environ, "GITHUB_ACTIONS": "true"}
            result = subprocess.run(["python3", str(SUMMARY), directory], env=env,
                                    text=True, capture_output=True, check=True)
            notices = [line for line in result.stdout.splitlines() if line.startswith("::notice")]
            self.assertGreater(len(notices), 1)
            self.assertLessEqual(len(notices), 8)
            self.assertTrue(all(len(line.encode("utf-8")) < 3100 for line in notices))
            self.assertIn("example.Suite000", notices[0])
            self.assertIn("example.Suite149", notices[-1])

    def test_missing_reports_is_reported(self):
        with tempfile.TemporaryDirectory() as directory:
            result = subprocess.run(["python3", str(SUMMARY), directory], text=True, capture_output=True, check=True)
            self.assertIn("No JUnit XML reports found", result.stdout)


if __name__ == "__main__":
    unittest.main(verbosity=2)
