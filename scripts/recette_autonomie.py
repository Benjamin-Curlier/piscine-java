"""Recette sur un profil temporaire de test-image.py. N’ouvrir aucun dossier personnel."""
from pathlib import Path
import json
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
BASE = ROOT / "ateliers"


def check(ok, message):
    if not ok:
        raise AssertionError(message)


def verify(api, address, workspace, interface):
    def browser(phase):
        subprocess.run(["node", str(ROOT / "scripts/test-autonomie.cjs"), address, str(workspace), phase],
                       check=True, timeout=160)

    def grade(key, command, expected):
        result = api("terminal", cmd=command, lesson=key)
        detail = result["output"]
        check(result["exitCode"] == (0 if expected else 1), f"{key} — {detail}")
        if expected:
            check("réussis" in detail or "réussi" in detail, detail)
        lesson = api("lesson?id=" + key + "&correction=1")
        check(lesson["attempted"], f"Essai manquant pour {key}")
        check(detail.strip() in lesson["lastResult"], f"Le retour enregistré ne correspond pas au contrôle {key}")
        check(lesson["correction"], f"Explication absente pour {key}")
        print(key, "✓" if expected else "Départ incomplet détecté", detail.splitlines()[0], flush=True)

    def complete(key):
        target = workspace / "ateliers/autonomie" / key
        shutil.copytree(BASE / "autonomie" / key / "solution", target / "src/main/java", dirs_exist_ok=True)

    snapshot = api("autonomie")
    check(snapshot["solo"] and len(snapshot["stages"]) == 9, "Guide absent au premier lancement")
    check(all("answers" not in unit for unit in snapshot["stages"]), "Les réponses sont visibles avant la prévision.")
    if interface:
        browser("debut")
    else:
        answer = api("accompagnement", type="drill", step=1, attempt=0, value="8")
        check(not answer["ok"] and answer["answer"] == "9", "Explication de l’erreur absente")
    for number in range(2 if interface else 1, 10):
        key = f"epreuve-{number}"
        command = f"atelier epreuve {number}"
        folder = workspace / "ateliers/autonomie" / key
        check(not (folder / "solution").exists(), "Corrigé présent dans l’espace de travail")
        before = api("lesson?id=" + key + "&correction=1")
        check(before["tests"] and before["files"] and not before["answers"] and not before["correction"], key)
        grade(key, command, False)
        complete(key)
        grade(key, command, True)

    # Le programme de départ retourne 0 sans avoir créé la moindre tâche.
    six = workspace / "ateliers/06-fichier"
    shutil.copytree(BASE / "06-fichier/projet/src", six / "projet/src", dirs_exist_ok=True)
    shutil.copytree(BASE / "06-fichier/solution", six / "src/main/java", dirs_exist_ok=True)
    data = six / "projet/donnees/taches.csv"
    data.parent.mkdir(parents=True, exist_ok=True)
    data.write_text("47,À conserver,FAITE\n", encoding="utf-8")
    scenario = (six / "projet/scenario.txt").read_bytes()
    grade("projet-2", "atelier projet verifier", False)
    shutil.copytree(BASE / "06-fichier/exemple-formateur/src", six / "projet/src", dirs_exist_ok=True)
    grade("projet-2", "atelier projet verifier", True)
    check(data.read_text(encoding="utf-8") == "47,À conserver,FAITE\n", "CSV du stagiaire modifié")
    check((six / "projet/scenario.txt").read_bytes() == scenario, "Scénario remplacé")

    jpa = workspace / "ateliers/09-jpa"
    shutil.copytree(BASE / "09-jpa/solution", jpa / "src/main/java", dirs_exist_ok=True)
    files = {f.name: f.read_bytes() for f in (jpa / "donnees").glob("*") if f.is_file()}
    grade("projet-final", "atelier final", False)
    complete("final")
    grade("projet-final", "atelier final", True)
    check(files == {f.name: f.read_bytes() for f in (jpa / "donnees").glob("*") if f.is_file()},
          "Les données du serveur de l’atelier 9 ont changé.")
    status = api("autonomie")
    check(len(status["grades"]) == 11 and all(r["passed"] and not r["changed"] for r in status["grades"].values()),
          "Le bilan doit valider 9 épreuves et les 2 projets.")
    # La validation de la nouvelle fonctionnalité dépend aussi des classes écrites à l’atelier 9.
    depot = jpa / "src/main/java/fr/piscine/taches/DepotJpa.java"
    old = depot.read_bytes()
    try:
        depot.write_bytes(old + b"\n// autre version\n")
        check(api("autonomie")["grades"]["projet-final"]["changed"], "Version de l’API périmée")
    finally:
        depot.write_bytes(old)
    units = json.loads((BASE / "autonomie/guide.json").read_text(encoding="utf-8"))
    for n, unit in enumerate(units, 1):
        attempt = status["stages"][n-1]["practice"]["attempts"]
        for i in range(attempt, attempt + len(unit["drills"])):
            drill = unit["drills"][i % len(unit["drills"])]
            grade_result = api("accompagnement", type="drill", step=n, attempt=i, value=drill["answers"][0])
            check(grade_result["ok"] and grade_result["why"] == drill["why"], f"Prévision incorrecte {n}")
    check(all(u["practice"]["best"] >= 2 for u in api("autonomie")["stages"]), "Entraînement incomplet")
    if interface:
        browser("bilan")
    print("Neuf épreuves et deux projets vérifiés sur le produit installé.", flush=True)


def verify_server(api, address, workspace, interface):
    """Le serveur utilisé par l’apprenant conserve ses données, indépendamment de la notation."""
    from urllib.request import Request, urlopen

    data = workspace / "ateliers/09-jpa/donnees"
    def snapshot():
        return {f.name: f.read_bytes() for f in data.glob("*") if f.is_file()}

    before = snapshot()
    grade = api("autonomie")["grades"]["projet-final"]
    check(grade["passed"] and not grade["changed"], "API de référence absente pour l’essai du client")
    check(not api("state")["serverRunning"], "Serveur déjà actif")
    if interface:
        subprocess.run(["node", str(ROOT / "scripts/test-serveur-final.cjs"), address, str(workspace)],
                       check=True, timeout=360)
    else:
        def http(method, path, body=None):
            request = Request("http://127.0.0.1:8080/taches" + path, method=method,
                              data=json.dumps(body).encode() if body else None,
                              headers={"Content-Type": "application/json"})
            with urlopen(request, timeout=15) as result:
                return json.load(result)

        for restart in (False, True):
            launch = api("terminal", cmd="atelier final demarrer")
            check(launch["exitCode"] == 0, launch["output"])
            try:
                check(api("state")["activeLesson"] == "projet-final", "Mauvais serveur")
                if not restart:
                    check(http("GET", "/bilan")["total"] == 0, "Les données de l’atelier 9 sont visibles")
                    task = http("POST", "", {"titre": "Départ"})
                    http("PATCH", f'/{task["id"]}', {"statut": "FAITE"})
                check(http("GET", "/bilan") == {"aFaire": 0, "faites": 1, "total": 1},
                      "Bilan après modification ou relance incorrect")
            finally:
                check(api("terminal", cmd="atelier arreter")["exitCode"] == 0, "Arrêt du projet impossible")
    check(not api("state")["serverRunning"], "Serveur du projet encore actif")
    check(api("autonomie")["grades"]["projet-final"] == grade, "Un lancement manuel a changé le bilan")
    check(before == snapshot(), "Les données de l’atelier 9 ont changé")
    print("Serveur de démonstration et évaluation indépendants.", flush=True)
