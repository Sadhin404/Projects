#!/usr/bin/env python3
"""Generate library R.java files from the final aapt2 symbol table.

Usage: gen_lib_r.py <final_symbols_R.txt> <extracted_dir> <out_src_dir>
For every extracted AAR with an R.txt and a package (from its AndroidManifest),
emit <pkg>/R.java containing that library's symbols with the FINAL ids taken
from the linked symbol table (this is what AGP does per-library).
"""
import os, re, sys
import xml.etree.ElementTree as ET

symbols_path, extracted_dir, out_dir = sys.argv[1], sys.argv[2], sys.argv[3]

# Parse final symbols: entries like
#   int attr foo 0x7f0300ab
#   int[] styleable Bar { 0x7f0300ab, 0x7f0300ac }
#   int styleable Bar_baz 0
final = {}          # (type, name) -> value string
final_styleable = {}  # name -> list of hex values
for line in open(symbols_path, encoding="utf-8", errors="replace"):
    line = line.strip()
    m = re.match(r"int\[\]\s+(\w+)\s+(\w+)\s+\{\s*([^}]*)\}", line)
    if m:
        typ, name, vals = m.groups()
        final_styleable[name] = [v.strip() for v in vals.split(",") if v.strip()]
        continue
    m = re.match(r"int\s+(\w+)\s+(\w+)\s+(0x[0-9a-fA-F]+|\d+)$", line)
    if m:
        typ, name, val = m.groups()
        final[(typ, name)] = val

count = 0
for name in sorted(os.listdir(extracted_dir)):
    d = os.path.join(extracted_dir, name)
    rtxt = os.path.join(d, "R.txt")
    man = os.path.join(d, "AndroidManifest.xml")
    if not (os.path.isfile(rtxt) and os.path.isfile(man)):
        continue
    try:
        pkg = ET.parse(man).getroot().get("package")
    except Exception:
        continue
    if not pkg:
        continue

    # Library's own symbols from its R.txt
    own = {}        # type -> {name: None}
    own_sty = {}    # name -> None
    own_sty_idx = {}  # (styleable_name, attr_name) -> None  (type 'styleable', name 'X_y')
    for line in open(rtxt, encoding="utf-8", errors="replace"):
        line = line.strip()
        m = re.match(r"int\[\]\s+(\w+)\s+(\w+)\s+\{", line)
        if m:
            own_sty[m.group(2)] = None
            continue
        m = re.match(r"int\s+(\w+)\s+(\w+)\s+", line)
        if m:
            own.setdefault(m.group(1), {})[m.group(2)] = None

    lines = [f"package {pkg};", "public final class R {"]
    emitted = False
    for typ in sorted(own):
        entries = []
        for sym in sorted(own[typ]):
            if typ == "styleable":
                continue
            val = final.get((typ, sym))
            if val is not None:
                entries.append(f"    public static final int {sym} = {val};")
        if entries:
            lines.append(f"  public static final class {typ} {{")
            lines.extend(entries)
            lines.append("  }")
            emitted = True
    if own_sty:
        lines.append("  public static final class styleable {")
        for sty in sorted(own_sty):
            vals = final_styleable.get(sty)
            if vals:
                arr = ", ".join(vals)
                lines.append(f"    public static final int[] {sty} = new int[] {{ {arr} }};")
                emitted = True
            # index constants: int styleable Sty_attr 0
            for sym in sorted(own.get("styleable", {})):
                if sym.startswith(sty + "_"):
                    v = final.get(("styleable", sym))
                    if v is not None:
                        lines.append(f"    public static final int {sym} = {v};")
                        emitted = True
        lines.append("  }")
    lines.append("}")
    if not emitted:
        continue
    out_path = os.path.join(out_dir, *pkg.split("."), "R.java")
    os.makedirs(os.path.dirname(out_path), exist_ok=True)
    with open(out_path, "w") as f:
        f.write("\n".join(lines) + "\n")
    count += 1

print(f"generated R.java for {count} libraries")
