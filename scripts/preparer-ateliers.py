"""Construit le complément Maven hors connexion de l’application et teste les ateliers."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
from urllib.request import urlopen
from zipfile import ZipFile, ZIP_DEFLATED

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'moulinette/gui/build/ateliers'
VERSION = '3.9.9'
ARCHIVE = f'apache-maven-{VERSION}-bin.zip'
BASE = 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven'
DIGEST = '4ec3f26fb1a692473aea0235c300bd20f0f9fe741947c82c1234cefd76ac3a3c'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--maven-zip', type=Path, help='Distribution officielle déjà téléchargée')
    options = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='pj-outils-') as name:
        work = Path(name)
        archive = options.maven_zip or work / ARCHIVE
        if not options.maven_zip:
            with urlopen(f'{BASE}/{VERSION}/{ARCHIVE}', timeout=120) as source, archive.open('wb') as dest:
                shutil.copyfileobj(source, dest)
        if hashlib.sha256(archive.read_bytes()).hexdigest() != DIGEST:
            raise SystemExit('Empreinte de Maven inattendue')
        with ZipFile(archive) as zip_file:
            zip_file.extractall(work)
        home = work / f'apache-maven-{VERSION}'
        maven = home / 'bin' / ('mvn.cmd' if os.name == 'nt' else 'mvn')
        maven.chmod(0o755)
        # Aucun fichier provenant du cache Maven personnel du formateur.
        repository = work / 'repository'
        env = dict(os.environ, MVN=str(maven), PYTHONUTF8='1',
                   MAVEN_OPTS=f'-Dmaven.repo.local="{repository}"',
                   MAVEN_ARGS=f'-s "{home / "conf/settings.xml"}"')
        test = [sys.executable, str(ROOT / 'scripts/test-ateliers.py')]
        subprocess.run(test, env=env, check=True, cwd=ROOT)
        subprocess.run(test + ['--offline', '--solutions-only'], env=env, check=True, cwd=ROOT)
        # Le jeu, les escales et les épreuves réutilisent les dépendances des ateliers, même sur un poste vierge.
        for name in ('test-luciole.py', 'test-escales.py', 'test-autonomie.py'):
            subprocess.run([sys.executable, '-B', str(ROOT / 'scripts' / name), '--offline', '--solutions-only'],
                           env=env, check=True, cwd=ROOT)
        with ZipFile(OUT / 'outils.zip', 'w', compression=ZIP_DEFLATED, compresslevel=2) as bundle:
            for folder, target in [(home, 'maven'), (repository, 'repository')]:
                for item in sorted(folder.rglob('*')):
                    if not item.is_file() or item.name.endswith(('.lastUpdated', '.part', '.lock')):
                        continue
                    bundle.write(item, target + '/' + item.relative_to(folder).as_posix())
    print(OUT / 'outils.zip')


if __name__ == '__main__':
    main()
