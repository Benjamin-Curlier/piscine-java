#!/usr/bin/env python3
"""Recense les versions publiées des fichiers que l’initialisation copie dans les ateliers d’un espace de travail.

Au démarrage, la moulinette remplace un fichier d’origine jamais modifié par sa version actuelle. Le fichier
doit avoir l’empreinte SHA-256 d’une version publiée de ce chemin, listée dans ateliers/versions-precedentes.json.

    python3 scripts/anciennes-versions.py            # met à jour le manifeste pour les versions qu’il cite
    python3 scripts/anciennes-versions.py 1.0.0 1.1.0  # choisit les étiquettes de version à recenser
    python3 scripts/anciennes-versions.py --check    # signale un manifeste à mettre à jour, sans écrire

Les étiquettes v0.7.0 et v1.0.0-rc.1 précèdent le dossier ateliers : elles n’apportent aucune version.
Dans un clone partiel sans étiquettes, --check se limite aux vérifications possibles sans historique.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = "ateliers/versions-precedentes.json"
PROJECT_2 = "exercises/projets-binome/projet-2-persistance/sujet.md"
DEFAULT_TAGS = ["1.0.0"]
STEPS = range(1, 10)
# Classes fournies que la mise à jour ne remplace jamais : leur nouvelle version retire des méthodes que le
# code du stagiaire écrit avec une version publiée peut appeler. Au défi 9, une solution 1.0.0 lit
# Avis.getPort() et isPublie() ; remplacer Avis.java ferait échouer un défi déjà réussi.
GARDER = {"ateliers/escales/defi-9/src/main/java/fr/piscine/escale/Avis.java"}


def copied(paths):
    """Chemin dans l’espace de travail vers chemin dans le contenu, comme LocalWorkspaceInitializer.supplyWorkshops."""
    paths = set(paths)
    if not any(path.startswith("ateliers/") for path in paths):
        return {}
    result = {}

    def file(path, target=None):
        if path in paths:
            result[target or path] = path

    def tree(folder):
        prefix = folder + "/"
        for path in paths:
            # copyTree écarte target et .piscine à la racine du dossier copié.
            if path.startswith(prefix) and path[len(prefix):].split("/")[0] not in ("target", ".piscine"):
                result[path] = path

    def folder_exists(folder):
        return any(path.startswith(folder + "/") for path in paths)

    file("ateliers/pom.xml")
    tree("ateliers/client")
    workshops = {path.split("/")[1] for path in paths if path.count("/") >= 2 and path.startswith("ateliers/")}
    for name in sorted(n for n in workshops if re.fullmatch(r"0[1-9]-[a-z]+", n)):
        base = f"ateliers/{name}"
        for name_ in ("pom.xml", "sujet.md", "MesTaches.java", "essai.http"):
            file(f"{base}/{name_}")
        tree(f"{base}/src")
        if folder_exists(f"{base}/projet"):
            for name_ in ("sujet.md", "scenario.txt", "README.md"):
                file(f"{base}/projet/{name_}")
            tree(f"{base}/projet/src")
    game = "ateliers/luciole"
    if folder_exists(game):
        for name_ in ("pom.xml", "README.md", "essai.http"):
            file(f"{game}/{name_}")
        tree(f"{game}/src")
        for step in STEPS:
            file(f"{game}/missions/{step}/sujet.md")
    for step in STEPS:
        for kind in ("enquete", "defi"):
            base = f"ateliers/escales/{kind}-{step}"
            for name_ in ("pom.xml", "sujet.md"):
                file(f"{base}/{name_}")
            tree(f"{base}/src")
    for name in [f"epreuve-{n}" for n in STEPS] + ["final"]:
        base = f"ateliers/autonomie/{name}"
        file(f"{base}/sujet.md")
        tree(f"{base}/src")
    file(PROJECT_2, "ateliers/projet-2.md")
    return result


def digest(data):
    """Empreinte du texte normalisé, comme PreviousVersions : sans BOM UTF-8, fins de ligne LF."""
    if data.startswith(b"\xef\xbb\xbf"):
        data = data[3:]
    return hashlib.sha256(data.replace(b"\r\n", b"\n")).hexdigest()


def git(*args, binary=False, stdin=None):
    result = subprocess.run(["git", *args], cwd=ROOT, input=stdin, capture_output=True, check=True)
    return result.stdout if binary else result.stdout.decode("utf-8")


def available(tag):
    try:
        git("rev-parse", "--verify", "--quiet", f"refs/tags/{tag}^{{commit}}")
        return True
    except (subprocess.CalledProcessError, FileNotFoundError):
        return False


def published(tag):
    """Empreinte SHA-256 de chaque fichier suivi sous ateliers, et du sujet du projet 2, à l’étiquette donnée."""
    blobs = {}
    for item in git("ls-tree", "-r", "-z", f"refs/tags/{tag}", "--", "ateliers", PROJECT_2, binary=True).split(b"\0"):
        if not item:
            continue
        meta, path = item.split(b"\t", 1)
        mode, kind, oid = meta.decode().split()
        if kind == "blob" and mode != "120000":
            blobs[path.decode("utf-8")] = oid
    if not blobs:
        return {}
    # git cat-file --batch : « oid blob taille », le contenu, puis un saut de ligne.
    output = git("cat-file", "--batch", binary=True, stdin="".join(o + "\n" for o in blobs.values()).encode())
    digests, offset = {}, 0
    for path, oid in blobs.items():
        header_end = output.index(b"\n", offset)
        size = int(output[offset:header_end].split()[2])
        start = header_end + 1
        digests[path] = digest(output[start:start + size])
        offset = start + size + 1
    return digests


def current():
    """Fichiers livrés aujourd’hui : ceux de l’arbre de travail, tels qu’ils seront empaquetés."""
    try:
        listed = git("ls-files", "-z", "--cached", "--others", "--exclude-standard", "--", "ateliers", PROJECT_2,
                     binary=True).split(b"\0")
        candidates = [p.decode("utf-8") for p in listed if p]
    except (subprocess.CalledProcessError, FileNotFoundError):
        # Archive des sources sans dépôt Git : les règles de copie écartent déjà les dossiers target.
        candidates = [p.relative_to(ROOT).as_posix() for p in [*(ROOT / "ateliers").rglob("*"), ROOT / PROJECT_2]]
    paths = [p for p in candidates if (ROOT / p).is_file()]
    return {target: digest((ROOT / source).read_bytes())
            for target, source in copied(paths).items()}


def manifest(tags):
    today = current()
    files = {}
    for tag in tags:
        digests = published(tag)
        for target, source in copied(digests).items():
            # Un fichier retiré du contenu n’a plus de version actuelle : il reste tel quel chez le stagiaire.
            if target in today and target not in GARDER and digests[source] != today[target]:
                files.setdefault(target, set()).add(digests[source])
    return {
        "source": "scripts/anciennes-versions.py",
        "versions": list(tags),
        "fichiers": {path: sorted(hashes) for path, hashes in sorted(files.items())},
    }


def render(data):
    return json.dumps(data, indent=2, ensure_ascii=False) + "\n"


def limited_check(data):
    """Sans historique, vérifie seulement que chaque entrée vise un fichier copié dont la version a changé."""
    today = current()
    problems = []
    for path, hashes in data.get("fichiers", {}).items():
        if path in GARDER:
            problems.append(f"{path} doit rester hors de la mise à jour (voir GARDER)")
        elif path not in today:
            problems.append(f"{path} n’est plus copié dans les espaces de travail")
        elif today[path] in hashes:
            problems.append(f"{path} cite sa version actuelle")
    return problems


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("tags", nargs="*", help="Étiquettes de version publiées (par défaut, celles du manifeste)")
    parser.add_argument("--check", action="store_true", help="Signaler un manifeste à mettre à jour, sans écrire")
    args = parser.parse_args()
    path = ROOT / MANIFEST
    stored = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else None
    tags = args.tags or (stored or {}).get("versions") or DEFAULT_TAGS
    missing = [tag for tag in tags if not available(tag)]
    if missing:
        message = "Étiquettes absentes (clone partiel ?) : " + ", ".join(missing) + "."
        if not args.check:
            sys.exit(message + " Récupérez-les avec git fetch --tags, puis relancez.")
        if stored is None:
            sys.exit(f"{MANIFEST} est absent. Lancez python3 scripts/anciennes-versions.py.")
        problems = limited_check(stored)
        if problems:
            sys.exit(f"{MANIFEST} à mettre à jour :\n  " + "\n  ".join(problems))
        print(message + " Vérification limitée au manifeste actuel : rien à signaler.")
        return
    expected = render(manifest(tags))
    if args.check:
        if not path.is_file() or path.read_text(encoding="utf-8") != expected:
            sys.exit(f"{MANIFEST} n’est pas à jour. Lancez python3 scripts/anciennes-versions.py.")
    else:
        path.write_bytes(expected.encode("utf-8"))
    count = len(json.loads(expected)["fichiers"])
    print(f"{count} fichiers d’origine ont une version publiée différente ({', '.join(tags)}).")


if __name__ == "__main__":
    main()
