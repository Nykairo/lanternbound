#!/usr/bin/env python3
"""Downloads Fabric API, Sodium and Iris from Modrinth into a folder, for the run that checks
Lanternbound gets along with them. The versions are a set that works together, taken from a
real SkyBlock instance (the newest of each do not always agree with each other).

    python3 tools/ci/fetch-pack.py build/pack-mods
"""
import json
import os
import sys
import urllib.parse
import urllib.request

PACK = {
    "fabric-api": "fabric-api-0.161.0+26.2.jar",
    "sodium": "sodium-fabric-0.9.2+mc26.2.jar",
    "iris": "iris-fabric-1.11.4+mc26.2.jar",
}
AGENT = "Nykairo/lanternbound CI (https://github.com/Nykairo/lanternbound)"


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": AGENT})
    with urllib.request.urlopen(req, timeout=30) as r:
        return r.read()


def minecraft_version():
    for line in open("gradle.properties", encoding="utf-8"):
        if line.startswith("minecraft_version="):
            return line.split("=", 1)[1].strip()
    raise SystemExit("no minecraft_version in gradle.properties")


def main(folder):
    mc = minecraft_version()
    os.makedirs(folder, exist_ok=True)
    query = urllib.parse.urlencode({"loaders": json.dumps(["fabric"]), "game_versions": json.dumps([mc])})
    for project, filename in PACK.items():
        versions = json.loads(get("https://api.modrinth.com/v2/project/%s/version?%s" % (project, query)))
        jar = next((f for v in versions for f in v["files"] if f["filename"] == filename), None)
        if jar is None:
            raise SystemExit("%s has no %s for Minecraft %s" % (project, filename, mc))
        path = os.path.join(folder, filename)
        with open(path, "wb") as out:
            out.write(get(jar["url"]))
        print("%s -> %s" % (project, path))


if __name__ == "__main__":
    main(sys.argv[1])
