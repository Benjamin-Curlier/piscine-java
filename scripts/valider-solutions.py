"""Valide les corrigés Maven et vérifie chaque mutation dans une copie indépendante."""
from concurrent.futures import ThreadPoolExecutor
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
MVN = os.getenv('MVN', 'mvn')
MAVEN = shutil.which(MVN) or str(Path(MVN).resolve())
TIMEOUT = 240


def verify(folder, mutant=None):
    name = folder.name
    with tempfile.TemporaryDirectory(prefix='solution-') as tmp:
        exercise = Path(tmp)
        for part in ('solution', 'tests', 'tests-prives'):
            if (folder / part).is_dir():
                shutil.copytree(folder / part, exercise / part,
                                ignore=shutil.ignore_patterns('target', '.piscine'))
        solution = exercise / 'solution'
        if mutant:
            name += '/' + mutant.name
            for source in mutant.rglob('*.java'):
                destination = solution / 'src/main/java' / source.relative_to(mutant)
                if not destination.is_file():
                    return False, f'{name} — classe de référence absente'
                shutil.copyfile(source, destination)
        try:
            result = subprocess.run(
                [MAVEN, '-B', '-q', '-DfailIfNoTests=true', '-f', str(solution / 'pom.xml'), 'test'],
                cwd=ROOT, capture_output=True, timeout=TIMEOUT,
            )
        except subprocess.TimeoutExpired as error:
            # Les autres vérifications continuent et le bilan final compte cette erreur.
            log = ((error.stdout or b'') + (error.stderr or b'')).decode('utf-8', errors='replace')
            return False, f'{name} — Maven interrompu après {TIMEOUT} s\n{log[-3000:]}'
        suites = [ET.parse(p).getroot() for p in (solution / 'target/surefire-reports').glob('TEST-*.xml')]
        executed = sum(int(s.get('tests', 0)) - int(s.get('skipped', 0)) for s in suites)
        failed = sum(len(s.findall('.//failure')) + len(s.findall('.//error')) for s in suites)
        # Un échec de compilation ou de lancement Maven ne prouve rien sur la suite modèle.
        if mutant and result.returncode and failed:
            return True, f'{name} — mutation détectée'
        if not mutant and not result.returncode and executed > 0 and not failed:
            return True, f'{name} — {executed} tests exécutés'
        log = (result.stdout + result.stderr).decode('utf-8', errors='replace')
        return False, f'{name} — verdict inattendu ({executed} tests, {failed} échecs)\n{log[:3000]}'


def main():
    exercises = sorted(p.parent.parent for p in (ROOT / 'exercises').glob('module-*/*/solution/pom.xml'))
    if not exercises:
        raise SystemExit('Aucun exercice trouvé')
    jobs = [(folder, None) for folder in exercises]
    jobs.extend((folder, mutant) for folder in exercises
                for mutant in sorted((folder / 'mutants').glob('*')) if mutant.is_dir())
    failures = 0
    with ThreadPoolExecutor(max_workers=int(os.getenv('PISCINE_JOBS', '2'))) as pool:
        for ok, message in pool.map(lambda args: verify(*args), jobs):
            print(('✓ ' if ok else '✗ ') + message, flush=True)
            failures += not ok
    print(f'{len(exercises)} solutions, {len(jobs) - len(exercises)} mutations, {failures} erreurs.')
    return int(bool(failures))


if __name__ == '__main__':
    raise SystemExit(main())
