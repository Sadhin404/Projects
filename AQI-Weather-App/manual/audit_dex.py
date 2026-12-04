#!/usr/bin/env python3
"""DEX completeness audit (same method as the v1.1 forensic audit).

Parses every classes*.dex in an APK for the set of DEFINED class descriptors,
collects every class shipped by the dependency artifacts in manual/deps
(AAR classes.jar + AAR libs/*.jar + plain JARs), and reports any dependency
class that is not defined in the APK's dexes.

Usage: audit_dex.py <apk> <deps_dir>
Exit code 0 = zero missing classes.
"""
import io
import struct
import sys
import zipfile


def dex_defined_classes(data: bytes) -> set:
    """Return class descriptors defined by one .dex file's class_defs."""
    if data[:3] != b"dex":
        raise ValueError("not a dex file")
    (string_ids_size, string_ids_off) = struct.unpack_from("<II", data, 0x38)
    (type_ids_size, type_ids_off) = struct.unpack_from("<II", data, 0x40)
    (class_defs_size, class_defs_off) = struct.unpack_from("<II", data, 0x60)

    def read_string(idx: int) -> str:
        off = struct.unpack_from("<I", data, string_ids_off + idx * 4)[0]
        # uleb128 length prefix, then MUTF-8 bytes, NUL-terminated
        p = off
        while data[p] & 0x80:
            p += 1
        p += 1
        end = data.index(b"\x00", p)
        return data[p:end].decode("utf-8", "replace")

    types = []
    for i in range(type_ids_size):
        sidx = struct.unpack_from("<I", data, type_ids_off + i * 4)[0]
        types.append(read_string(sidx))

    defined = set()
    for i in range(class_defs_size):
        class_idx = struct.unpack_from("<I", data, class_defs_off + i * 32)[0]
        defined.add(types[class_idx])
    return defined


def dep_classes(deps_dir: str) -> dict:
    """Map class descriptor -> artifact that ships it, for every dep jar."""
    import os

    owner = {}
    for root, _dirs, files in os.walk(deps_dir):
        for f in files:
            if not (f.endswith(".jar") or f.endswith(".aar")):
                continue
            # Compile-time-only artifacts: build_manual.sh explicitly excludes
            # these from the classpath and the d8 inputs, so they are not
            # runtime dependencies and must not be audited as such.
            if "kotlin-compiler-embeddable" in f or "compose-compiler-plugin" in f:
                continue
            path = os.path.join(root, f)
            jars = []
            if f.endswith(".jar"):
                jars.append((f, path))
            else:  # AAR: classes.jar + libs/*.jar inside
                with zipfile.ZipFile(path) as z:
                    for n in z.namelist():
                        if n == "classes.jar" or (
                            n.startswith("libs/") and n.endswith(".jar")
                        ):
                            jars.append((f"{f}:{n}", z.read(n)))
            for label, src in jars:
                data = src if isinstance(src, bytes) else open(src, "rb").read()
                with zipfile.ZipFile(io.BytesIO(data)) as z:
                    for n in z.namelist():
                        if n.endswith(".class") and not n.startswith("META-INF/"):
                            desc = "L" + n[: -len(".class")] + ";"
                            owner.setdefault(desc, label)
    return owner


def main() -> int:
    apk_path, deps_dir = sys.argv[1], sys.argv[2]
    defined = set()
    with zipfile.ZipFile(apk_path) as z:
        dex_names = [n for n in z.namelist() if n.startswith("classes") and n.endswith(".dex")]
        for n in sorted(dex_names):
            d = dex_defined_classes(z.read(n))
            print(f"{n}: {len(d)} defined classes")
            defined |= d
    print(f"TOTAL defined in APK: {len(defined)}")

    deps = dep_classes(deps_dir)
    print(f"Dependency classes to check: {len(deps)}")
    missing = {c: a for c, a in deps.items() if c not in defined}
    if missing:
        print(f"MISSING: {len(missing)} dependency classes not defined in dex:")
        for c, a in sorted(missing.items()):
            print(f"  {c}  (from {a})")
        return 1
    print("MISSING: 0 — every dependency class is defined in the APK dexes.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
