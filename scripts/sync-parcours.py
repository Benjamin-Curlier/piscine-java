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


def adventure(entries):
    """Les 103 identifiants sont partagés par les fiches, les indices et le lecteur de bilan."""
    identifiers = set(entries) | {"projet-2"}
    rows = []
    for step in range(1, 10):
        identifiers.add(f"atelier-{step}")
        row = []
        for kind in ("luciole", "enquete", "defi"):
            key = f"{kind}-{step}"
            identifiers.add(key)
            game = kind == "luciole"
            base = LABS / "luciole" if game else LABS / "escales" / key
            directory = base / "missions" / str(step) if game else base
            for file in ("sujet.md", "correction.md"):
                require((directory / file).is_file() and read(directory / file).startswith("# "),
                        f"Fiche manquante ou sans titre dans {directory / file}")
            pattern = f"Etape{step}Test.java" if game else "*Test.java"
            require((base / "pom.xml").is_file() and any((base / "src/test/java").rglob(pattern))
                    and any((base / "solution").rglob("*.java")), f"Départ incomplet pour {key}")
            title = read(directory / "sujet.md").splitlines()[0].removeprefix("# ")
            row.append((title, directory.relative_to(ROOT).as_posix()))
        rows.append(row)
    hints = json.loads(read(LABS / "indices.json"))
    require(hints.keys() == identifiers, f"Fiches d’indices à revoir {identifiers ^ hints.keys()}")
    for key, clues in hints.items():
        require(len(clues) == len(set(clues)) == 3 and all(c.strip() for c in clues),
                f"Trois indices distincts attendus pour {key}")
    cards = json.loads(read(LABS / "revisions.json"))
    expected = {f"r{i}-{j}" for i in range(1, 10) for j in range(1, 5)}
    require({c["id"] for c in cards} == expected and len(cards) == len(expected), "Quatre cartes par étape attendues")
    require(len(set(c["prompt"] for c in cards)) == len(cards), "Questions de révision en double")
    for card in cards:
        key = card["id"]
        require(card["step"] == int(key[1]) and card["lesson"] in identifiers
                and all(card[k].strip() for k in ("title", "prompt", "why")), f"Carte incomplète {key}")
        options = card["choices"]
        require(len(set(options)) == len(options) == 3 and all(x.strip() for x in options)
                and type(card["answer"]) is int and 0 <= card["answer"] < 3, f"Réponses invalides pour {key}")
    print(f"{len(identifiers)} fiches, {sum(map(len,hints.values()))} indices et {len(cards)} cartes vérifiés.")
    return rows


def autonomy(stages, courses):
    base = LABS / "autonomie"
    units = json.loads(read(base / "guide.json"))
    require(len(units) == len(stages) == 9, "Une compétence est attendue à chaque étape")
    require((base / "pom.xml").is_file(), "POM partagé des épreuves absent")
    prompts = set()
    for number, unit in enumerate(units, 1):
        require(all(unit[k].strip() for k in ("skill", "focus", "tip", "repair")), f"Guide incomplet {number}")
        require(unit["course"] in courses, f"Chapitre du guide inconnu {number}")
        require(len(unit["drills"]) == 3, f"Trois prévisions attendues à l’étape {number}")
        for card in unit["drills"]:
            pair = (card["prompt"], card["code"])
            require(pair not in prompts, f"Prévision répétée {number}")
            prompts.add(pair)
            answers = card["answers"]
            require(all(x.strip() for x in (*pair, card["why"])) and isinstance(answers, list)
                    and answers and all(answer.strip() for answer in answers), f"Prévision incomplète {number}")
    for name in [f"epreuve-{i}" for i in range(1, 10)] + ["final"]:
        folder = base / name
        require(all(read(folder / f).strip() for f in ("sujet.md", "correction.md")),
                f"Consigne ou explication manquante dans {name}")
        sources = folder / "src/main/java"
        # Les classes de support, comme l’entité JPA de l’étape 9, sont fournies telles quelles.
        solution = folder / "solution"
        paths = [src.relative_to(solution) for src in solution.rglob("*.java")]
        require(paths and all((sources / path).is_file() for path in paths)
                and any((folder / "src/test/java").rglob("*Test.java")), f"Épreuve incomplète {name}")
    print(f"{len(units)} épreuves, {len(prompts)} prévisions et un projet final vérifiés.")


