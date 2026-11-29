#!/usr/bin/env python3
"""Downloads the newest Fabric API, Sodium and Iris for this Minecraft version from Modrinth
into a mods folder, for the run that checks Lanternbound gets along with them.

    python3 tools/ci/fetch-pack.py build/with-pack/mods
"""
import json
import os
import sys
import urllib.parse
import urllib.request

PROJECTS = ["fabric-api", "sodium", "iris"]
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
    for project in PROJECTS:
        versions = json.loads(get("https://api.modrinth.com/v2/project/%s/version?%s" % (project, query)))
        if not versions:
            raise SystemExit("%s has nothing for Minecraft %s" % (project, mc))
        newest = versions[0]
        jar = next(f for f in newest["files"] if f.get("primary")) if any(f.get("primary") for f in newest["files"]) else newest["files"][0]
        path = os.path.join(folder, jar["filename"])
        with open(path, "wb") as out:
            out.write(get(jar["url"]))
        print("%s %s -> %s" % (project, newest["version_number"], path))


if __name__ == "__main__":
    main(sys.argv[1])
