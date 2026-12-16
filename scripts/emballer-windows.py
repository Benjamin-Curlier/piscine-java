#!/usr/bin/env python3
"""Emballe une image jpackage Windows, les instructions et les licences du projet."""
import argparse
import hashlib
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED, ZIP_STORED

ROOT = Path(__file__).resolve().parents[1]
REQUIRED = (
    "Piscine Java.exe", "app/moulinette-gui.jar", "app/git/cmd/git.exe",
    "runtime/bin/java.exe", "runtime/bin/javac.exe", "app/piscine/site/docs/parcours/index.html",
    "app/piscine/site/docs/cap-spring/jpa/index.html", "app/piscine/outils.zip",
    "app/piscine/ateliers/06-fichier/projet/scenario.txt", "app/piscine/ateliers/09-jpa/pom.xml",
    "app/piscine/ateliers/autonomie/guide.json", "app/piscine/ateliers/autonomie/pom.xml",
    "app/piscine/ateliers/06-fichier/projet/correction.md",
    "app/piscine/ateliers/indices.json", "app/piscine/ateliers/revisions.json",
    "app/piscine/ateliers/versions-precedentes.json",
    "app/piscine/ateliers/luciole/pom.xml", "app/piscine/ateliers/luciole/src/main/resources/static/mer.js",
    "app/piscine/ateliers/luciole/src/main/java/fr/piscine/luciole/PremiersCaps.java",
    "app/piscine/ateliers/luciole/src/main/java/fr/piscine/luciole/Regate.java",
)


def sha256(file):
    digest = hashlib.sha256()
    with file.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def pack(image, output):
    if image == output or image in output.parents:
        raise SystemExit("Placez l’archive en dehors de l’image.")
    briefs = [f"app/piscine/ateliers/{directory}/{file}"
              for n in range(1, 10)
              for directory in (f"luciole/missions/{n}", f"escales/enquete-{n}", f"escales/defi-{n}")
              for file in ("sujet.md", "correction.md")]
    for folder in [f"epreuve-{n}" for n in range(1, 10)] + ["final"]:
        base = Path("app/piscine/ateliers/autonomie") / folder
        for tree in ("src/main/java", "src/test/java", "solution"):
            if not any((image / base / tree).rglob("*.java")):
                raise SystemExit(f"Épreuve incomplète dans {base / tree}")
        briefs.extend((base / name).as_posix() for name in ("sujet.md", "correction.md"))
    for name in (*REQUIRED, *briefs):
        if not (image / name).is_file():
            raise SystemExit("Image incomplète. Fichier introuvable " + name)
    with ZipFile(image / "app/moulinette-gui.jar") as gui:
        for item in ("cle.js", "aventure.js", "aventure.css", "archipel.svg", "jeux.js", "revisions.js",
                     "autonomie.js", "autonomie.css", "aide.js", "lexique.js",
                     "cap/index.html", "cap/mer.js", "cap/mer.css"):
            if "web/" + item not in gui.namelist():
                raise SystemExit("Interface incomplète. Ressource absente " + item)
        for resource in ("index.html", "mer.js", "mer.css"):
            original = image / "app/piscine/ateliers/luciole/src/main/resources/static" / resource
            if gui.read("web/cap/" + resource) != original.read_bytes():
                raise SystemExit("Versions différentes du plateau " + resource)
    checksum = output.with_suffix(output.suffix + ".sha256")
    if checksum.exists() or output.exists():
        raise SystemExit("Choisissez une nouvelle destination pour préserver le paquet existant.")
    files = sorted(f for f in image.rglob("*") if f.is_file())
    for file in files:
        if file.is_symlink() or not file.resolve().is_relative_to(image):
            raise SystemExit(f"Lien extérieur à l’image {file}")
        if ({"target", ".piscine", ".git", "donnees", "exemple-formateur"} & set(file.relative_to(image).parts)
                or file.name.endswith((".mv.db", ".trace.db"))):
            raise SystemExit(f"Contenu de travail inattendu {file}")
    output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(output, "x", ZIP_DEFLATED, compresslevel=5) as archive:
        archive.write(ROOT / "docs/COMMENCER-ICI.txt", "COMMENCER-ICI.txt")
        archive.write(ROOT / "docs/piscine-stagiaire.md", "Guide-stagiaire.md")
        archive.write(ROOT / "LICENSE", "LICENCE-Piscine-Java.txt")
        for file in files:
            stored = file.suffix.lower() in {".zip", ".jar", ".png", ".jpg"}
            archive.write(file, "Piscine Java/" + file.relative_to(image).as_posix(),
                          compress_type=ZIP_STORED if stored else ZIP_DEFLATED)
    with ZipFile(output) as archive:
        invalid = archive.testzip()
        if invalid:
            raise SystemExit(f"Entrée ZIP illisible {invalid}")
    digest = sha256(output)
    checksum.write_text(f"{digest}  {output.name}\n", encoding="utf-8")
    print(output.name, f"{output.stat().st_size / (1024*1024):.1f} Mio", digest)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("image", type=Path)
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    pack(args.image.resolve(), args.output.resolve())
