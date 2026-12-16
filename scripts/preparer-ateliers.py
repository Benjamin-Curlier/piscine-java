"""Construit le complément Maven hors connexion de l’application et teste les ateliers.

Les tests en ligne remplissent un dépôt Maven vierge. Ce dépôt est emballé avec Maven
dans outils.zip, puis le paquet extrait doit suffire à rejouer les corrigés hors connexion.
"""
import argparse
import hashlib
import os
from pathlib import Path
import re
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
EPREUVES = [f'epreuve-{n}' for n in range(1, 10)]
# Fichiers lus par MavenTool dans le paquet extrait.
ESSENTIELS = ['maven/bin/m2.conf', 'maven/conf/settings.xml']
H2 = re.compile(r'repository/com/h2database/h2/[^/]+/h2-\d+\.\d+\.\d+\.jar')
# Les tests des ateliers 8 et 9 écrits avec la version 1.0.0 importent Mockito. Une exclusion ajoutée
# plus tard dans un POM ne doit pas le retirer du paquet sans que personne le remarque.
MOCKITO = re.compile(r'repository/org/mockito/mockito-core/([^/]+)/mockito-core-\1\.jar')
# Les scripts mvn découpent MAVEN_OPTS et MAVEN_ARGS sans tenir compte des guillemets sous Linux
# et macOS : un chemin entre guillemets y devient relatif. Le lanceur lit donc les chemins dans
# l’environnement et les transmet comme arguments distincts, espaces et accents compris.
LANCEUR_POSIX = '#!/bin/sh\nexec "$PISCINE_MAVEN" "-Dmaven.repo.local=$PISCINE_DEPOT" -s "$PISCINE_REGLAGES" "$@"\n'
LANCEUR_WINDOWS = ('@echo off\r\n'
                   'call "%PISCINE_MAVEN%" "-Dmaven.repo.local=%PISCINE_DEPOT%" -s "%PISCINE_REGLAGES%" %*\r\n'
                   'exit /b %ERRORLEVEL%\r\n')


def environnement(work, home, repository):
    """Variables des scripts de test : Maven de `home` et dépôt local `repository`, rien du poste."""
    windows = os.name == 'nt'
    maven = home / 'bin' / ('mvn.cmd' if windows else 'mvn')
    maven.chmod(0o755)
    lanceur = work / ('mvn-piscine.cmd' if windows else 'mvn-piscine')
    lanceur.write_text(LANCEUR_WINDOWS if windows else LANCEUR_POSIX, encoding='ascii', newline='')
    lanceur.chmod(0o755)
    env = dict(os.environ, MVN=str(lanceur), PYTHONUTF8='1', PISCINE_MAVEN=str(maven),
               PISCINE_DEPOT=str(repository), PISCINE_REGLAGES=str(home / 'conf/settings.xml'))
    # Ces options pourraient aussi désigner le cache Maven personnel du formateur.
    for key in ('MAVEN_OPTS', 'MAVEN_ARGS'):
        env.pop(key, None)
    return env


def tester(script, *args, env):
    subprocess.run([sys.executable, '-B', str(ROOT / 'scripts' / script), *args], env=env, check=True, cwd=ROOT)


def emballer(archive, home, repository):
    with ZipFile(archive, 'w', compression=ZIP_DEFLATED, compresslevel=2) as bundle:
        for folder, target in [(home, 'maven'), (repository, 'repository')]:
            for item in sorted(folder.rglob('*')):
                if not item.is_file() or item.name.endswith(('.lastUpdated', '.part', '.lock')):
                    continue
                bundle.write(item, target + '/' + item.relative_to(folder).as_posix())


def verifier_paquet(archive):
    """Refuse un paquet sans Maven complet, sans dépendances, sans le pilote H2 de l’étape 7 ou sans Mockito."""
    with ZipFile(archive) as bundle:
        names = set(bundle.namelist())
    jars = [name for name in names if name.startswith('repository/') and name.endswith('.jar')]
    problems = [f'{name} absent' for name in ESSENTIELS if name not in names]
    if not any(name.startswith('maven/boot/') and name.endswith('.jar') for name in names):
        problems.append('maven/boot/*.jar absent')
    if not jars:
        problems.append('aucune dépendance dans repository/')
    else:
        if not any(H2.fullmatch(name) for name in jars):
            problems.append('pilote H2 absent de repository/')
        if not any(MOCKITO.fullmatch(name) for name in jars):
            problems.append('Mockito absent de repository/')
    if problems:
        raise SystemExit('Paquet hors connexion incomplet : ' + ' ; '.join(problems))
    return len(jars)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--maven-zip', type=Path, help='Distribution officielle déjà téléchargée')
    options = parser.parse_args()
    OUT.mkdir(parents=True, exist_ok=True)
    result = OUT / 'outils.zip'
    # Un ancien paquet ne doit pas être livré avec des ateliers qu’il ne sait plus construire.
    result.unlink(missing_ok=True)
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
        # Aucun fichier provenant du cache Maven personnel du formateur.
        repository = work / 'repository'
        tester('test-ateliers.py', env=environnement(work, home, repository))
        bundle = work / 'outils.zip'
        emballer(bundle, home, repository)
        count = verifier_paquet(bundle)
        print(f'outils.zip · Maven et {count} fichiers .jar de dépendances.', flush=True)
        # Le paquet extrait doit suffire, comme sur le poste du stagiaire.
        extracted = work / 'paquet'
        with ZipFile(bundle) as zip_file:
            zip_file.extractall(extracted)
        env = environnement(work, extracted / 'maven', extracted / 'repository')
        tester('test-ateliers.py', '--offline', '--solutions-only', env=env)
        # Le jeu, les escales et les épreuves réutilisent les dépendances des ateliers, même sur un poste vierge.
        for script in ('test-luciole.py', 'test-escales.py'):
            tester(script, '--offline', '--solutions-only', env=env)
        tester('test-autonomie.py', '--offline', '--solutions-only', '--ids', *EPREUVES, env=env)
        # Départ en échec, corrigé, puis défaut volontaire de persistance que les tests doivent repérer.
        tester('test-autonomie.py', '--offline', '--ids', 'final', env=env)
        partial = result.with_name(result.name + '.part')
        shutil.copyfile(bundle, partial)
        os.replace(partial, result)
    print(result)


if __name__ == '__main__':
    main()
