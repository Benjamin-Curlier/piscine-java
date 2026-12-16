"""Valide les départs, les corrigés et le redémarrage réel de l’API du parcours."""
import argparse
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import tempfile
import time
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
LABS = ROOT / 'ateliers'
MVN = os.getenv('MVN', 'mvn')
MAVEN = shutil.which(MVN) or str(Path(MVN).resolve())


def check(ok, message):
    if not ok:
        raise AssertionError(message)


def verify_maven(lab, target, solution, offline):
    project = target / lab.name
    shutil.copytree(lab, project, ignore=shutil.ignore_patterns('target', 'solution', 'donnees', 'correction.md'))
    if solution:
        shutil.copytree(lab / 'solution', project / 'src/main/java', dirs_exist_ok=True)
    package = solution and lab.name.startswith(('08-', '09-'))
    cmd = [MAVEN, '-B', '-ntp', '-DfailIfNoTests=true', '-f', str(project / 'pom.xml'),
           'clean', 'package' if package else 'test']
    if offline:
        cmd.append('-o')
    result = subprocess.run(cmd, cwd=ROOT, timeout=360, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    reports = project / 'target/surefire-reports'
    suites = [ET.parse(p).getroot() for p in reports.glob('TEST-*.xml')]
    count = sum(int(s.get('tests')) for s in suites)
    errors = sum(int(s.get('errors')) + int(s.get('skipped')) for s in suites)
    failures = sum(int(s.get('failures')) for s in suites)
    name = lab.name + (' corrigé' if solution else ' départ')
    print(f'{name} — {count} tests, {failures} échecs attendus, {errors} erreurs ou tests ignorés', flush=True)
    valid = (result.returncode == 0 and not failures) if solution else (result.returncode != 0 and failures > 0)
    if not (count and not errors and valid):
        print(result.stdout.decode('utf-8', errors='replace')[-6000:])
        raise AssertionError('Verdict inattendu pour ' + name)
    if package:
        verify_server(project, lab.name.startswith('09-'))


def verify_console(lab):
    # La démonstration a lieu hors du dossier source, avec une vraie fermeture du programme.
    with tempfile.TemporaryDirectory(prefix="pj menu ") as folder:
        project = Path(folder)
        for source in ("src/main/java", "solution", "exemple-formateur/src"):
            shutil.copytree(lab / source, project, dirs_exist_ok=True)
        data = project / "donnees/taches.csv"

        def run(scenario):
            process = subprocess.run(
                ["java", "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "fr/piscine/taches/Main.java"],
                cwd=project, input=scenario.encode("utf-8"), capture_output=True, timeout=30)
            check(process.returncode == 0, process.stderr.decode("utf-8", errors="replace"))
            return process.stdout.decode("utf-8").splitlines()

        first = run("ajouter\nÉcrire\nsauver\n")
        check("Tâche 1 créée." in first and data.read_text(encoding="utf-8") == "1,Écrire,A_FAIRE\n", first)
        data.write_text("7,Écrire,FAITE\n8,Erreur,\n2,Lire,A_FAIRE\n", encoding="utf-8")
        lines = run("ajouter\n  \najouter\nA,B\najouter\nLire\nfait 999\nfait abc\nfait 2\nlister\nquitter\n")
        for expected in ["Ligne 2 ignorée.", "Tâche 8 créée.", "Tâche introuvable pour le numéro 999.",
                         "Indiquez un nombre après fait.", "2 | Lire | FAITE", "8 | Lire | A_FAIRE"]:
            check(expected in lines, lines)
        check(sum("Un titre est obligatoire" in line for line in lines) == 2, lines)
        after = run("lister\nquitter\n")
        check([line for line in after if " | " in line] == [
            "7 | Écrire | FAITE", "2 | Lire | FAITE", "8 | Lire | A_FAIRE"], after)
        # Excel enregistre souvent le CSV avec une marque BOM. La première tâche doit survivre.
        data.write_bytes("\ufeff7,Écrire,FAITE\r\n2,Lire,A_FAIRE\r\n".encode("utf-8"))
        marked = run("lister\nquitter\n")
        check("Ligne 1 ignorée." not in marked and "7 | Écrire | FAITE" in marked, marked)
        check(data.read_text(encoding="utf-8") == "7,Écrire,FAITE\n2,Lire,A_FAIRE\n", data.read_text(encoding="utf-8"))
        print("Projet individuel vérifié sur quatre lancements.", flush=True)


def verify_server(project, persistent):
    jar = next((project / 'target').glob('*.jar'))
    with socket.socket() as sock:
        sock.bind(('127.0.0.1', 0))
        port = sock.getsockname()[1]
    url = f'http://127.0.0.1:{port}'

    def request(method='GET', path='/taches', body=None, expected=200):
        data = json.dumps(body).encode() if body is not None else None
        req = Request(url + path, method=method, data=data, headers={'Content-Type': 'application/json'})
        try:
            response = urlopen(req, timeout=10)
        except HTTPError as error:
            response = error
        with response:
            payload = json.load(response)
            check(response.status == expected, f'{method} {path} — {response.status} {payload}')
            if expected == 201:
                check(response.headers.get('Location') == '/taches/' + str(payload['id']), 'Location incorrecte')
            return payload

    log = project / 'serveur.log'
    for restart in range(2):
        with log.open('wb') as out:
            server = subprocess.Popen(['java', '-jar', str(jar), f'--server.port={port}',
                                       '--server.address=127.0.0.1'], cwd=project, stdout=out, stderr=out)
        try:
            until = time.monotonic() + 90
            while True:
                try:
                    first = request()
                    break
                except URLError:
                    if server.poll() is not None or time.monotonic() > until:
                        raise
                    time.sleep(0.3)
            with urlopen(url + '/', timeout=10) as page:
                check('Mon client HTTP' in page.read().decode('utf-8'), 'Client de démonstration absent')
            if restart == 0:
                check(first == [], first)
                request('POST', body={'titre': '   '}, expected=400)
                request('GET', '/taches/999', expected=404)
                a = request('POST', body={'titre': "Lire l'article"}, expected=201)
                b = request('POST', body={'titre': 'Écrire'}, expected=201)
                check(a['id'] != b['id'], 'Identifiants identiques')
                for _ in range(2):
                    b = request('PATCH', '/taches/' + str(b['id']), {'statut': 'FAITE'})
                    check(b['statut'] == 'FAITE', b)
                check(request() == [a, b], 'Doublon ou modification perdue')
            elif persistent:
                check(first == [a, b], f'Données perdues au redémarrage. Attendu {[a, b]}, reçu {first}')
                check(request(path='/taches?statut=FAITE') == [b], 'Mauvais filtre')
                check(request(path='/taches?statut=A_FAIRE') == [a], 'Mauvais filtre')
                request(path='/taches?statut=INCONNU', expected=400)
            else:
                check(first == [], 'La liste de l’atelier 8 doit repartir de zéro')
        except Exception:
            print(log.read_text(encoding='utf-8', errors='replace')[-3000:])
            raise
        finally:
            server.terminate()
            try:
                server.wait(timeout=15)
            except subprocess.TimeoutExpired:
                server.kill()
                server.wait()
    print('HTTP réel et redémarrage vérifiés.', flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--offline', action='store_true')
    parser.add_argument('--only', type=int, nargs='+', default=list(range(1, 10)))
    parser.add_argument('--solutions-only', action='store_true')
    options = parser.parse_args()
    for number in options.only:
        lab = next(LABS.glob(f'{number:02}-*'))
        if number == 1:
            run = subprocess.run(['java', '-Dstdout.encoding=UTF-8', 'MesTaches.java'], cwd=lab, capture_output=True, check=True, timeout=30)
            lines = run.stdout.decode('utf-8', errors='replace').splitlines()
            check(len(lines) == 4 and lines[-1] == '15' and lines[0] == 'Tâche du jour', 'Premier programme inattendu')
            print('01 — premier programme exécuté', flush=True)
            continue
        if number == 6:
            verify_console(lab)
        for solved in ([True] if options.solutions_only else [False, True]):
            with tempfile.TemporaryDirectory(prefix='pj atelier ') as folder:
                target = Path(folder)
                shutil.copyfile(LABS / 'pom.xml', target / 'pom.xml')
                if number >= 8:
                    shutil.copytree(LABS / 'client', target / 'client')
                verify_maven(lab, target, solved, options.offline)


if __name__ == '__main__':
    main()
