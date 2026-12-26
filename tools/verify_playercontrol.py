"""Check the public API and Mixin targets used by PlayerControl++ 2.2 release JARs."""

import argparse
import json
import os
import re
import subprocess
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
BUILD = ROOT / "build"
GRADLE_HOME = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
CACHE = GRADLE_HOME / "caches/modules-2/files-2.1/org.ow2.asm"


def classpath():
    versions = []
    for folder in (CACHE / "asm").glob("*"):
        if re.fullmatch(r"9\.\d+(?:\.\d+)?", folder.name):
            version = tuple(map(int, folder.name.split(".")))
            if version >= (9, 8):
                versions.append(version)
    for parts in sorted(versions, reverse=True):
        version = ".".join(map(str, parts))
        jars = [
            next((CACHE / name / version).glob(f"*/{name}-{version}.jar"), None)
            for name in ("asm", "asm-tree")
        ]
        if all(jars):
            return os.pathsep.join(map(str, jars))
    raise SystemExit("ASM >=9.8 required. Supply asm and asm-tree using --asm.")


def metadata(path):
    with ZipFile(path) as jar:
        return json.loads(jar.read("fabric.mod.json"))


def binary_jars(directory):
    for path in sorted(directory.rglob("*.jar")):
        if not path.name.endswith(("-sources.jar", "-dev.jar", "-javadoc.jar")):
            yield path


def providers(directory):
    result = {}
    for jar in binary_jars(directory):
        meta = metadata(jar)
        if meta["id"] != "litematlist":
            continue
        versions = re.findall(r"\d+(?:\.\d+)+", jar.stem.split("-mc")[-1])
        for version in versions:
            if version in result:
                raise SystemExit(f"Ambiguous provider for {version} in {directory}")
            result[version] = jar
    if not result:
        raise SystemExit(f"No LitematList releases found in {directory}")
    return result


def consumers(directory):
    result = {}
    for jar in binary_jars(directory):
        if metadata(jar)["id"] != "playercontrolpp":
            continue
        with ZipFile(jar) as archive:
            config = json.loads(archive.read("playercontrolpp.mixins.json"))
            for mixin in ("RawMaterialScreenMixin", "LitematListIntegrationImpl"):
                name = "compat.litematlist." + mixin
                entry = (config["package"] + "." + name).replace(".", "/") + ".class"
                if name not in config["client"] or entry not in archive.namelist():
                    raise SystemExit(f"Missing client mixin {name} in {jar}")
        version = jar.stem.split("-mc")[-1].removesuffix("-SNAPSHOT")
        if version in result:
            raise SystemExit(f"Duplicate PlayerControl++ jar for {version}")
        result[version] = jar
    if not result:
        raise SystemExit(f"No PlayerControl++ releases in {directory}")
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("playercontrol", type=Path, help="Directory of PlayerControl++ JARs")
    parser.add_argument("--asm", help="Classpath containing ASM and ASM Tree (9.8 or later)")
    args = parser.parse_args()
    asm = args.asm or classpath()
    classes = BUILD / "playercontrol-check"
    classes.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        ["javac", "-encoding", "UTF-8", "-cp", asm, "-d", classes, HERE / "CheckPlayerControl.java"],
        check=True,
    )

    clients = consumers(args.playercontrol)
    releases = providers(BUILD / "libs")
    pairs = {}
    for version, client in clients.items():
        if version not in releases:
            raise SystemExit(f"No matching LitematList JAR for Minecraft {version}")
        pairs["linkage/" + version] = client, releases[version]
    for jar in sorted(set(releases.values())):
        pairs["selection/" + jar.stem.split("-mc")[-1]] = "--independent", jar

    command = ["java", "-cp", str(classes) + os.pathsep + asm, "CheckPlayerControl"]
    for label, pair in pairs.items():
        command.extend((label, *pair))
    run = subprocess.run(command, stdout=subprocess.PIPE, text=True, encoding="utf-8", check=True)
    report = BUILD / "reports/playercontrol-abi.txt"
    report.parent.mkdir(parents=True, exist_ok=True)
    report.write_text(run.stdout, encoding="utf-8")
    failures = 0
    checked = set()
    for line in run.stdout.splitlines():
        if line.startswith("RESULT "):
            _, label, count, errors = line.split()
            checked.add(label)
            failures += int(errors)
            print(f"{label}: {count} checks, {errors} errors")
        elif line.startswith("  ERROR"):
            print(line)
    if checked != pairs.keys():
        raise SystemExit("Incomplete linkage report")
    print(f"{len(pairs)} pairs, {failures} linkage errors. Report: {report}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
