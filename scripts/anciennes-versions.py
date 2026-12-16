#!/usr/bin/env python3
"""Recense les versions publiées des fichiers que l’initialisation copie dans les ateliers d’un espace de travail.

Au démarrage, la moulinette remplace un fichier d’origine jamais modifié par sa version actuelle. Le fichier
doit avoir l’empreinte SHA-256 d’une version publiée de ce chemin, listée dans ateliers/versions-precedentes.json.

    python3 scripts/anciennes-versions.py          # met à jour le manifeste pour les versions qu’il cite
    python3 scripts/anciennes-versions.py 1.1.0    # ajoute une version publiée, sans retirer les autres
    python3 scripts/anciennes-versions.py --check  # signale un manifeste à mettre à jour, sans écrire

Les étiquettes indiquées s’ajoutent à la liste « versions » du manifeste, rangée par numéro de version : une
version déjà recensée n’en sort jamais. Après chaque publication, indiquez l’étiquette exactement comme sur
GitHub, avec son v s’il en a un : 1.0.0 n’en a pas, une étiquette poussée pour le workflow de publication
commence par v. Si l’étiquette indiquée n’existe qu’avec ou sans v, le script donne la commande corrigée.
--check échoue si une étiquette de version publiée du dépôt manque à la liste : X.Y.Z ou vX.Y.Z, à partir de
1.0.0. Les préversions (X.Y.Z-rc.N) et les versions antérieures à 1.0.0 ne sont pas exigées. v0.7.0 et
v1.0.0-rc.1 précèdent d’ailleurs le dossier ateliers : elles n’apportent aucune version.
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
# Étiquette de version : 1.2.3 ou v1.2.3, suivie d’un suffixe comme -rc.1 pour une préversion.
VERSION = re.compile(r"v?(\d+)\.(\d+)\.(\d+)(?:-(.+))?")
# Première version dont les espaces de travail contiennent le dossier ateliers.
FIRST_RELEASE = (1, 0, 0)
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


def version_key(tag):
    """Range les étiquettes par numéro de version : 1.2.0 avant 1.10.0, une préversion avant sa version."""
    match = VERSION.fullmatch(tag)
    if not match:
        return (1, (), 0, tag)
    numbers = tuple(int(n) for n in match.group(1, 2, 3))
    # L’étiquette elle-même départage 1.3.0 et v1.3.0 : l’ordre ne dépend pas de celui de l’ensemble.
    return (0, numbers, 0 if match.group(4) else 1, match.group(4) or "", tag)


def merged(stored, added):
    """Versions déjà recensées et étiquettes ajoutées, sans doublon : aucune version n’est retirée."""
    return sorted(set(stored) | set(added), key=version_key)


def releases():
    """Étiquettes de version publiée du dépôt, à partir de 1.0.0. Vide sans dépôt Git ou sans étiquettes."""
    try:
        names = git("tag", "--list").split()
    except (subprocess.CalledProcessError, FileNotFoundError):
        return []
    found = []
    for name in names:
        match = VERSION.fullmatch(name)
        if match and match.group(4) is None and tuple(int(n) for n in match.group(1, 2, 3)) >= FIRST_RELEASE:
            found.append(name)
    return sorted(found, key=version_key)


def command(tags=()):
    return " ".join(["python3 scripts/anciennes-versions.py", *tags])


def unlisted_message(unlisted):
    """Version publiée absente de la liste : les espaces créés avec elle ne recevraient pas les corrections."""
    if len(unlisted) == 1:
        subject = f"la version publiée {unlisted[0]} manque"
        reason = "Sans elle, les espaces créés avec cette version ne reçoivent pas les fichiers corrigés."
    else:
        subject = f"les versions publiées {', '.join(unlisted)} manquent"
        reason = "Sans elles, les espaces créés avec ces versions ne reçoivent pas les fichiers corrigés."
    return (f"Dans {MANIFEST}, {subject}. {reason} Lancez {command(unlisted)}, "
            f"puis ajoutez {MANIFEST} à votre commit.")


def available(tag):
    try:
        git("rev-parse", "--verify", "--quiet", f"refs/tags/{tag}^{{commit}}")
        return True
    except (subprocess.CalledProcessError, FileNotFoundError):
        return False


def respelled(tag):
    """La même version écrite avec ou sans v (v1.3.0 pour 1.3.0, et inversement), si cette étiquette existe."""
    if not VERSION.fullmatch(tag):
        return None
    other = tag[1:] if tag.startswith("v") else "v" + tag
    return other if available(other) else None


def not_found_message(missing, given):
    """Étiquette introuvable à l’écriture : commande corrigée si la version existe avec ou sans v."""
    renamed = {tag: respelled(tag) for tag in missing}
    if all(renamed.values()) and set(missing) <= set(given):
        corrected = command([renamed.get(tag) or tag for tag in given])
        if len(missing) == 1:
            found = f"Étiquette introuvable : {missing[0]}. Sur ce dépôt, elle s’écrit {renamed[missing[0]]}."
        else:
            found = (f"Étiquettes introuvables : {', '.join(missing)}. Sur ce dépôt, elles s’écrivent "
                     f"{', '.join(renamed[tag] for tag in missing)}.")
        return f"{found} Lancez {corrected}."
    present = releases()
    listed = f" Versions publiées présentes dans ce clone : {', '.join(present)}." if present else ""
    return (f"Étiquettes absentes (clone partiel ?) : {', '.join(missing)}. Vérifiez leur nom exact sur GitHub, "
            f"avec ou sans v.{listed} Récupérez les étiquettes avec git fetch --tags, puis relancez.")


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
    parser.add_argument("tags", nargs="*",
                        help="Étiquettes de version publiées à ajouter, écrites comme sur GitHub, par exemple "
                             "1.1.0 ou v1.1.0 (les versions déjà recensées restent)")
    parser.add_argument("--check", action="store_true", help="Signaler un manifeste à mettre à jour, sans écrire")
    args = parser.parse_args()
    path = ROOT / MANIFEST
    stored = json.loads(path.read_text(encoding="utf-8")) if path.is_file() else None
    tags = merged((stored or {}).get("versions") or DEFAULT_TAGS, args.tags)
    unlisted = [tag for tag in releases() if tag not in tags]
    if unlisted and args.check:
        sys.exit(unlisted_message(unlisted))
    # Relancer sans les étiquettes indiquées ne les ajouterait pas : la commande conseillée les reprend.
    rerun = command(args.tags)
    missing = [tag for tag in tags if not available(tag)]
    if missing:
        if not args.check:
            sys.exit(not_found_message(missing, args.tags))
        message = "Étiquettes absentes (clone partiel ?) : " + ", ".join(missing) + "."
        if stored is None:
            sys.exit(f"{MANIFEST} est absent. Lancez {rerun}.")
        problems = limited_check(stored)
        if problems:
            sys.exit(f"{MANIFEST} à mettre à jour :\n  " + "\n  ".join(problems))
        print(message + " Vérification limitée au manifeste actuel : rien à signaler.")
        return
    expected = render(manifest(tags))
    if args.check:
        if not path.is_file() or path.read_text(encoding="utf-8") != expected:
            sys.exit(f"{MANIFEST} n’est pas à jour. Lancez {rerun}.")
    else:
        path.write_bytes(expected.encode("utf-8"))
    count = len(json.loads(expected)["fichiers"])
    print(f"{count} fichiers d’origine ont une version publiée différente ({', '.join(tags)}).")
    if unlisted:
        print(unlisted_message(unlisted), file=sys.stderr)


if __name__ == "__main__":
    main()
