#!/usr/bin/env python3
"""Fail-closed checks for the isolated-suite source extractor and dependency verifier."""

from datetime import datetime, timezone
import hashlib
import json
import sys
import tempfile
import unittest
import urllib.error
from pathlib import Path
from unittest import mock

sys.dont_write_bytecode = True
import run_isolated_tests as suite


class IsolatedRunnerTests(unittest.TestCase):
    def fixture(self, text):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        path = Path(directory.name) / "Example.java"
        path.write_text(text, encoding="utf-8")
        return path

    def test_extractor_ignores_braces_in_comments_strings_and_characters(self):
        path = self.fixture('''class Example {
    public int target() {
        String s = "} and \\" {"; // }
        char c = '}'; /* { ignored } */
        if (true) { return 1; }
        return 0;
    }
    public int other() { return 2; }
}
''')
        method = suite.extract_method(path, "target")
        self.assertIn("if (true) { return 1; }", method)
        self.assertNotIn("other()", method)
        self.assertTrue(method.endswith("}"))

    def test_extractor_accepts_final_instance_methods(self):
        path = self.fixture('''class Example {
    protected final boolean target() { return true; }
}
''')
        self.assertIn("return true;", suite.extract_method(path, "target"))

    def test_extractor_accepts_multiline_parameter_lists(self):
        path = self.fixture('''class Example {
    private static void target(int x,
                               @Nullable String value) {
        if (value != null) { System.out.println(value); }
    }
    private static void other() {}
}
''')
        method = suite.extract_method(path, "target", "void")
        self.assertIn("@Nullable String value", method)
        self.assertIn("System.out.println(value);", method)
        self.assertNotIn("other()", method)

    def test_duplicate_or_missing_method_is_rejected(self):
        path = self.fixture('''class Example {
    public int target() { return 1; }
    public int target(int x) { return x; }
}
''')
        with self.assertRaises(suite.TestSetupError):
            suite.extract_method(path, "target")
        with self.assertRaises(suite.TestSetupError):
            suite.extract_method(path, "missing")

    def test_explicit_generic_return_type_is_required_and_exact(self):
        path = self.fixture('''class Example {
    private Map<String, Box> cache(int key) { return null; }
}
''')
        with self.assertRaises(suite.TestSetupError):
            suite.extract_method(path, "cache")
        with self.assertRaises(suite.TestSetupError):
            suite.extract_method(path, "cache", "Map<String, Other>")
        self.assertIn("return null;", suite.extract_method(path, "cache", "Map<String, Box>"))

    def test_unterminated_method_is_rejected(self):
        path = self.fixture("class Example {\n    public int target() {\n        if (true) { return 1; }\n")
        with self.assertRaises(suite.TestSetupError):
            suite.extract_method(path, "target")

    def test_text_blocks_require_explicit_extractor_review(self):
        path = self.fixture('class Example {\n    public int target() { String s = """x"""; return 1; }\n}\n')
        with self.assertRaises(suite.TestSetupError):
            suite.extract_method(path, "target")

    def test_wrong_hash_is_rejected_before_a_jar_can_be_used(self):
        with tempfile.TemporaryDirectory() as directory:
            first = next(iter(suite.ARTIFACTS))
            (Path(directory) / first).write_bytes(b"not the pinned JUnit jar")
            with self.assertRaisesRegex(suite.TestSetupError, "SHA-512 mismatch"):
                suite.junit_jars(Path(directory), fetch=False)

    def test_converter_gson_jar_requires_the_pinned_hash(self):
        with tempfile.TemporaryDirectory() as directory:
            jar = Path(directory) / "gson.jar"
            jar.write_bytes(b"not the pinned Gson jar")
            with self.assertRaisesRegex(suite.TestSetupError, "does not match"):
                suite.converter_gson_path(jar)
            digest = hashlib.sha256(jar.read_bytes()).hexdigest()
            with mock.patch.object(suite, "GSON_SHA256", digest), mock.patch("builtins.print"):
                self.assertEqual(jar.resolve(), suite.converter_gson_path(jar))

    def test_converter_classes_directory_is_explicitly_unverified(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            with self.assertRaises(suite.TestSetupError):
                suite.converter_gson_path(root)
            reader = root / "com/google/gson/stream/JsonReader.class"
            reader.parent.mkdir(parents=True)
            reader.write_bytes(b"test fixture, not a class")
            with mock.patch("builtins.print") as output:
                self.assertEqual(root.resolve(), suite.converter_gson_path(root))
                self.assertIn("unverified", output.call_args.args[0])

    def test_verified_download_uses_only_the_fixed_maven_path(self):
        content = b"synthetic jar bytes for verifier test"
        digest = hashlib.sha512(content).hexdigest()
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = content
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                mock.patch.object(suite.urllib.request, "urlopen", return_value=response) as urlopen, \
                mock.patch("builtins.print"):
            jars = suite.junit_jars(Path(directory), fetch=True)
            self.assertEqual(content, jars[0].read_bytes())
            urlopen.assert_called_once_with("https://repo.maven.apache.org/maven2/org/example/fixture/1/fixture.jar", timeout=30)

    @staticmethod
    def http_error(code, headers=None):
        return urllib.error.HTTPError("https://example.invalid/fixture.jar", code, "fixture error", headers, None)

    def test_rate_limit_retries_the_same_pinned_maven_url(self):
        content = b"synthetic verified content after rate limiting"
        digest = hashlib.sha512(content).hexdigest()
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = content
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=[
                    self.http_error(429), self.http_error(429), response]) as urlopen, \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            jars = suite.junit_jars(Path(directory), fetch=True)
            self.assertEqual(content, jars[0].read_bytes())
            self.assertEqual(3, urlopen.call_count)
            self.assertTrue(all(call.args == ("https://repo.maven.apache.org/maven2/org/example/fixture/1/fixture.jar",)
                                for call in urlopen.call_args_list))
            self.assertEqual([mock.call(5), mock.call(15)], sleep.call_args_list)

    def test_transient_gateway_errors_are_retried(self):
        content = b"synthetic jar"
        digest = hashlib.sha512(content).hexdigest()
        for code in (502, 503, 504):
            with self.subTest(code=code), tempfile.TemporaryDirectory() as directory, \
                    mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                    mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
                response = mock.MagicMock()
                response.__enter__.return_value.read.return_value = content
                with mock.patch.object(suite.urllib.request, "urlopen", side_effect=[self.http_error(code), response]) as urlopen:
                    self.assertEqual(content, suite.junit_jars(Path(directory), fetch=True)[0].read_bytes())
                    self.assertEqual(2, urlopen.call_count)
                    sleep.assert_called_once_with(5)

    def test_bounded_retry_after_is_respected(self):
        content = b"synthetic jar"
        digest = hashlib.sha512(content).hexdigest()
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = content
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=[
                    self.http_error(429, {"Retry-After": "40"}), response]), \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            self.assertEqual(content, suite.junit_jars(Path(directory), fetch=True)[0].read_bytes())
            sleep.assert_called_once_with(40)

    def test_http_date_retry_after_is_respected(self):
        content = b"synthetic jar"
        digest = hashlib.sha512(content).hexdigest()
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = content
        # This fixed clock is injected; the test never sleeps or contacts a server.
        now = datetime(2026, 12, 3, 12, 0, 0, tzinfo=timezone.utc)
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=[
                    self.http_error(503, {"Retry-After": "Thu, 03 Dec 2026 12:00:40 GMT"}), response]), \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"), \
                mock.patch.object(suite, "utc_now", return_value=now):
            self.assertEqual(content, suite.junit_jars(Path(directory), fetch=True)[0].read_bytes())
            sleep.assert_called_once_with(40)

    def test_invalid_retry_after_fails_closed(self):
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", "0" * 128)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=self.http_error(429, {"Retry-After": "invalid"})) as urlopen, \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            with self.assertRaisesRegex(suite.TestSetupError, "Retry-After"):
                suite.junit_jars(Path(directory), fetch=True)
            urlopen.assert_called_once()
            sleep.assert_not_called()
            self.assertEqual([], list(Path(directory).iterdir()))

    def test_excessive_retry_after_fails_without_retry_or_partial_file(self):
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", "0" * 128)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=self.http_error(429, {"Retry-After": "3600"})) as urlopen, \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            with self.assertRaisesRegex(suite.TestSetupError, "Retry-After"):
                suite.junit_jars(Path(directory), fetch=True)
            urlopen.assert_called_once()
            sleep.assert_not_called()
            self.assertEqual([], list(Path(directory).iterdir()))

    def test_exhausted_retries_and_permanent_errors_leave_no_file(self):
        for code, attempts in ((429, 4), (404, 1)):
            with self.subTest(code=code), tempfile.TemporaryDirectory() as directory, \
                    mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", "0" * 128)}), \
                    mock.patch.object(suite.urllib.request, "urlopen", side_effect=[self.http_error(code) for _ in range(attempts)]) as urlopen, \
                    mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
                with self.assertRaisesRegex(suite.TestSetupError, "Could not fetch"):
                    suite.junit_jars(Path(directory), fetch=True)
                self.assertEqual(attempts, urlopen.call_count)
                self.assertEqual(attempts - 1, sleep.call_count)
                self.assertEqual([], list(Path(directory).iterdir()))

    def test_bad_digest_after_a_retry_is_never_saved_or_retried(self):
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = b"not the pinned artifact"
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", "0" * 128)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=[self.http_error(429), response]) as urlopen, \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            with self.assertRaisesRegex(suite.TestSetupError, "failed its SHA-512"):
                suite.junit_jars(Path(directory), fetch=True)
            self.assertEqual(2, urlopen.call_count)
            sleep.assert_called_once_with(5)
            self.assertEqual([], list(Path(directory).iterdir()))

    def test_network_error_is_not_retried_or_saved(self):
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", "0" * 128)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=OSError("fixture timeout")) as urlopen, \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            with self.assertRaisesRegex(suite.TestSetupError, "Could not fetch"):
                suite.junit_jars(Path(directory), fetch=True)
            urlopen.assert_called_once()
            sleep.assert_not_called()
            self.assertEqual([], list(Path(directory).iterdir()))

    def test_github_mirror_is_explicit_pinned_and_hash_checked(self):
        content = b"synthetic mirror bytes"
        digest = hashlib.sha512(content).hexdigest()
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = content
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                mock.patch.object(suite.urllib.request, "urlopen", return_value=response) as urlopen, \
                mock.patch("builtins.print"):
            jars = suite.junit_jars(Path(directory), fetch=True, github_mirror=True)
            self.assertEqual(content, jars[0].read_bytes())
            request = urlopen.call_args.args[0]
            self.assertTrue(request.full_url.startswith("https://api.github.com/repos/thimiraprashan/"))
            self.assertTrue(request.full_url.endswith("?ref=5cbef1a9f91e6593c2a1d3a5ff9bfa2a871ba8e6"))
            self.assertEqual("application/vnd.github.raw", request.get_header("Accept"))

    def test_mirror_retry_keeps_the_same_explicitly_selected_request(self):
        content = b"synthetic verified mirror content"
        digest = hashlib.sha512(content).hexdigest()
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = content
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", digest)}), \
                mock.patch.object(suite.urllib.request, "urlopen", side_effect=[self.http_error(503), response]) as urlopen, \
                mock.patch("time.sleep") as sleep, mock.patch("builtins.print"):
            self.assertEqual(content, suite.junit_jars(Path(directory), fetch=True, github_mirror=True)[0].read_bytes())
            self.assertEqual(2, urlopen.call_count)
            first = urlopen.call_args_list[0].args[0]
            self.assertIs(first, urlopen.call_args_list[1].args[0])
            self.assertTrue(first.full_url.startswith("https://api.github.com/repos/thimiraprashan/"))
            self.assertTrue(first.full_url.endswith("?ref=5cbef1a9f91e6593c2a1d3a5ff9bfa2a871ba8e6"))
            sleep.assert_called_once_with(5)

    def test_bad_download_hash_is_not_saved(self):
        response = mock.MagicMock()
        response.__enter__.return_value.read.return_value = b"bad"
        with tempfile.TemporaryDirectory() as directory, \
                mock.patch.object(suite, "ARTIFACTS", {"fixture.jar": ("org/example/fixture/1", "0" * 128)}), \
                mock.patch.object(suite.urllib.request, "urlopen", return_value=response), \
                mock.patch("builtins.print"):
            with self.assertRaisesRegex(suite.TestSetupError, "failed its SHA-512"):
                suite.junit_jars(Path(directory), fetch=True)
            self.assertFalse((Path(directory) / "fixture.jar").exists())
            self.assertFalse((Path(directory) / "fixture.jar.part").exists())

    def test_json_comments_do_not_change_strings_or_join_tokens(self):
        source = r'''{
            // line comment
            "url": "https://example.test/a/*b*/", /* block
               on a second line */
            "quote": "escaped \" // still a string", "value": 4
        }'''
        data = json.loads(suite.strip_json_comments(source))
        self.assertEqual("https://example.test/a/*b*/", data["url"])
        self.assertEqual('escaped " // still a string', data["quote"])
        self.assertEqual(4, data["value"])
        with self.assertRaises(json.JSONDecodeError):
            json.loads(suite.strip_json_comments('{"value": 1/* comment */2}'))

    def test_unterminated_json_block_comment_is_rejected(self):
        with self.assertRaisesRegex(suite.TestSetupError, "Unterminated block comment"):
            suite.strip_json_comments('{"value": 1 /* never closed')

    def test_invalid_bundled_json_is_rejected(self):
        template = ('{"script":"tacz:test", "ammo_amount":5, "bolt":"closed_bolt", '
                    '"reload":{"type":"magazine"}, "script_param":%s}')
        for params in ('{"loop":NaN}', '{"loop":1,"loop":2}', '{"loop":{"nested":1}}'):
            with self.subTest(params=params):
                path = self.fixture(template % params)
                with self.assertRaises(suite.TestSetupError):
                    suite.load_bundled_reload_data(path)

    def test_current_sources_can_be_extracted(self):
        with tempfile.TemporaryDirectory() as directory, mock.patch("builtins.print"):
            files = suite.generate_extracts(Path(directory) / "generated")
            self.assertEqual(6, len(files))
            self.assertIn("shouldSubmitGpuWorld", files[5].read_text(encoding="utf-8"))
            self.assertIn("MagazineCapacity.available", files[0].read_text(encoding="utf-8"))
            self.assertIn("processRemoteGunOperator", files[4].read_text(encoding="utf-8"))
            self.assertIn("defaultReloadFinishing", files[1].read_text(encoding="utf-8"))
            self.assertIn("LuaC.install", files[2].read_text(encoding="utf-8"))
            data_file = suite.ROOT / "src/main/resources/assets/tacz/custom/tacz_default_gun/data/tacz/data/guns/m870_data.json"
            data = suite.load_bundled_reload_data(data_file)
            self.assertIn(f'yield new Gun("{data["script"]}", {data["capacity"]},',
                          files[3].read_text(encoding="utf-8"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
