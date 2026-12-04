#!/usr/bin/env python3
"""Download all AAR/JAR dependencies for the manual (no-Gradle) build."""
import os, subprocess, sys

BASE = os.path.dirname(os.path.abspath(__file__))
DEPS = os.path.join(BASE, "deps")
os.makedirs(DEPS, exist_ok=True)

GOOGLE = "https://dl.google.com/dl/android/maven2"
CENTRAL = "https://repo.maven.apache.org/maven2"

# (repo, group, artifact, version, ext)
ARTIFACTS = [
    (GOOGLE, "androidx.compose.runtime", "runtime-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.runtime", "runtime-saveable-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.runtime", "runtime-retain-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.ui", "ui-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.ui", "ui-graphics-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.ui", "ui-text-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.ui", "ui-unit-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.ui", "ui-geometry-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.ui", "ui-util-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.foundation", "foundation-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.foundation", "foundation-layout-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.animation", "animation-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.animation", "animation-core-android", "1.12.1", "aar"),
    (GOOGLE, "androidx.compose.material", "material-ripple-android", "1.9.3", "aar"),
    (GOOGLE, "androidx.compose.material", "material-icons-core-android", "1.9.3", "aar"),
    (GOOGLE, "androidx.compose.material", "material-icons-extended-android", "1.9.3", "aar"),
    (GOOGLE, "androidx.compose.material3", "material3-android", "1.4.0", "aar"),
    (GOOGLE, "androidx.annotation", "annotation-jvm", "1.9.1", "jar"),
    (GOOGLE, "androidx.collection", "collection-jvm", "1.7.0", "jar"),
    (GOOGLE, "androidx.core", "core-android", "1.17.0", "aar"),
    (GOOGLE, "androidx.core", "core-ktx", "1.17.0", "aar"),
    (GOOGLE, "androidx.activity", "activity", "1.12.4", "aar"),
    (GOOGLE, "androidx.activity", "activity-ktx", "1.12.4", "aar"),
    (GOOGLE, "androidx.activity", "activity-compose", "1.12.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-common", "2.9.4", "jar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-common-jvm", "2.9.4", "jar"),
    (GOOGLE, "androidx.navigationevent", "navigationevent-android", "1.0.2", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-runtime-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-runtime-ktx-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-runtime-compose-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-viewmodel-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-viewmodel-ktx-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-viewmodel-compose-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-viewmodel-savedstate-android", "2.9.4", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-process", "2.9.4", "aar"),
    (GOOGLE, "androidx.savedstate", "savedstate-android", "1.3.3", "aar"),
    (GOOGLE, "androidx.savedstate", "savedstate-ktx", "1.3.3", "aar"),
    (GOOGLE, "androidx.arch.core", "core-common", "2.2.0", "jar"),
    (GOOGLE, "androidx.arch.core", "core-runtime", "2.2.0", "aar"),
    (GOOGLE, "androidx.startup", "startup-runtime", "1.1.1", "aar"),
    (GOOGLE, "androidx.tracing", "tracing", "1.2.0", "aar"),
    (GOOGLE, "androidx.versionedparcelable", "versionedparcelable", "1.1.1", "aar"),
    (GOOGLE, "androidx.graphics", "graphics-core-android", "1.0.3", "aar"),
    (GOOGLE, "androidx.graphics", "graphics-shapes-android", "1.0.1", "aar"),
    (GOOGLE, "androidx.graphics", "graphics-path", "1.0.1", "aar"),
    (GOOGLE, "androidx.emoji2", "emoji2-android", "1.5.0", "aar"),
    (GOOGLE, "androidx.profileinstaller", "profileinstaller", "1.4.1", "aar"),
    (GOOGLE, "androidx.concurrent", "concurrent-futures", "1.1.0", "jar"),
    # --- Transitive deps MISSED in v1.0 (found by the v1.1 crash audit; Gradle
    # would have resolved all of these automatically). Their absence caused
    # NoClassDefFoundError on the setContent path -> crash on launch. ---
    (GOOGLE, "androidx.customview", "customview-poolingcontainer", "1.0.0", "aar"),
    (GOOGLE, "androidx.core", "core-viewtree", "1.0.0", "aar"),
    (GOOGLE, "androidx.interpolator", "interpolator", "1.0.0", "aar"),
    (GOOGLE, "androidx.navigationevent", "navigationevent-compose-android", "1.0.2", "aar"),
    (GOOGLE, "androidx.savedstate", "savedstate-compose-android", "1.3.3", "aar"),
    (GOOGLE, "androidx.lifecycle", "lifecycle-livedata-core", "2.9.4", "aar"),
    (CENTRAL, "com.google.guava", "listenablefuture", "1.0", "jar"),
    # --- v2.3: window (compose-ui 1.12 foldables integration), tracing-ktx
    # (haze-utils dep) and HAZE 2.1.0 — the real backdrop-blur/refraction/
    # specular glass. Haze 2.x requires compose-ui 1.10+ APIs (LayerOutsets,
    # GraphicsLayer.setOutsets, UnplacedAwareModifierNode), which is why the
    # compose core above moved 1.9.3 -> 1.12.1. ---
    (GOOGLE, "androidx.window", "window", "1.5.0", "aar"),
    (GOOGLE, "androidx.window", "window-core-android", "1.5.0", "aar"),
    (GOOGLE, "androidx.tracing", "tracing-ktx", "2.0.5", "aar"),
    (CENTRAL, "dev.chrisbanes.haze", "haze-android", "2.1.0", "aar"),
    (CENTRAL, "dev.chrisbanes.haze", "haze-glass-android", "2.1.0", "aar"),
    (CENTRAL, "dev.chrisbanes.haze", "haze-utils-android", "2.1.0", "aar"),
    (CENTRAL, "org.jetbrains.kotlin", "kotlin-stdlib", "2.4.21", "jar"),
    (CENTRAL, "org.jetbrains.kotlinx", "kotlinx-coroutines-core-jvm", "1.10.2", "jar"),
    (CENTRAL, "org.jetbrains.kotlinx", "kotlinx-coroutines-android", "1.10.2", "jar"),
    (CENTRAL, "org.jetbrains", "annotations", "23.0.0", "jar"),
    (CENTRAL, "org.jspecify", "jspecify", "1.0.0", "jar"),
    # Build-time only:
    (CENTRAL, "org.jetbrains.kotlin", "kotlin-compiler-embeddable", "2.4.20", "jar"),
    (CENTRAL, "org.jetbrains.kotlin", "compose-compiler-plugin", "2.4.20", "jar"),
]

fail = []
for repo, group, art, ver, ext in ARTIFACTS:
    path = f"{group.replace('.', '/')}/{art}/{ver}/{art}-{ver}.{ext}"
    out = os.path.join(DEPS, f"{art}-{ver}.{ext}")
    if os.path.exists(out) and os.path.getsize(out) > 1000:
        print(f"cached {art}-{ver}.{ext}")
        continue
    r = subprocess.run(["curl", "-sL", "-o", out, "-w", "%{http_code}", f"{repo}/{path}"],
                       capture_output=True, text=True)
    code = r.stdout.strip()
    size = os.path.getsize(out) if os.path.exists(out) else 0
    print(f"{code} {size:>9} {art}-{ver}.{ext}")
    if code != "200" or size < 500:
        fail.append(f"{group}:{art}:{ver}.{ext} -> HTTP {code}, {size}B")
        if os.path.exists(out):
            os.remove(out)

print("\nFAILURES:" if fail else "\nALL OK")
for f in fail:
    print(" -", f)
sys.exit(1 if fail else 0)