def roadmap(stages, courses, entries, rows):
    require(len(stages) == 9, "L’interface et la console attendent neuf ateliers.")
    out = [
        "---", "id: parcours", "slug: /parcours", "sidebar_position: 1.75",
        'title: "Votre parcours en neuf étapes"',
        # Sans description, Docusaurus résumerait la page avec le commentaire ci-dessous.
        'description: "Neuf étapes pour passer d’une tâche affichée dans la console à une API '
        'Spring Boot qui la conserve en base, avec les ateliers, les exercices et les lectures associées."',
        "---", "",
        "{/* Généré par scripts/sync-parcours.py depuis ateliers/parcours.json. */}", "",
        "# Votre parcours en neuf étapes", "",
        "Vous allez transformer une tâche affichée dans la console en une tâche enregistrée "
        "dans une base et accessible depuis un navigateur. À chaque étape, alternez un essai, "
        "une courte lecture et une modification personnelle.", "",
        "Commencez par [le premier essai](demarrage-rapide.md). Dans l’application, cliquez sur "
        "**Mon parcours** pour ouvrir les ateliers et les exercices. Les chapitres sont des ressources "
        "à consulter au fil des besoins. Vous pouvez revenir sur une étape à tout moment.", "",
        "Vous apprenez seul ? **Mon guide** propose une prochaine action. Lisez le conseil de Lumi "
        "dans la fiche, puis essayez de prévoir deux résultats de suite et passez l’épreuve de l’étape. "
        "Si vous bloquez, reprenez l’exemple proposé et relancez vos tests. Pour les démonstrations, "
        "expliquez la modification à voix haute et testez une variante sans rouvrir le corrigé.", "",
        "Pour essayer le jeu, ouvrez **Cap Luciole → Jouer en découverte**. Retrouvez la même escale "
        "après chaque atelier. Les missions font évoluer un seul jeu. Les enquêtes vous proposent "
        "une panne à expliquer et les défis une nouvelle règle à tester.", "",
        "Dans une fiche, **Indices** donne un coup de pouce à la fois. Dans **Révisions**, quatre cartes "
        "préparent le prochain essai. Le défi de la semaine se termine par une démonstration au clavier.", "",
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
        mission, bug, challenge = (item[0] for item in rows[number-1])
        out.extend([f"**Cap Luciole · escale {number}** · {mission}. "
                    f"Enquête « {bug} ». Défi « {challenge} ».", ""])
        urls = []
        for key in stage["cours"]:
            course = courses[key]
            link = course["url"].removeprefix("docs/").rstrip("/") + ".md"
            urls.append(f"[{course['title']}]({link})")
        out.extend(["**À lire selon vos besoins** — " + " · ".join(urls), "",
                    f"> {stage['preuve']}", "", f"**Pour aller plus loin** — {stage['variante']}", ""])
    out.extend(["## Bilan", "", f"Le parcours recommande {len(visited)} des {len(entries)} exercices du catalogue. "
                "Montrez une modification que vous avez choisie, expliquez le résultat d’un test puis retrouvez "
                "une tâche après redémarrage. Notez un point à retravailler.", "",
                "Dans **Mon guide**, vérifiez le menu de l’étape 6 et livrez **La relève du port** à l’étape 9. "
                "Le contrôle final utilise vos classes Spring Boot et redémarre le serveur sur une base d’essai. "
                "Consultez ensuite **Mes compétences** pour reprendre un essai ou imprimer votre bilan."])
    return "\n".join(out), visited


def inventory(courses, sections, entries, visited, rows):
    counts = [len(codes) for codes in sections.values()]
    out = ["# Catalogue pédagogique", "", "<!-- Généré par scripts/sync-parcours.py. -->", "",
           f"Les six modules Java contiennent **{sum(counts[:6])} chapitres**. Ils sont complétés par "
           f"**{counts[6]} découvertes** et **{counts[7]} chapitres** sur le projet et Spring Boot.", "",
           f"Parmi les {len(entries)} exercices répartis en {len(GROUPES)} sous-groupes, {len(visited)} "
           "sont recommandés dans [le parcours accompagné](../courses/docs/parcours.md). "
           "Le catalogue complet reste disponible dans l’application.", ""]
    out.extend(["## Cap Luciole et activités de fin d’étape", "",
                "Les [neuf missions du jeu](../ateliers/luciole/README.md) sont cumulatives. "
                "Les enquêtes et les défis sont indépendants.", "",
                "| Escale | Mission | Enquête | Défi |", "| --- | --- | --- | --- |"])
    for step, row in enumerate(rows, 1):
        out.append(f"| {step} | " + " | ".join(f"[{title}](../{path}/sujet.md)" for title, path in row) + " |")
    out.append("")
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
    autonomy(stages, courses)
    rows = adventure(entries)
    page, visited = roadmap(stages, courses, entries, rows)
    generated = {
        LABS / "chapitres.json": json.dumps({"chapitres": courses, "exercices": links},
                                          sort_keys=True, indent=2, ensure_ascii=False),
        DOCS / "parcours.md": page,
        ROOT / "docs/catalogue.md": inventory(courses, sections, entries, visited, rows),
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
