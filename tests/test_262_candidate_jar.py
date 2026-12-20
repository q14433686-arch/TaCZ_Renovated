#!/usr/bin/env python3
"""Mutation tests of the 26.2 archive audit, using only synthetic archives."""
import contextlib
import copy
import hashlib
import io
import json
from pathlib import Path
import sys
import tempfile
import unittest
import warnings
import zipfile

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
import verify_262_candidate_jar as auditor


def archive_bytes(entries):
    data = io.BytesIO()
    with zipfile.ZipFile(data, "w", zipfile.ZIP_DEFLATED) as archive:
        for name, value in entries.items():
            archive.writestr(name, value)
    return data.getvalue()


class CandidateArchiveTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        self.jar = self.root / "candidate.jar"
        self.entries = {}
        self.jars = {"jars": []}
        self.write("gradle.properties", """mod_id=tacz
mod_version=1.2.0+neoforge.26.2.R1-hotfix
mod_license=GPL-3.0-only
minecraft_version=26.2
minecraft_version_range=[26.2]
neo_version=26.2.0.64
""")
        self.write("LICENSE", b"test GPL license")
        self.entries["META-INF/licenses/TaCZ-GPL-3.0.txt"] = b"test GPL license"
        for name in auditor.LICENSES:
            self.resource("META-INF/licenses/" + name, ("notice " + name).encode())
        self.resource("META-INF/accesstransformer.cfg", b"public example\n")
        mixin = {"package": "com.example.mixin", "mixins": ["GunMixin"], "plugin": "com.example.Plugin"}
        self.resource("tacz.mixins.json", json.dumps(mixin).encode())
        self.entries["com/example/mixin/GunMixin.class"] = b"compiled mixin"
        self.entries["com/example/Plugin.class"] = b"compiled plugin"
        for name in auditor.CORE_CLASSES:
            self.entries[name] = b"compiled core class"
        self.resource(auditor.GUNPACK + "gunpack.meta.json", b'{"namespace":"tacz"}')
        self.resource("assets/lrtactical/items/throwable.json", b"{}")
        self.resource("data/lrtactical/index/throwable/test_grenade.json", b"{}")
        self.entries["META-INF/neoforge.mods.toml"] = b'''license="GPL-3.0-only"
[[mods]]
modId="tacz"
version="1.2.0+neoforge.26.2.R1-hotfix"
[[dependencies.tacz]]
modId="minecraft"
type="required"
versionRange="[26.2]"
[[dependencies.tacz]]
modId="neoforge"
type="required"
versionRange="[26.2.0.64,)"
[[mixins]]
config="tacz.mixins.json"
'''
        for module, (source, sentinel) in auditor.LOCAL_LIBS.items():
            self.write(source, archive_bytes({sentinel: ("class " + module).encode()}))
            manifest = (f"Manifest-Version: 1.0\r\nAutomatic-Module-Name: {module}\r\n"
                        "FMLModType: LIBRARY\r\n\r\n").encode()
            nested = archive_bytes({"META-INF/MANIFEST.MF": manifest, sentinel: ("class " + module).encode()})
            path = f"META-INF/jarjar/{module}.jar"
            self.entries[path] = nested
            self.jars["jars"].append({"identifier": {"group": "", "artifact": module},
                                      "path": path, "isObfuscated": False})

    def write(self, path, data):
        destination = self.root / path
        destination.parent.mkdir(parents=True, exist_ok=True)
        destination.write_bytes(data.encode() if isinstance(data, str) else data)

    def resource(self, path, data):
        self.write("src/main/resources/" + path, data)
        self.entries[path] = data

    def run_audit(self, entries=None, jars=None):
        entries = copy.copy(self.entries if entries is None else entries)
        entries["META-INF/jarjar/metadata.json"] = json.dumps(self.jars if jars is None else jars).encode()
        self.jar.write_bytes(archive_bytes(entries))
        with contextlib.redirect_stdout(io.StringIO()):
            return auditor.audit(self.jar, self.root)

    def test_valid_fixture_and_exact_digest(self):
        result = self.run_audit()
        self.assertEqual(hashlib.sha256(self.jar.read_bytes()).hexdigest(), result)

    def test_wrong_version_or_dependency_rejected(self):
        for old, new in ((b"1.2.0+neoforge.26.2.R1-hotfix", b"1.2.0+neoforge.26.3.R1"),
                         (b"[26.2]", b"[26.3]"), (b"[26.2.0.64,)", b"[26.2.0.1,)")):
            with self.subTest(old=old):
                entries = self.entries.copy()
                entries["META-INF/neoforge.mods.toml"] = entries["META-INF/neoforge.mods.toml"].replace(old, new)
                with self.assertRaises(auditor.AuditError):
                    self.run_audit(entries)

    def test_missing_mixin_or_core_class_rejected(self):
        for name in ("tacz.mixins.json", "com/example/mixin/GunMixin.class", "com/example/Plugin.class",
                     auditor.CORE_CLASSES[0]):
            with self.subTest(name=name):
                entries = self.entries.copy()
                del entries[name]
                with self.assertRaises(auditor.AuditError):
                    self.run_audit(entries)

    def test_changed_missing_or_extra_resources_rejected(self):
        for path in (auditor.GUNPACK + "gunpack.meta.json", "assets/lrtactical/items/throwable.json"):
            for operation in ("changed", "missing"):
                with self.subTest(path=path, operation=operation):
                    entries = self.entries.copy()
                    if operation == "changed": entries[path] = b"changed"
                    else: del entries[path]
                    with self.assertRaises(auditor.AuditError):
                        self.run_audit(entries)
        for path in (auditor.GUNPACK + "unexpected.json", "data/lrtactical/unexpected.json"):
            entries = self.entries.copy()
            entries[path] = b"{}"
            with self.assertRaises(auditor.AuditError):
                self.run_audit(entries)

    def test_license_must_match_and_be_present(self):
        for name in (*auditor.LICENSES, "TaCZ-GPL-3.0.txt"):
            with self.subTest(name=name):
                entries = self.entries.copy()
                entries["META-INF/licenses/" + name] = b"incorrect"
                with self.assertRaises(auditor.AuditError):
                    self.run_audit(entries)

    def test_library_manifest_and_sentinel_must_match(self):
        for module, (_, sentinel) in auditor.LOCAL_LIBS.items():
            path = next(e["path"] for e in self.jars["jars"] if e["identifier"]["artifact"] == module)
            for case in ("bad manifest", "bad class"):
                entries = self.entries.copy()
                manifest = ("Manifest-Version: 1.0\r\n"
                            f"Automatic-Module-Name: {module if case != 'bad manifest' else 'wrong'}\r\n"
                            "FMLModType: LIBRARY\r\n\r\n").encode()
                sentinel_bytes = ("class " + module).encode() if case != "bad class" else b"changed"
                entries[path] = archive_bytes({"META-INF/MANIFEST.MF": manifest, sentinel: sentinel_bytes})
                with self.subTest(module=module, case=case), self.assertRaises(auditor.AuditError):
                    self.run_audit(entries)

    def test_unknown_or_shared_nested_library_rejected(self):
        metadata = copy.deepcopy(self.jars)
        metadata["jars"][0]["identifier"]["artifact"] = "untrusted"
        with self.assertRaises(auditor.AuditError): self.run_audit(jars=metadata)
        metadata = copy.deepcopy(self.jars)
        metadata["jars"][0]["path"] = metadata["jars"][1]["path"]
        with self.assertRaises(auditor.AuditError): self.run_audit(jars=metadata)
        entries = self.entries.copy()
        entries["META-INF/jarjar/extra.jar"] = b"unexpected"
        with self.assertRaises(auditor.AuditError): self.run_audit(entries)

    def test_duplicate_archive_entry_rejected(self):
        entries = self.entries.copy()
        entries["META-INF/jarjar/metadata.json"] = json.dumps(self.jars).encode()
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", UserWarning)
            with zipfile.ZipFile(self.jar, "w") as z:
                for name, value in entries.items(): z.writestr(name, value)
                z.writestr("tacz.mixins.json", b"{}")
        with contextlib.redirect_stdout(io.StringIO()), self.assertRaisesRegex(auditor.AuditError, "duplicate"):
            auditor.audit(self.jar, self.root)


if __name__ == "__main__":
    unittest.main()
