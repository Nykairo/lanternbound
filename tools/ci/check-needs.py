#!/usr/bin/env python3
"""Checks that a mods folder with the mod and the jars it needs has everything all of them
depend on: every "depends" entry of each jar, and of the jars nested inside them, is there
and new enough. Minecraft, Java and Fabric Loader come from the launcher. Prints the list
of what is there either way.

    python3 tools/ci/check-needs.py build/libs/lanternbound-1.7.0+26.2.jar build/needs
"""
import glob
import io
import json
import os
import re
import sys
import zipfile

BUILT_IN = {"minecraft", "java", "fabricloader", "fabric-loader", "mixinextras"}


def mods(data, where, out):
    """A jar's own fabric.mod.json and those of the jars nested in it, however deep."""
    with zipfile.ZipFile(io.BytesIO(data)) as jar:
        if "fabric.mod.json" not in jar.namelist():
            return
        # some mods have line breaks inside their strings, which strict JSON does not allow
        meta = json.loads(jar.read("fabric.mod.json").decode("utf-8"), strict=False)
        out.append((meta, where))
        for entry in meta.get("jars", []):
            mods(jar.read(entry["file"]), "%s > %s" % (where, entry["file"].split("/")[-1]), out)


def numbers(version):
    return [int(n) for n in re.findall(r"\d+", version.split("+")[0].split("-")[0])]


def fits(version, wanted):
    """Only what the mods here use: "*", ">=x" and lists of those. Anything else is left to the loader."""
    for one in [wanted] if isinstance(wanted, str) else wanted:
        if one == "*":
            return True
        m = re.fullmatch(r">=\s*([^\s<>=]+)", one.strip())
        if not m or numbers(version) >= numbers(m.group(1)):
            return True
    return False


def main(jar, folder):
    found = []
    top = [jar] + sorted(glob.glob(os.path.join(folder, "*.jar")))
    for path in top:
        with open(path, "rb") as f:
            mods(f.read(), os.path.basename(path), found)
    there = {}
    for meta, _ in found:
        for mod_id in [meta["id"]] + list(meta.get("provides", [])):
            if mod_id not in there or numbers(meta["version"]) > numbers(there[mod_id]):
                there[mod_id] = meta["version"]
    print("in the mods folder:")
    for path in top:
        meta = next(m for m, where in found if where == os.path.basename(path))
        print("  %s %s (%.1f MB)" % (meta["id"], meta["version"], os.path.getsize(path) / 1e6))
    problems = []
    for meta, where in found:
        for dep, wanted in (meta.get("depends") or {}).items():
            if dep in BUILT_IN:
                continue
            if dep not in there:
                problems.append("%s (%s) needs %s" % (meta["id"], where, dep))
            elif not fits(there[dep], wanted):
                problems.append("%s (%s) needs %s %s, but this is %s" % (meta["id"], where, dep, wanted, there[dep]))
    if problems:
        print("missing:")
        for line in problems:
            print("  " + line)
        return 1
    print("nothing is missing")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1], sys.argv[2]))
