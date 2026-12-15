#!/usr/bin/env python3
"""Reconstruit les supports à partir des sujets, du parcours et des chapitres."""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

import yaml

ROOT = Path(__file__).resolve().parents[1]
LABS = ROOT / "ateliers"
DOCS = ROOT / "courses/docs"

# Les fiches hors parcours ont aussi besoin de lectures ciblées.
GROUPES = {
    "1.1": "1-1 1-2 1-4 1-8", "1.2": "1-2 1-3 1-5", "1.3": "1-5 1-6 1-8",
    "2.1": "2-1 2-2", "2.2": "2-3 1-6", "2.3": "2-4 1-7", "2.4": "2-5 2-2",
    "3.1": "3-1 3-2 3-3 3-4", "3.2": "3-2 3-3 3-4", "3.3": "3-5 3-6 3-7 3-8",
    "3.4": "3-9 3-10", "4.1": "4-1 4-2 4-3 4-4", "4.2": "4-5 4-6", "4.3": "4-7 4-8",
    "5.1": "5-1 5-2 5-4", "5.2": "5-3 5-5 5-6 5-7", "5.3": "5-4 5-6 5-7",
    "6.1": "6-1 6-2 6-3 6-4 6-5", "6.2": "6-6 6-7 6-8",
}
EXCEPTIONS = {
    "2.1.4": "2-2", "3.1.4": "3-1 4-2", "3.4.3": "3-10 4-6", "3.4.4": "3-10 5-8",
    "4.3.1": "3-9 4-7 4-8", "5.2.3": "5-6 5-8", "5.3.2": "4-6 5-6 5-7",
}


def read(path):
    return path.read_text(encoding="utf-8")


def require(ok, message):
    if not ok:
        raise ValueError(message)


def chapters():
    entries = {}
    sections = {}
    folders = sorted(DOCS.glob("module-*")) + [DOCS / "cap-spring"]
    for folder in folders:
        section = json.loads(read(folder / "_category_.json"))["label"]
        items = []
        for f in folder.glob("*.md"):
            meta = yaml.safe_load(read(f).split("---", 2)[1])
            slug = meta["id"]
            code = slug if folder.name == "cap-spring" else "-".join(slug.split("-")[:2])
            require(code not in entries and slug == f.stem and not meta.get("slug"), f"Identifiant ambigu dans {f}")
            entries[code] = {"title": meta["title"], "url": f"docs/{folder.name}/{slug}/"}
            items.append((meta["sidebar_position"], code, f))
        sections[section] = [code for _, code, _ in sorted(items)]
    return entries, sections


def exercises(courses):
    entries = {}
    readings = {}
    for f in sorted((ROOT / "exercises").glob("module-*/*/metadata.yml")):
        meta = yaml.safe_load(read(f))
        group = str(meta["sous_groupe"])
        code = f"{group}.{meta['position']}"
        require(code not in entries and f.parent.name == f"{code}-{meta['slug']}", f"Exercice incohérent dans {f}")
        require((f.parent / "sujet.md").is_file(), f"Sujet absent dans {f}")
        links = EXCEPTIONS.get(code, GROUPES[group]).split()
        require(set(links) <= courses.keys(), f"Chapitre introuvable pour {code}")
        entries[code] = (meta["titre"], f.parent)
        readings[code] = links
    require(set(GROUPES) == {code.rsplit(".", 1)[0] for code in entries}, "Sous-groupes à mettre à jour")
    return entries, readings


