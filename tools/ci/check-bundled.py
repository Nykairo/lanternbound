#!/usr/bin/env python3
"""Checks that the mod jar carries everything it depends on, apart from Minecraft, Java and
Fabric Loader: every "depends" entry of the mod and of each jar nested inside it has to be
provided by one of the nested jars. Prints what is inside either way.

    python3 tools/ci/check-bundled.py build/libs/lanternbound-1.1.0+26.2.jar
"""
import io
import json
import sys
import zipfile

BUILT_IN = {"minecraft", "java", "fabricloader", "fabric-loader"}


def mod_json(archive):
    return json.loads(archive.read("fabric.mod.json").decode("utf-8"))


def depends(meta):
    deps = meta.get("depends", {})
    return sorted(deps) if isinstance(deps, dict) else sorted(d if isinstance(d, str) else d.get("id") for d in deps)


def main(path):
    outer = zipfile.ZipFile(path)
    top = mod_json(outer)
    provided = {}
    needs = {top["id"]: depends(top)}
    for entry in top.get("jars", []):
        inner = zipfile.ZipFile(io.BytesIO(outer.read(entry["file"])))
        meta = mod_json(inner)
        for mod_id in [meta["id"]] + list(meta.get("provides", [])):
            provided[mod_id] = "%s %s" % (meta["id"], meta["version"])
        needs[meta["id"]] = depends(meta)

    print("inside %s:" % path.split("/")[-1])
    for mod_id in sorted(set(provided.values())):
        print("  %s" % mod_id)
    missing = []
    for who, deps in sorted(needs.items()):
        for dep in deps:
            if dep not in BUILT_IN and dep not in provided:
                missing.append("%s needs %s" % (who, dep))
    if missing:
        print("missing from the jar:")
        for line in missing:
            print("  " + line)
        return 1
    print("everything %s depends on is inside it" % top["id"])
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
