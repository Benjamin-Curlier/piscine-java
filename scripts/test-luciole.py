"""Vérifie les neuf contributions successives puis joue en console et avec la vraie API."""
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
from urllib.parse import quote
from urllib.request import Request, urlopen
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
GAME = ROOT / 'ateliers/luciole'
PKG = Path('fr/piscine/luciole')
MISSIONS = ['Depart', 'Navigation', 'Eclairage', 'Traversee', 'Palmares',
            'Carnet', 'Journal', 'Capitainerie', 'Archives']
TRAJET = 'OONNNNEEEESSSSOO'
MVN = os.getenv('MVN', 'mvn')
MAVEN = shutil.which(MVN) or str(Path(MVN).resolve())


def check(ok, message):
    if not ok:
        raise AssertionError(message)


def maven(project, offline, test=None, fail=False, package=False):
    cmd = [MAVEN, '-B', '-ntp', '-DfailIfNoTests=true', '-f', str(project / 'pom.xml'),
           'clean', 'package' if package else 'test']
    if offline:
        cmd.append('-o')
    if test:
        cmd.append('-Dtest=' + test)
    run = subprocess.run(cmd, cwd=ROOT, timeout=300, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    reports = project / 'target/surefire-reports'
    suites = [ET.parse(p).getroot() for p in reports.glob('TEST-*.xml')]
    count = sum(int(s.get('tests')) for s in suites)
    errors = sum(int(s.get('errors')) + int(s.get('skipped')) for s in suites)
    failures = sum(int(s.get('failures')) for s in suites)
    if not count or errors or (failures > 0) != fail or (run.returncode != 0) != fail:
        print(run.stdout.decode('utf-8', errors='replace')[-6000:])
        raise AssertionError(f'Verdict inattendu {project.name} {test} — {count}, {failures}, {errors}')
    print(f'{test or project.name} · {count} tests, {failures} échecs'
          + (' attendus' if fail else ''), flush=True)
    return count


def console(project):
    def play(commands, *args):
        process = subprocess.run(['java', '-Dstdout.encoding=UTF-8', '-cp', 'target/classes',
                                  'fr.piscine.luciole.ConsoleLuciole', *args], cwd=project,
                                 capture_output=True, input=commands.encode('utf-8'), timeout=20)
        check(process.returncode == 0, process.stderr.decode('utf-8', errors='replace'))
        return process.stdout.decode('utf-8')

    print('Essai du trajet et du carnet en console.', flush=True)
    check('22|4|ABC|true|true|120' in play('', '--trajet', TRAJET), 'Rejeu incorrect')
    for order, course in {'ACB': 'OONEEEEOONNNSSSS', 'BAC': 'NNNNOOSSSEEEEOOS',
                          'BCA': 'NNNNEESSSOOOOEES', 'CAB': 'NEEOOOONNNEESSSS',
                          'CBA': 'NEEOONNNOOSSSEES'}.items():
        check(f'22|4|{order}|true|true|120' in play('', '--trajet', course), 'Route incorrecte ' + order)
    print('Six ordres de visite vérifiés en seize coups chacun.', flush=True)
    for pseudo in ['Nova', 'Lise']:
        output = play('\n'.join('S' + TRAJET) + '\n', '--carnet', pseudo)
        check('Retour au port avec 120 points.' in output and 'Cap impossible' in output, output)
    data = project / 'donnees/scores.csv'
    check(data.read_text(encoding='utf-8').splitlines() == ['pseudo,points', 'Nova,120', 'Lise,120'], data)


def network(project, persistent=True):
    jar = next((project / 'target').glob('*.jar'))
    with socket.socket() as sock:
        sock.bind(('127.0.0.1', 0))
        port = sock.getsockname()[1]
    root = f'http://127.0.0.1:{port}'

    def api(path, method='GET', obj=None, status=200):
        body = json.dumps(obj).encode() if obj is not None else None
        req = Request(root + '/api/' + path, method=method, data=body, headers={'Content-Type': 'application/json'})
        try:
            response = urlopen(req, timeout=10)
        except HTTPError as error:
            response = error
        with response:
            data = response.read().decode('utf-8')
            check(response.code == status, (path, response.code, data[:300]))
            if status >= 400 or path.endswith('csv'):
                return data
            result = json.loads(data)
            if status == 201:
                check(response.headers.get('Location') == f"/api/parties/{result['id']}", response.headers)
            return result

    def start(log):
        cmd = ['java', '-jar', str(jar), '--server.address=127.0.0.1', f'--server.port={port}']
        if not persistent:
            cmd.append('--spring.datasource.url=jdbc:h2:mem:escale8')
        process = subprocess.Popen(cmd, cwd=project, stdout=log, stderr=subprocess.STDOUT)
        try:
            for _ in range(240):
                if process.poll() is not None:
                    break
                try:
                    api('classement')
                    return process
                except (URLError, TimeoutError):
                    time.sleep(.25)
            raise AssertionError('Démarrage du serveur impossible.')
        except BaseException:
            stop(process)
            raise

    def stop(process):
        process.terminate()
        try:
            process.wait(timeout=10)
        except subprocess.TimeoutExpired:
            process.kill()
            process.wait(timeout=5)

    def move(game, cap, status=200):
        return api(f"parties/{game['id']}", 'PATCH', {'cap': cap, 'energie': game['energie']}, status)

    logname = project / 'target/test-http.log'
    with logname.open('ab') as log:
        process = start(log)
        pseudo = 'Élie'
        query = 'parties?pseudo=' + quote(pseudo)
        try:
            api('parties', 'POST', {'pseudo': ' '}, 400)
            api('parties/9999', status=404)
            begin = api('parties', 'POST', {'pseudo': pseudo}, 201)
            check(begin['position'] == 22 and begin['energie'] == 20, begin)
            move(begin, 'S', 422)
            move(begin, 'X', 400)
            game = move(begin, TRAJET[0])
            move(begin, TRAJET[0], 409)
            for cap in TRAJET[1:4]:
                game = move(game, cap)
            check(game['phares'] == 'A' and game['energie'] == 16, game)
            check(api('classement') == [], 'Partie non terminée classée')
            if persistent:
                check(api(query) == [game], game)
        finally:
            stop(process)
        process = start(log)
        try:
            if not persistent:
                api(f"parties/{game['id']}", status=404)
                print('Mission 8 · la mémoire est vide après arrêt.', flush=True)
                return
            check(api(query) == [game] and api(f"parties/{game['id']}") == game, 'Reprise incomplète')
            check(api('parties?pseudo=Noa') == [], 'Pseudo incorrect')
            for cap in TRAJET[4:]:
                game = move(game, cap)
            check(game['gagnee'] and game['points'] == 120 and game['finie'], game)
            move(game, 'O', 409)
            for player, route in [(pseudo, 'NS' + TRAJET), ('Noa', 'NSNS' + TRAJET), ('Lise', 'NS' * 10)]:
                state = api('parties', 'POST', {'pseudo': player}, 201)
                for cap in route:
                    state = move(state, cap)
                check(state['finie'] and state['gagnee'] == (player != 'Lise'), state)
            check(api(query) == [] and api('parties?pseudo=Lise') == [], 'Reprise après fin de partie')
            scores = [{'pseudo': pseudo, 'points': 120}, {'pseudo': 'Noa', 'points': 100}]
            check(api('classement') == scores, api('classement'))
            check(api('classement.csv') == 'pseudo,points\nÉlie,120\nNoa,100\n', 'Export incorrect')
        finally:
            stop(process)
        process = start(log)
        try:
            check(api('classement') == scores, 'Classement perdu')
        finally:
            stop(process)
    print('Mission 9 · HTTP, sauvegarde, reprise, classement et CSV validés.', flush=True)


def verify(project, offline, corrected_only):
    shutil.copytree(GAME, project, ignore=shutil.ignore_patterns('target', 'solution', 'donnees'))
    for i, name in enumerate(MISSIONS, 1):
        if not corrected_only:
            maven(project, offline, f'Etape{i}Test', fail=True)
        filename = name + '.java'
        shutil.copyfile(GAME / 'solution' / PKG / filename, project / 'src/main/java' / PKG / filename)
    check(maven(project, offline, package=True) >= 27, 'Tests du jeu absents')
    console(project)
    network(project, persistent=False)
    network(project)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--offline', action='store_true')
    parser.add_argument('--solutions-only', action='store_true')
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix='pj luciole ') as folder:
        verify(Path(folder) / 'luciole', args.offline, args.solutions_only)
