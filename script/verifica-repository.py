#!/usr/bin/env python3
# pianoB - Copyright (C) 2026 rorenzo. Free software under the GNU GPL v3 or later: see LICENSE.txt.
"""Checks of the repository that need no build (docs/progetto/test.md).

    python3 -I script/verifica-repository.py nomi          VER-002: no "Vinyl" shown to the user, no Vinyl URL
    python3 -I script/verifica-repository.py segreti       VER-003: no keys or ignored files in the Git index
    python3 -I script/verifica-repository.py dipendenze    VER-009: no abandoned library, no JitPack, no Jetifier
    python3 -I script/verifica-repository.py dipendenze --rete   VER-009 also against the latest stable releases
    python3 -I script/verifica-repository.py tutto         the three checks without network

Exit status 1 when a check finds something. Messages are in Italian, like the documents.
"""
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app/src/main/res"
JAVA = ROOT / "app/src/main/java"

# --- VER-002 -------------------------------------------------------------------------------------------------

# Strings that name Vinyl on purpose: credits of the original project (PB-004)
ALLOWED_STRING_NAMES = re.compile(r"^(about_pianob_origin|credits_vinyl_.*|credits_pianob_.*)$")
STRING = re.compile(r'<string name="([^"]+)"[^>]*>(.*?)</string>', re.S)
# Links that send the user to Vinyl as if it were this app (PB-005)
VINYL_URL = re.compile(r"https?://(?:github\.com/(?:VinylMusicPlayer|AdrienPoupa)/VinylMusicPlayer(?!/pull/|/issues/\d)"
                       r"|play\.google\.com/store/apps/details\?id=com\.poupa)")
# Files that may carry such links: the rendering of Vinyl's changelog, which links its pull requests
ALLOWED_URL_FILES = {"dialogs/MarkdownViewDialog.java"}
# User-visible literals left from Vinyl (file names, session names)
VINYL_LITERAL = re.compile(r'"(?:[^"\n]*vinylmusicplayer-[^"\n]*|VinylMusicPlayer)"')


def check_names():
    problems = []
    for strings in sorted(RES.glob("values*/strings.xml")):
        for name, value in STRING.findall(strings.read_text(encoding="utf-8")):
            if "vinyl" in value.lower() and not ALLOWED_STRING_NAMES.match(name):
                problems.append(f"{strings.relative_to(ROOT)}: la stringa {name} nomina Vinyl")
    for source in sorted(list(JAVA.rglob("*.java")) + list(JAVA.rglob("*.kt"))):
        rel = source.relative_to(JAVA / "com/poupa/vinylmusicplayer").as_posix()
        for number, line in enumerate(source.read_text(encoding="utf-8").splitlines(), 1):
            code = line.split("//", 1)[0] if "://" not in line else line
            if rel not in ALLOWED_URL_FILES and VINYL_URL.search(code) and not line.lstrip().startswith(("*", "//", "/*")):
                problems.append(f"{source.relative_to(ROOT)}:{number}: collegamento a Vinyl")
            if VINYL_LITERAL.search(code):
                problems.append(f"{source.relative_to(ROOT)}:{number}: testo di Vinyl visibile all'utente")
    for required in ["README.md", "LICENSE.txt", "PRIVACY.md", ".gitignore"]:
        if not (ROOT / required).is_file():
            problems.append(f"manca {required}")
    readme = (ROOT / "README.md").read_text(encoding="utf-8") if (ROOT / "README.md").is_file() else ""
    for needed in ["fork di [Vinyl Music Player]", "GNU General Public License v3", "Deploy:"]:
        if needed not in readme:
            problems.append(f"README.md non contiene «{needed}»")
    return problems


# --- VER-003 -------------------------------------------------------------------------------------------------

KEY_FILES = re.compile(r"(\.jks|\.keystore|upload-keystore\.properties|local\.properties)$")
KEY_TEXT = re.compile(r"(?i)(api[_-]?key|secret|password)\s*[=:]\s*[\"']?[A-Za-z0-9/+_-]{16,}")
# Text files where these words appear legitimately (documents, licences, strings of the app)
KEY_TEXT_SKIP = re.compile(r"(\.md|\.txt|\.xml|\.svg|\.png|\.jpg|\.webp|\.jar|\.yaml)$")


def git(*args):
    return subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True, check=True).stdout


def check_secrets():
    problems = []
    tracked = [f for f in git("ls-files", "-z").split("\0") if f]
    for name in tracked:
        if KEY_FILES.search(name):
            problems.append(f"{name}: file di chiavi o di configurazione locale nell'indice")
    ignored = [f for f in git("ls-files", "-z", "--cached", "--ignored", "--exclude-standard").split("\0") if f]
    for name in ignored:
        problems.append(f"{name}: escluso da .gitignore ma nell'indice")
    for name in tracked:
        path = ROOT / name
        if KEY_TEXT_SKIP.search(name) or not path.is_file() or path.stat().st_size > 2_000_000:
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        for number, line in enumerate(text.splitlines(), 1):
            if KEY_TEXT.search(line):
                problems.append(f"{name}:{number}: sembra una chiave o una password")
    return problems


# --- VER-009 -------------------------------------------------------------------------------------------------

