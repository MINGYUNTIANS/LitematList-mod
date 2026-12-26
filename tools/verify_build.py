"""Verify the distribution JAR for every Gradle target without starting a game client."""

import argparse
import json
import struct
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
LANGUAGES = ("en_us", "zh_cn", "zh_hk", "zh_tw")


def properties(path):
    values = {}
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        if line.strip() and not line.lstrip().startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            values[key.strip()] = value.strip()
    return values


def check(condition, message):
    if not condition:
        raise ValueError(message)


def verify_jar(path, target, version):
    with ZipFile(path) as jar:
        check(jar.testzip() is None, f"Corrupt archive {path}")
        names = set(jar.namelist())
        metadata = json.loads(jar.read("fabric.mod.json"))
        mixins = json.loads(jar.read("litematlist.mixins.json"))
        check(metadata["version"] == version, "Unexpected mod version")
        check(metadata["depends"]["minecraft"] == target["minecraft_dependency"], "Wrong MC range")
        check(metadata["environment"] == "client", "Expected a client-only mod")
        classes = [name for entries in metadata["entrypoints"].values() for name in entries]
        classes.extend(mixins["package"] + "." + name for name in mixins["client"])
        classes.extend([mixins["plugin"], "com.litematlist.api.LitematListAPI"])
        for name in classes:
            check(name.replace(".", "/") + ".class" in names, f"Missing {name}")
        java = int(metadata["depends"]["java"].removeprefix(">="))
        check(mixins["compatibilityLevel"] == f"JAVA_{java}", "Inconsistent Mixin level")
        for name in names:
            if name.startswith("com/litematlist/") and name.endswith(".class"):
                major = struct.unpack_from(">H", jar.read(name), 6)[0]
                check(major == java + 44, f"Incorrect bytecode version in {name}")
                check(not name.endswith("Regression.class"), f"Packaged test {name}")
        if "accessWidener" in metadata:
            jar.getinfo(metadata["accessWidener"])
        for nested in metadata["jars"]:
            jar.getinfo(nested["file"])
        check(any("pinyin4j" in item["file"] for item in metadata["jars"]), "Missing pinyin4j")
        for lang in LANGUAGES:
            translations = json.loads(jar.read(f"assets/litematlist/lang/{lang}.json"))
            for key in ("preview.fill.save_failed", "message.pcp_upload_success"):
                check("litematlist." + key in translations, f"Missing {key} for {lang}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--release", action="store_true", help="Expect release filenames")
    args = parser.parse_args()
    props = properties(ROOT / "gradle.properties")
    version = props["mod_version"]
    targets = json.loads((ROOT / "settings.json").read_text(encoding="utf-8"))["versions"]
    jars = ROOT / "build/libs"
    check(len(list(jars.glob("*.jar"))) == len(targets) > 0, "Wrong number of distribution jars")
    suffix = "" if args.release else "-SNAPSHOT"
    for node in targets:
        target = properties(ROOT / "versions" / node / "gradle.properties")
        mc = target.get("minecraft_artifact_version", target["minecraft_version"])
        path = jars / f"{props['archives_base_name']}-v{version}-mc{mc}{suffix}.jar"
        print(f"Checking {path.name}")
        verify_jar(path, target, version)


if __name__ == "__main__":
    main()
