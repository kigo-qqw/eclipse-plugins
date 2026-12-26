"""Check source versions and the actual installable Tycho ZIP. Standard library only."""
import os
import re
import unittest
from email.parser import BytesParser
from io import BytesIO
from pathlib import Path
from xml.etree import ElementTree as ET
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[2]
SITE = ROOT / "releng/dev.kigo.eclipse.repository"
CONFIG = (ROOT / ".mvn/maven.config").read_text(encoding="utf-8").splitlines()
MAVEN, = [line.split("=", 1)[1] for line in CONFIG if line.startswith("-Drevision=")]
BUNDLES = sorted(path.parent for folder in ("bundles", "tests")
                 for path in (ROOT / folder).glob("*/.project"))
BASE = MAVEN.removesuffix("-SNAPSHOT")
TAG = os.getenv("RELEASE_TAG")


class VersionUnitTest(unittest.TestCase):
    def test_release_tag_matches_the_project(self):
        self.assertRegex(MAVEN, r"^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)-SNAPSHOT$")
        if TAG:
            self.assertEqual(TAG, "v" + BASE, "Release tag must match the Maven revision")

    def test_reactor_inherits_one_revision(self):
        root = ET.parse(ROOT / "pom.xml")
        self.assertEqual(root.findtext("{*}version"), "${revision}")
        groups = [ROOT / name for name in ("bundles", "features", "tests", "releng")]
        for parent in [ROOT, *groups]:
            pom = ET.parse(parent / "pom.xml")
            self.assertEqual(pom.findtext("{*}packaging"), "pom", parent)
            modules = [parent / m.text for m in pom.findall("{*}modules/{*}module")]
            if parent == ROOT:
                self.assertCountEqual(modules, groups)
                coverage = pom.findall("{*}profiles/{*}profile[{*}id='coverage']/{*}modules/{*}module")
                self.assertEqual([m.text for m in coverage], ["coverage"])
                modules.append(ROOT / "coverage")
            else:
                self.assertCountEqual(modules, [p.parent for p in parent.glob("*/.project")])
            for module in modules:
                child = ET.parse(module / "pom.xml")
                self.assertEqual(child.findtext("{*}parent/{*}artifactId"), pom.findtext("{*}artifactId"), module)
                self.assertEqual(child.findtext("{*}parent/{*}version"), "${revision}", module)
                self.assertIsNone(child.find("{*}version"), module)

    def test_coverage_includes_each_bundle_in_its_scope(self):
        pom = ET.parse(ROOT / "coverage/pom.xml")
        dependencies = pom.findall("{*}dependencies/{*}dependency")
        self.assertCountEqual(
            [(d.findtext("{*}artifactId"), d.findtext("{*}scope", "compile")) for d in dependencies],
            [(d.name, "test" if d.parent.name == "tests" else "compile") for d in BUNDLES])

    def test_pde_and_maven_use_bnd(self):
        self.assertTrue(BUNDLES)
        for folder in BUNDLES:
            self.assertFalse((folder / "META-INF/MANIFEST.MF").exists(), folder)
            project = ET.parse(folder / ".project")
            self.assertIn("org.eclipse.pde.BndNature", [n.text for n in project.findall("natures/nature")])
            self.assertIn("org.eclipse.pde.BndBuilder", [n.text for n in project.findall("buildSpec/buildCommand/name")])
            instructions = (folder / "pde.bnd").read_text(encoding="utf-8")
            self.assertIn("-include: ../../releng/common.bnd", instructions)
            self.assertIn("Bundle-Version: 0.0.0.qualifier", instructions)
            pom = ET.parse(folder / "pom.xml")
            self.assertEqual(pom.findtext("{*}artifactId"), folder.name)
            # -pl ... -am needs reactor edges before Tycho generates the manifests.
            required = next((line for line in instructions.splitlines() if line.startswith("Require-Bundle:")), "")
            internal = set(re.findall(r"dev\.kigo\.eclipse\.[\w.]+", required))
            declared = {d.text for d in pom.findall("{*}dependencies/{*}dependency/{*}artifactId")
                        if d.text.startswith("dev.kigo.eclipse.")}
            self.assertEqual(internal, declared, folder)

    def test_pde_target_supplies_bnd_build_path(self):
        target = ET.parse(ROOT / "releng/dev.kigo.eclipse.target/eclipse.target")
        units = {unit.get("id") for unit in target.findall("locations/location/unit")}
        annotations = {"org.osgi.annotation.bundle", "org.osgi.annotation.versioning",
                       "org.osgi.service.component.annotations", "org.osgi.service.metatype.annotations"}
        self.assertFalse(annotations - units, annotations - units)

    def test_feature_references_use_reactor_versions(self):
        for path in ROOT.glob("features/*/feature.xml"):
            feature = ET.parse(path).getroot()
            self.assertEqual(feature.get("version"), "0.0.0.qualifier", path)
            for plugin in feature.findall("plugin"):
                self.assertEqual(plugin.get("version"), "0.0.0", path)


