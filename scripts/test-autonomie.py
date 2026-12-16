"""Vérifie les départs, les solutions et les régressions du projet final sur une copie."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from importlib.util import module_from_spec, spec_from_file_location
import os
from pathlib import Path
import shutil
import tempfile

spec = spec_from_file_location("luciole", Path(__file__).with_name("test-luciole.py"))
luciole = module_from_spec(spec)
spec.loader.exec_module(luciole)
BASE = luciole.ROOT / "ateliers/autonomie"
JPA = BASE.parent / "09-jpa"


def verify(key, offline, solutions_only):
    source = BASE / key
    with tempfile.TemporaryDirectory(prefix="pj autonomie ") as tmp:
        project = Path(tmp) / key
        java = project / "src/main/java"
        shutil.copytree(source / "src", project / "src")
        shutil.copyfile(BASE / "pom.xml", project / "pom.xml")
        if key == "final":
            shutil.copytree(JPA / "src/main/java", java, dirs_exist_ok=True)
            shutil.copytree(JPA / "solution", java, dirs_exist_ok=True)
        if not solutions_only:
            luciole.maven(project, offline, fail=True)
        shutil.copytree(source / "solution", java, dirs_exist_ok=True)
        count = luciole.maven(project, offline)
        if key == "final" and not solutions_only:
            # La réponse du PATCH paraît correcte, mais la lecture après redémarrage doit échouer.
            depot = java / "fr/piscine/taches/DepotJpa.java"
            original = depot.read_text(encoding="utf-8")
            defect = original.replace("ligne.changerStatut(tache.statut());", "").replace(
                "return ligne.versTache();", "return tache;")
            if defect == original:
                raise ValueError("Le défaut de transaction n’a pas pu être introduit.")
            depot.write_text(defect, encoding="utf-8")
            luciole.maven(project, offline, fail=True)
        return count


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--solutions-only", action="store_true")
    parser.add_argument("--ids", nargs="+", choices=[f"epreuve-{i}" for i in range(1, 10)] + ["final"])
    args = parser.parse_args()
    ids = args.ids or [f"epreuve-{n}" for n in range(1, 10)] + ["final"]
    with ThreadPoolExecutor(max_workers=int(os.environ.get("PISCINE_JOBS", "2"))) as pool:
        results = list(pool.map(lambda key: verify(key, args.offline, args.solutions_only), ids))
    print(f"Corrigés vérifiés · {len(ids)} sur {len(ids)} · {sum(results)} tests réussis.")
