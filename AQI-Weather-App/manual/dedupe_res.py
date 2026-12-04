#!/usr/bin/env python3
"""Remove duplicate values-resources from library res dirs.

AGP's resource merger deduplicates <string>/<plurals>/<string-array> entries
across libraries before aapt2 link (higher-priority library wins). Some Compose
AARs (e.g. foundation) embed copies of ui's strings with stale translations,
which makes raw aapt2 link fail with 'conflicting value'. This script mirrors
the merger: ui-android wins; same-named entries are stripped from every other
library's values files (per configuration directory).

Usage: dedupe_res.py <extracted_dir>
"""
import os, re, sys

extracted = sys.argv[1]
WINNER = "ui-android-1.9.3"
ELEMENTS = ["string", "plurals", "string-array", "integer-array", "array"]

def names_in(path):
    if not os.path.isfile(path):
        return set()
    text = open(path, encoding="utf-8", errors="replace").read()
    out = set()
    for el in ELEMENTS:
        for m in re.finditer(rf"<{el}\s[^>]*?\bname=\"([^\"]+)\"", text):
            out.add((el, m.group(1)))
    return out

def strip_from(path, dupes):
    if not dupes or not os.path.isfile(path):
        return 0
    text = open(path, encoding="utf-8", errors="replace").read()
    removed = 0
    for el, name in sorted(dupes):
        # Self-closing or block element
        pat = re.compile(
            rf"[ \t]*<{el}\s[^>]*?\bname=\"{re.escape(name)}\"[^>]*(/>|>.*?</{el}>)\s*\n?",
            re.DOTALL,
        )
        text, n = pat.subn("", text)
        removed += n
    if removed:
        open(path, "w", encoding="utf-8").write(text)
    return removed

winner_res = os.path.join(extracted, WINNER, "res")
total = 0
for lib in sorted(os.listdir(extracted)):
    if lib == WINNER:
        continue
    res = os.path.join(extracted, lib, "res")
    if not os.path.isdir(res):
        continue
    for cfg in os.listdir(res):
        if not cfg.startswith("values"):
            continue
        wfile = os.path.join(winner_res, cfg, f"{cfg}.xml")
        lfile = os.path.join(res, cfg, f"{cfg}.xml")
        dupes = names_in(wfile) & names_in(lfile)
        total += strip_from(lfile, dupes)
print(f"dedupe: removed {total} duplicate values entries (ui-android wins)")
