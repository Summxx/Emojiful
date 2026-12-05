#!/usr/bin/env python3
"""Generate the emoji definitions that ship with the mod.

Two things are written:

* ``assets/emojiful/emoji/default.pack.json`` holds the 100 emojis every player gets.
* ``assets/emojiful/packs/<style>/<category>.pack.json`` holds the rest, split by style and
  category. They are not loaded from the jar, the pack browser copies the one that gets
  clicked into ``config/emojiful/packs`` and reloads the emojis.

A pack is a single json file that maps an emoji name to its definition:

    {"thumbsup": {"group": "People & Body", "keys": [":thumbsup:"], "api": "apple"}}

The names and categories come from the emoji-datasource list, the images from the per
style asset folders on jsDelivr. A definition only stores the file name of the image, the
mod builds the full url from it, so the packs stay small.

Usage:
    python3 tools/generate_emojis.py               # default pack and every style pack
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
DEFAULT_OUTPUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/emojiful"
DEFAULT_LIMIT = 100
MAX_EXTRA_KEYS = 2
SKIPPED_CATEGORIES = {"Component", "Skin Tone"}
CURATED = [
    "grinning", "smiley", "smile", "grin", "laughing", "sweat_smile", "joy", "rofl",
    "slightly_smiling_face", "upside_down_face", "wink", "blush", "innocent", "heart_eyes",
    "star_struck", "kissing_heart", "kissing", "relaxed", "stuck_out_tongue", "yum",
    "money_mouth_face", "hugs", "shushing_face", "thinking", "zipper_mouth_face", "neutral_face",
    "expressionless", "no_mouth", "smirk", "unamused", "roll_eyes", "grimacing", "relieved",
    "pensive", "sleepy", "sleeping", "mask", "nauseated_face", "sneezing_face", "hot_face",
    "cold_face", "woozy_face", "dizzy_face", "exploding_head", "partying_face", "sunglasses",
    "nerd_face", "confused", "worried", "frowning_face", "open_mouth", "hushed", "astonished",
    "flushed", "pleading_face", "frowning", "anguished", "fearful", "cold_sweat",
    "disappointed_relieved", "cry", "sob", "scream", "confounded", "persevere", "disappointed",
    "sweat", "weary", "tired_face", "yawning_face", "triumph", "rage", "angry", "heart",
    "orange_heart", "yellow_heart", "green_heart", "blue_heart", "purple_heart", "black_heart",
    "broken_heart", "thumbsup", "thumbsdown", "ok_hand", "clap", "wave", "pray", "muscle",
    "eyes", "fire", "sparkles", "tada", "100", "rocket", "star", "sunny", "rainbow",
    "warning", "x", "white_check_mark", "zap", "boom", "skull", "ghost", "alien",
]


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


def pretty(name):
    return " ".join(word.capitalize() for word in safe_file_name(name).split("_"))


def build_default(style_entries, api):
    """The 100 emojis that are always there, taken from the first style."""
    by_alias = {}
    for category, _, aliases, asset in style_entries:
        for alias in aliases:
            by_alias.setdefault(alias, (category, aliases, asset))
    pack = {}
    assets = set()
    for name in CURATED:
        if len(pack) >= DEFAULT_LIMIT:
            break
        entry = by_alias.get(name)
        if entry is None or entry[2] in assets:
            continue
        category, aliases, asset = entry
        keys = [":" + name + ":"]
        for alias in aliases:
            if alias != name and len(keys) <= MAX_EXTRA_KEYS:
                keys.append(":" + alias + ":")
        pack[name] = {"group": category, "keys": keys, "api": api, "location": asset}
        assets.add(asset)
    for category, _, aliases, asset in style_entries:
        if len(pack) >= DEFAULT_LIMIT:
            break
        if asset in assets or aliases[0] in pack:
            continue
        pack[aliases[0]] = {"group": category, "keys": [":" + aliases[0] + ":"], "api": api, "location": asset}
        assets.add(asset)
    return pack, assets


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--per-style", type=int, default=2000, help="maximum definitions per pack style")
    parser.add_argument("--output", type=pathlib.Path, default=DEFAULT_OUTPUT, help="the assets/emojiful folder")
    parser.add_argument("--source", default=DATASOURCE_URL, help="emoji list to read")
    parser.add_argument("--clean", action="store_true", help="delete previously generated packs first")
    args = parser.parse_args()

    entries = fetch(args.source)
    emoji_dir = args.output / "emoji"
    packs_dir = args.output / "packs"
    emoji_dir.mkdir(parents=True, exist_ok=True)
    packs_dir.mkdir(parents=True, exist_ok=True)
    if args.clean:
        stale = list(emoji_dir.glob("*.pack.json")) + list(emoji_dir.glob("*/*.pack.json"))
        stale += list(packs_dir.glob("*.pack.json")) + list(packs_dir.glob("*/*.pack.json"))
        for path in stale:
            path.unlink()
        for empty in list(emoji_dir.glob("*/")) + list(packs_dir.glob("*/")):
            if not any(empty.iterdir()):
                empty.rmdir()

    styles = []
    for slug, url, directory, api in STYLES:
        styles.append((slug, api, entries_by_style(entries, asset_names(url, directory))))

    default_pack, default_assets = build_default(styles[0][2], styles[0][1])
    (emoji_dir / "default.pack.json").write_text(
        json.dumps(default_pack, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )
    used = set(default_pack)
    for definition in default_pack.values():
        used.update(key[1:-1] for key in definition["keys"])
    print("default    %5d definitions" % len(default_pack))

    index = []
    total = len(default_pack)
    for slug, api, style_entries in styles:
        by_group = {}
        count = 0
        for category, _, aliases, asset in style_entries:
            if count >= args.per_style:
                break
            if slug == styles[0][0] and asset in default_assets:
                continue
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
        style_dir = packs_dir / slug
        style_dir.mkdir(parents=True, exist_ok=True)
        for category, pack in sorted(by_group.items()):
            file_name = safe_file_name(category) + ".pack.json"
            path = style_dir / file_name
            path.write_text(json.dumps(pack, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
            index.append(
                {
                    "name": pretty(slug) + " | " + category,
                    "file": slug + "-" + file_name,
                    "resource": "assets/emojiful/packs/" + slug + "/" + file_name,
                    "count": len(pack),
                }
            )
        print("%-10s %5d definitions in %d packs" % (slug, count, len(by_group)))
        total += count

    (packs_dir / "index.json").write_text(
        json.dumps({"packs": index}, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )
    print("wrote %d emoji definitions, %d packs in the browser index" % (total, len(index)))


if __name__ == "__main__":
    main()