class VersionIntegrationTest(unittest.TestCase):
    def test_generated_manifests_and_eclipse_resources(self):
        for folder in BUNDLES:
            classes = folder / "target/classes"
            manifest = classes / "META-INF/MANIFEST.MF"
            headers = BytesParser().parsebytes(manifest.read_bytes())
            self.assertEqual(headers["Bundle-Version"], BASE + ".qualifier", folder)
            self.assertEqual(headers["Bundle-SymbolicName"].split(";")[0], folder.name)
            self.assertEqual(headers["Bundle-ManifestVersion"], "2", folder)
            self.assertEqual(headers["Bundle-RequiredExecutionEnvironment"], "JavaSE-21", folder)
            if (folder / "plugin.xml").exists():
                self.assertEqual((classes / "plugin.xml").read_bytes(), (folder / "plugin.xml").read_bytes())

    def test_update_site_contains_one_build(self):
        archives = list((SITE / "target").glob("*.zip"))
        self.assertEqual(len(archives), 1, "Run clean verify first")
        qualifier = "release" if TAG else r"[0-9]{17}"
        pattern = rf"kigo-eclipse-plugins-({re.escape(BASE)}\.{qualifier})\.zip"
        match = re.fullmatch(pattern, archives[0].name)
        self.assertIsNotNone(match, archives[0].name)
        version = match.group(1)
        with ZipFile(archives[0]) as site:
            expected = [f"plugins/{d.name}_{version}.jar" for d in BUNDLES if d.parent.name == "bundles"]
            expected.extend(f"features/{p.parent.name}_{version}.jar" for p in ROOT.glob("features/*/feature.xml"))
            self.assertCountEqual([p for p in site.namelist() if p.startswith(("plugins/", "features/"))
                                   and p.endswith(".jar")], expected)
            with ZipFile(BytesIO(site.read("content.jar"))) as content:
                repo = ET.fromstring(content.read("content.xml"))
            self.assertEqual(repo.get("name"), "Kigo Eclipse Plug-ins " + version)
            units = {iu.get("id"): iu for iu in repo.findall("units/unit")}
            for feature in ET.parse(SITE / "category.xml").findall("feature"):
                name = feature.get("id")
                group = units[name + ".feature.group"]
                self.assertEqual(group.get("version"), version)
                self.assertEqual(group.find("update").get("range"), f"[0.0.0,{version})")
                with ZipFile(BytesIO(site.read(f"features/{name}_{version}.jar"))) as jar:
                    xml = ET.fromstring(jar.read("feature.xml"))
                self.assertEqual(xml.get("version"), version)
                for plugin in xml.findall("plugin"):
                    bundle = plugin.get("id")
                    self.assertEqual(plugin.get("version"), version, bundle)
                    self.assertEqual(units[bundle].get("version"), version, bundle)
                    with ZipFile(BytesIO(site.read(f"plugins/{bundle}_{version}.jar"))) as jar:
                        headers = BytesParser().parsebytes(jar.read("META-INF/MANIFEST.MF"))
                        source = ROOT / "bundles" / bundle / "plugin.xml"
                        if source.exists():
                            self.assertEqual(jar.read("plugin.xml"), source.read_bytes())
                    self.assertEqual(headers["Bundle-Version"], version, bundle)


if __name__ == "__main__":
    unittest.main()
