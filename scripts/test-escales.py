"""Vérifie chaque enquête et chaque défi de fin d’étape avec ses propres exemples."""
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
ROOT = luciole.ROOT
BASE = ROOT / 'ateliers/escales'


def verify(directory, offline, solutions_only):
    with tempfile.TemporaryDirectory(prefix="pj escale ") as temp:
        # Même position par rapport au POM des ateliers que chez le stagiaire.
        project = Path(temp) / 'escales' / directory.name
        shutil.copytree(directory, project, ignore=shutil.ignore_patterns('target', 'solution', 'donnees'))
        shutil.copy2(ROOT / 'ateliers/pom.xml', Path(temp) / 'pom.xml')
        if not solutions_only:
            luciole.maven(project, offline, fail=True)
        shutil.copytree(directory / 'solution', project / 'src/main/java', dirs_exist_ok=True)
        return luciole.maven(project, offline)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--offline', action='store_true')
    parser.add_argument('--solutions-only', action='store_true')
    parser.add_argument('--ids', nargs='+')
    args = parser.parse_args()
    ids = args.ids or [f'{kind}-{n}' for n in range(1, 10) for kind in ('enquete', 'defi')]
    with ThreadPoolExecutor(max_workers=int(os.environ.get("PISCINE_JOBS", "2"))) as pool:
        results = list(pool.map(lambda key: verify(BASE / key, args.offline, args.solutions_only), ids))
    print(f'{len(ids)} escales et {sum(results)} tests sur les corrigés validés.')