# Abandoned libraries replaced under PB-048 / DEC-015
FORBIDDEN = [
    "com.afollestad.material-dialogs", "com.github.kabouzeid", "com.github.ksoichiro",
    "com.h6ah4i.android.widget.advrecyclerview", "com.heinrichreimersoftware", "me.zhanghai.android.materialprogressbar",
    "io.noties.markwon", "androidx.percentlayout", "com.github.VinylMusicPlayer",
]
CATALOG = ROOT / "gradle/libs.versions.toml"
GOOGLE = "https://dl.google.com/android/maven2/"
CENTRAL = "https://repo1.maven.org/maven2/"
PLUGINS = "https://plugins.gradle.org/m2/"
UNSTABLE = re.compile(r"(?i)(alpha|beta|rc|dev|snapshot|m\d|eap|-pre)")


def check_dependencies(online):
    problems = []
    catalog = CATALOG.read_text(encoding="utf-8")
    builds = "\n".join(p.read_text(encoding="utf-8") for p in [ROOT / "build.gradle", ROOT / "app/build.gradle", ROOT / "settings.gradle"])
    for forbidden in FORBIDDEN:
        if forbidden in catalog or forbidden in builds:
            problems.append(f"libreria abbandonata ancora dichiarata: {forbidden}")
    if "jitpack" in builds.lower():
        problems.append("il repository JitPack è ancora usato")
    props = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    if re.search(r"^\s*android\.enableJetifier\s*=\s*true", props, re.M):
        problems.append("Jetifier è acceso")
    if online:
        problems += check_latest(catalog)
    return problems


def latest(base, group, artifact):
    url = f"{base}{group.replace('.', '/')}/{artifact}/maven-metadata.xml"
    with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "pianoB-verifica"}), timeout=20) as answer:
        versions = re.findall(r"<version>([^<]+)</version>", answer.read().decode())
    stable = [v for v in versions if not UNSTABLE.search(v)]
    return stable[-1] if stable else None


def check_latest(catalog):
    problems = []
    versions = dict(re.findall(r'^(\S+)\s*=\s*"([^"]+)"', catalog.split("[libraries]")[0], re.M))
    modules = re.findall(r'module\s*=\s*"([^":]+):([^"]+)",\s*version(?:\.ref)?\s*=\s*"([^"]+)"', catalog)
    plugins = re.findall(r'^(\S+)\s*=\s*\{\s*id\s*=\s*"([^"]+)",\s*version\.ref\s*=\s*"([^"]+)"', catalog, re.M)
    kept = set(re.findall(r"#\s*kept:\s*(\S+)", catalog))  # «# kept: <name> <reason>» keeps an older version
    seen = set()
    for group, artifact, version in modules:
        current = versions.get(version, version)
        key = (group, artifact)
        if key in seen:
            continue
        seen.add(key)
        base = GOOGLE if group.startswith(("androidx.", "com.google.android", "com.android")) else CENTRAL
        try:
            newest = latest(base, group, artifact)
        except OSError as error:
            problems.append(f"{group}:{artifact}: versione più recente non letta ({error})")
            continue
        if newest and newest != current and artifact not in kept:
            problems.append(f"{group}:{artifact}: {current} nel catalogo, {newest} pubblicata")
    for name, plugin, ref in plugins:
        current = versions.get(ref, ref)
        if plugin == "com.android.application":
            group, artifact, base = "com.android.tools.build", "gradle", GOOGLE
        elif plugin.startswith("org.jetbrains.kotlin"):
            group, artifact, base = "org.jetbrains.kotlin", "kotlin-gradle-plugin", CENTRAL
        else:
            group, artifact, base = plugin, f"{plugin}.gradle.plugin", PLUGINS
        try:
            newest = latest(base, group, artifact)
        except OSError as error:
            problems.append(f"plugin {plugin}: versione più recente non letta ({error})")
            continue
        if newest and newest != current and name not in kept:
            problems.append(f"plugin {plugin}: {current} nel catalogo, {newest} pubblicata")
    wrapper = (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text(encoding="utf-8")
    gradle = re.search(r"gradle-([\d.]+)-(?:bin|all)\.zip", wrapper).group(1)
    try:
        with urllib.request.urlopen("https://services.gradle.org/versions/current", timeout=20) as answer:
            newest = re.search(r'"version"\s*:\s*"([^"]+)"', answer.read().decode()).group(1)
        if newest != gradle:
            problems.append(f"Gradle: {gradle} nel wrapper, {newest} pubblicata")
    except OSError as error:
        problems.append(f"Gradle: versione più recente non letta ({error})")
    return problems


def main(argv):
    if not argv or argv[0] not in {"nomi", "segreti", "dipendenze", "tutto"}:
        print(__doc__)
        return 2
    online = "--rete" in argv
    checks = {"nomi": [check_names], "segreti": [check_secrets], "dipendenze": [lambda: check_dependencies(online)],
              "tutto": [check_names, check_secrets, lambda: check_dependencies(False)]}[argv[0]]
    problems = [problem for check in checks for problem in check()]
    for problem in problems:
        print(problem)
    print(f"{argv[0]}: {'nessun rilievo' if not problems else f'{len(problems)} rilievi'}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
