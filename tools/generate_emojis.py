#!/usr/bin/env python3
"""Generate the emoji packs that ship with the mod.

A pack is a single json file that maps an emoji name to its definition:

    {"thumbsup": {"group": "People & Body", "keys": [":thumbsup:"], "api": "apple"}}

The names and categories come from the emoji-datasource list, the images from the
per style asset folders on jsDelivr. A definition only stores the file name of the
image, the mod builds the full url from it, so the packs stay small.

Usage:
    python3 tools/generate_emojis.py               # write every style pack
    python3 tools/generate_emojis.py --per-style 500
    python3 tools/generate_emojis.py --clean       # drop old generated packs first
"""

import argparse
import json
import pathlib
import re
import urllib.request

DATASOURCE_URL = "https://cdn.jsdelivr.net/npm/emoji-datasource@15.1.2/emoji.json"
JSDELIVR_LIST_URL = "https://data.jsdelivr.com/v1/packages/%s?structure=flat"
GITHUB_TREE_URL = "https://api.github.com/repos/%s/git/trees/master?recursive=1"
STYLES = [
    ("twemoji", JSDELIVR_LIST_URL % "gh/twitter/twemoji@14.0.2", "/assets/72x72/", "jsdelivr"),
    ("apple", JSDELIVR_LIST_URL % "npm/emoji-datasource-apple@15.1.2", "/img/apple/64/", "apple"),
    ("google", JSDELIVR_LIST_URL % "npm/emoji-datasource-google@15.1.2", "/img/google/64/", "google"),
    ("twitter", JSDELIVR_LIST_URL % "npm/emoji-datasource-twitter@15.1.2", "/img/twitter/64/", "twitter"),
    ("facebook", JSDELIVR_LIST_URL % "npm/emoji-datasource-facebook@15.1.2", "/img/facebook/64/", "facebook"),
    ("openmoji", GITHUB_TREE_URL % "hfg-gmuend/openmoji", "color/72x72/", "openmoji"),
]
DEFAULT_OUTPUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/emojiful/emoji"
SKIPPED_CATEGORIES = {"Component", "Skin Tone"}
MAX_EXTRA_KEYS = 2


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 emojiful-generator"})
    with urllib.request.urlopen(request) as response:
        return json.load(response)


def asset_names(url, directory):
    """File names of one style, either from the jsDelivr api or from a GitHub tree listing."""
    payload = fetch(url)
    names = [file["name"] for file in payload["files"]] if "files" in payload else [
        entry["path"] for entry in payload["tree"]
    ]
    return {
        name[len(directory) : -len(".png")]
        for name in names
        if name.startswith(directory) and name.endswith(".png")
    }


def code_point_variants(entry):
    """The styles name their files differently: lowercase hex, uppercase hex, with and without FE0F."""
    unified = entry.get("unified") or ""
    if not unified:
        return []
    lower = unified.lower()
    upper = unified.upper()
    return [lower, upper, lower.replace("-fe0f", ""), upper.replace("-fe0f", "")]


def pick_asset(entry, assets):
    for variant in code_point_variants(entry):
        if variant in assets:
            return variant
    return None


def entries_by_style(entries, assets):
    picked = []
    for entry in entries:
        aliases = [alias for alias in (entry.get("short_names") or []) if alias]
        category = entry.get("category") or "General"
        if not aliases or category in SKIPPED_CATEGORIES:
            continue
        asset = pick_asset(entry, assets)
        if asset is None:
            continue
        picked.append((category, entry.get("sort_order") or 0, aliases, asset))
    picked.sort(key=lambda item: (item[0], item[1], item[2][0]))
    return picked


def safe_file_name(name):
    cleaned = re.sub(r"[^a-z0-9]+", "_", name.lower()).strip("_")
    return cleaned or "misc"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--per-style", type=int, default=2000, help="maximum definitions per pack")
    parser.add_argument("--output", type=pathlib.Path, default=DEFAULT_OUTPUT)
    parser.add_argument("--source", default=DATASOURCE_URL, help="emoji list to read")
    parser.add_argument("--clean", action="store_true", help="delete previously generated packs first")
    args = parser.parse_args()

    entries = fetch(args.source)
    args.output.mkdir(parents=True, exist_ok=True)
    if args.clean:
        for stale in list(args.output.glob("*.pack.json")) + list(args.output.glob("*/*.pack.json")) + list(
            args.output.glob("twemoji_*.json")
        ):
            stale.unlink()
        for empty in list(args.output.glob("*/")):
            if not any(empty.iterdir()):
                empty.rmdir()

    used = set()
    total = 0
    packs = 0
    for slug, url, directory, api in STYLES:
        assets = asset_names(url, directory)
        by_group = {}
        count = 0
        for category, _, aliases, asset in entries_by_style(entries, assets):
            if count >= args.per_style:
                break
            name = next((alias for alias in aliases if alias not in used), None)
            if name is None:
                name = aliases[0] + "_" + slug
            keys = [":" + name + ":"]
            if name in aliases:
                for alias in aliases:
                    if alias != name and alias not in used and len(keys) <= MAX_EXTRA_KEYS:
                        keys.append(":" + alias + ":")
            used.add(name)
            used.update(key[1:-1] for key in keys)
            by_group.setdefault(category, {})[name] = {
                "group": category,
                "keys": keys,
                "api": api,
                "location": asset,
            }
            count += 1
        style_dir = args.output / slug
        style_dir.mkdir(parents=True, exist_ok=True)
        for category, pack in sorted(by_group.items()):
            path = style_dir / (safe_file_name(category) + ".pack.json")
            path.write_text(json.dumps(pack, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            packs += 1
        print("%-10s %5d definitions in %d packs" % (slug, count, len(by_group)))
        total += count

    print("wrote %d emoji definitions in %d packs to %s" % (total, packs, args.output))


if __name__ == "__main__":
    main()
