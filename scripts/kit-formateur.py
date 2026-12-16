#!/usr/bin/env python3
"""Réunit le ZIP Windows contrôlé et les supports hors connexion du formateur."""
import argparse
import hashlib
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
from zipfile import ZIP_DEFLATED, ZIP_STORED, ZipFile

SCRIPTS = Path(__file__).resolve().parent
ROOT = SCRIPTS.parent
KIT = SCRIPTS / "kit"
PORTABLE = "Piscine-Java-Windows-portable.zip"


def sha256(file):
    digest = hashlib.sha256()
    with file.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def check_student_package_copy(source, file):
    checksum = source.with_suffix(source.suffix + ".sha256")
    actual = sha256(file)
    if checksum.read_text(encoding="utf-8").strip() != f"{actual}  {source.name}":
        raise SystemExit("Empreinte incorrecte pour le ZIP du stagiaire.")
    with ZipFile(file) as package:
        if "Piscine Java/Piscine Java.exe" not in package.namelist():
            raise SystemExit("Le lanceur Windows manque dans le ZIP.")
        for path in ("parcours.json", "indices.json", "revisions.json",
                     "autonomie/guide.json", "autonomie/final/sujet.md", "06-fichier/projet/sujet.md",
                     "luciole/src/main/resources/static/mer.js"):
            member = "Piscine Java/app/piscine/ateliers/" + path
            if (member not in package.namelist()
                    or package.read(member) != (ROOT / "ateliers" / path).read_bytes()):
                raise SystemExit("Le paquet et les supports diffèrent pour " + path)
    return actual


def prepare(folder, source):
    # Ne collecter aucun profil de travail, bilan, historique Git ni fichier personnel.
    student = folder / PORTABLE
    shutil.copyfile(source, student)
    digest = check_student_package_copy(source, student)
    (folder / (PORTABLE + ".sha256")).write_text(f"{digest}  {PORTABLE}\n", encoding="utf-8")
    page = (KIT / "Accueil.html").read_text(encoding="utf-8")
    size = f"{student.stat().st_size / 2**20:.1f}".replace(".", ",")
    page = page.replace("@@TAILLE@@", size).replace("@@EMPREINTE@@", digest[:12])
    (folder / "Accueil.html").write_text(page, encoding="utf-8")
    shutil.copyfile(KIT / "LIRE-MOI.md", folder / "LIRE-MOI.md")
    images = folder / "Apercu"
    images.mkdir()
    shutil.copyfile(ROOT / "moulinette/gui/src/main/resources/web/archipel.svg", images / "archipel.svg")
    views = re.findall(r'^\s+"(\d{2}-[a-zA-Z-]+)",', page, re.MULTILINE)
    if len(views) != 22 or len(set(views)) != 22:
        raise SystemExit("Il faut 22 vues distinctes dans la visite guidée.")
    for name in views:
        shutil.copyfile(KIT / "Apercu" / (name + ".png"), images / (name + ".png"))
    for script, output in (("guide-formateur.cjs", "Guide-formateur.html"),
                           ("demo-luciole.cjs", "Cap-Luciole.html")):
        subprocess.run(["node", SCRIPTS / script, folder / output], check=True)
    subprocess.run([sys.executable, "-X", "utf8", SCRIPTS / "fiche-luciole.py",
                    folder / "Fiche-de-bord.pdf"], check=True)


def pack(source, output, test):
    checksum = output.with_suffix(output.suffix + ".sha256")
    if output.exists() or checksum.exists() or output.suffix.lower() != ".zip":
        raise SystemExit("Choisissez une nouvelle destination .zip pour le kit.")
    output.parent.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory(prefix="kit-luciole-") as directory:
        folder = Path(directory)
        prepare(folder, source)
        files = sorted(f for f in folder.rglob("*") if f.is_file())
        manifest = folder / "SHA256SUMS.txt"
        manifest.write_text("".join(f"{sha256(f)}  {f.relative_to(folder).as_posix()}\n"
                                    for f in files), encoding="utf-8")
        if test:
            subprocess.run(["node", SCRIPTS / "test-kit.cjs", folder / "Accueil.html"], check=True)
        with ZipFile(output, "x", ZIP_DEFLATED) as archive:
            for file in [*files, manifest]:
                mode = ZIP_STORED if file.suffix in {".zip", ".png"} else ZIP_DEFLATED
                archive.write(file, file.relative_to(folder).as_posix(), compress_type=mode)
    with ZipFile(output) as archive:
        invalid = archive.testzip()
        if invalid:
            raise SystemExit("Fichier illisible dans le kit " + invalid)
    with checksum.open("x", encoding="utf-8") as file:
        file.write(f"{sha256(output)}  {output.name}\n")
    print("Kit du formateur et empreinte créés", output)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("portable", type=Path, help="ZIP produit par emballer-windows.py")
    parser.add_argument("kit", type=Path, help="Nouvelle archive .zip")
    parser.add_argument("--tester", action="store_true", help="Vérifier la visite avec Playwright")
    args = parser.parse_args()
    pack(args.portable, args.kit, args.tester)