def roadmap(stages, courses, entries):
    require(len(stages) == 9, "L’interface et la console attendent neuf ateliers.")
    out = [
        "---", "id: parcours", "slug: /parcours", "sidebar_position: 1.75",
        'title: "Votre parcours en neuf étapes"', "---", "",
        "{/* Généré par scripts/sync-parcours.py depuis ateliers/parcours.json. */}", "",
        "# Votre parcours en neuf étapes", "",
        "Vous allez transformer une tâche affichée dans la console en une tâche enregistrée "
        "dans une base et accessible depuis un navigateur. À chaque étape, alternez un essai, "
        "une courte lecture et une modification personnelle.", "",
        "Commencez par [le premier essai](demarrage-rapide.md). Dans l’application, cliquez sur "
        "**Mon parcours** pour ouvrir les ateliers et les exercices. Les chapitres sont des ressources "
        "à consulter au fil des besoins. Vous pouvez revenir sur une étape à tout moment.", "",
    ]
    visited = {}
    for number, stage in enumerate(stages, 1):
        folder = LABS / stage["dossier"]
        require(re.fullmatch(f"{number:02d}-[a-z0-9-]+", folder.name), f"Dossier incorrect pour {number}")
        require((folder / "sujet.md").is_file(), f"Sujet absent dans {folder}")
        src = folder if number == 1 else folder / "src"
        require(len(list(src.rglob(stage["fichier"]))) == 1, f"Fichier à ouvrir introuvable dans {src}")
        if number > 1:
            require((folder / "pom.xml").is_file() and any((src / "test").rglob("*Test.java"))
                    and (folder / "solution").is_dir(), f"Atelier incomplet dans {folder}")
        for code in stage["exos"]:
            require(code in entries and code not in visited, f"Exercice absent ou répété {code}")
            group, seq = code.rsplit(".", 1)
            require(int(seq) == 1 or f"{group}.{int(seq)-1}" in visited, f"Ordre de validation impossible pour {code}")
            visited[code] = number
        out.extend([f"## {number}. {stage['nom']}", "", stage["but"], "",
                    f"**Dans `{stage['fichier']}`** — {stage['mission']}", "", stage["conseil"], ""])
        if stage["exos"]:
            out.extend(["**Entraînement** — " + " · ".join(f"`{code}`" for code in stage["exos"]), ""])
        urls = []
        for key in stage["cours"]:
            course = courses[key]
            link = course["url"].removeprefix("docs/").rstrip("/") + ".md"
            urls.append(f"[{course['title']}]({link})")
        out.extend(["**À lire selon vos besoins** — " + " · ".join(urls), "",
                    f"> {stage['preuve']}", "", f"**Pour aller plus loin** — {stage['variante']}", ""])
    out.extend(["## Bilan", "", f"Le parcours recommande {len(visited)} des {len(entries)} exercices du catalogue. "
                "Montrez une modification que vous avez choisie, expliquez le résultat d’un test puis retrouvez "
                "une tâche après redémarrage. Notez avec votre formateur un point à retravailler."])
    return "\n".join(out), visited


def inventory(courses, sections, entries, visited):
    counts = [len(codes) for codes in sections.values()]
    out = ["# Catalogue pédagogique", "", "<!-- Généré par scripts/sync-parcours.py. -->", "",
           f"Les six modules Java contiennent **{sum(counts[:6])} chapitres**. Ils sont complétés par "
           f"**{counts[6]} découvertes** et **{counts[7]} chapitres** sur le projet et Spring Boot.", "",
           f"Parmi les {len(entries)} exercices répartis en {len(GROUPES)} sous-groupes, {len(visited)} "
           "sont recommandés dans [le parcours accompagné](../courses/docs/parcours.md). "
           "Le catalogue complet reste disponible dans l’application.", ""]
    for i, (section, codes) in enumerate(sections.items(), 1):
        out.extend([f"## {section}", ""])
        for code in codes:
            ch = courses[code]
            url = ch["url"].rstrip("/")
            out.append(f"- [{code} · {ch['title']}](../courses/{url}.md)")
        out.append("")
        if i > 6:
            continue
        out.extend(["| Exercice | Sujet | Étape |", "| --- | --- | --- |"])
        for key, (title, folder) in entries.items():
            if key.startswith(f"{i}."):
                subject = folder.relative_to(ROOT).as_posix() + "/sujet.md"
                out.append(f"| {key} | [{title}](../{subject}) | {visited.get(key, 'Complément')} |")
        out.append("")
    return "\n".join(out)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Signaler les écarts sans écrire")
    args = parser.parse_args()
    courses, sections = chapters()
    entries, links = exercises(courses)
    stages = json.loads(read(LABS / "parcours.json"))
    page, visited = roadmap(stages, courses, entries)
    generated = {
        LABS / "chapitres.json": json.dumps({"chapitres": courses, "exercices": links},
                                          sort_keys=True, indent=2, ensure_ascii=False),
        DOCS / "parcours.md": page,
        ROOT / "docs/catalogue.md": inventory(courses, sections, entries, visited),
    }
    differences = []
    for path, content in generated.items():
        content = content.rstrip() + "\n"
        if path.is_file() and read(path) == content:
            continue
        if args.check:
            differences.append(path.relative_to(ROOT).as_posix())
        else:
            path.write_bytes(content.encode("utf-8"))
    if differences:
        sys.exit("Relancez python scripts/sync-parcours.py pour mettre à jour " + ", ".join(differences))
    print(f"{len(courses)} chapitres, {len(stages)} étapes et {len(visited)}/{len(entries)} exercices recommandés.")


if __name__ == "__main__":
    main()
