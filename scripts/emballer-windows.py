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
    for name in REQUIRED:
        if not (image / name).is_file():
            raise SystemExit("Image incomplète. Fichier introuvable " + name)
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
