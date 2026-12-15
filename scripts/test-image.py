"""Contrôle l'application produite par jpackage, sans recourir au JDK de Gradle."""
import argparse
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import tempfile
import time
from urllib.request import Request, urlopen
from urllib.error import URLError


def check(condition, message):
    if not condition:
        raise AssertionError(message)


def test_image(image, home, require_courses, require_labs):
    windows = os.name == 'nt'
    launcher = image / ('Piscine Java.exe' if windows else 'bin/Piscine Java')
    lib = image if windows else image / 'lib'
    runtime = lib / 'runtime/bin'
    exercises = lib / 'app/piscine/exercises'
    env = dict(os.environ, PISCINE_HOME=str(home), GIT_CONFIG_GLOBAL=os.devnull)
    for key in ('JAVA_HOME', 'JDK_HOME', 'PISCINE_GIT_HOME', 'JAVA_TOOL_OPTIONS', 'JDK_JAVA_OPTIONS'):
        env.pop(key, None)
    if windows:
        env['PATH'] = os.pathsep.join([env['SYSTEMROOT'], env['SYSTEMROOT'] + r'\System32'])
        check(not any(shutil.which(exe, path=env['PATH']) for exe in ['git', 'java', 'javac']),
              "Le test Windows doit être indépendant du PATH du poste")
    for exe in ('java', 'javac'):
        check((runtime / (exe + ('.exe' if windows else ''))).is_file(), f'{exe} absent du runtime')

    with socket.socket() as sock:
        sock.bind(('127.0.0.1', 0))
        port = sock.getsockname()[1]
    url = f'http://127.0.0.1:{port}/api/'
    work = home / 'workspace/exercises'

    def api(route, **body):
        data = json.dumps(body).encode() if body else None
        req = Request(url + route, data=data, headers={'Content-Type': 'application/json'})
        with urlopen(req, timeout=180) as response:
            return json.load(response)

    def exercise(code):
        return next(work.glob(code + '-*'))

    def solve(code):
        source = next(exercises.glob('module-*/' + code + '-*/solution/src'))
        shutil.copytree(source, exercise(code) / 'starter/src', dirs_exist_ok=True)

    def submit(group):
        result = api('terminal', cmd='submit ' + group)
        print(result['output'], flush=True)
        check(result['exitCode'] == 0, 'Échec de submit ' + group)
        return result['output']

    def status(code):
        return next(e['status'] for m in api('progress')['modules'] for sg in m['sousGroupes']
                    for e in sg['exos'] if e['id'] == code)

    proc = subprocess.Popen([launcher, '--port', str(port), '--headless'], cwd=home, env=env)
    try:
        until = time.monotonic() + 90
        while True:
            try:
                state = api('state')
                break
            except URLError:
                if proc.poll() is not None or time.monotonic() > until:
                    raise
                time.sleep(0.3)
        check(Path(state['repoRoot']).resolve() == work.parent.resolve(), 'Mauvais espace de travail')
        if require_courses:
            with urlopen(state['coursesUrl'], timeout=10) as response:
                check(response.status == 200, 'Cours indisponibles')
        check(len(list(work.glob('*/sujet.md'))) == 66, 'Sujets manquants')
        check(len(list(work.glob('*/tests/src/test/java'))) == 62, 'Tests publics manquants')
        check(not any(work.glob('*/tests-prives')) and not any(work.glob('*/solution')),
              'Contenu de référence copié chez le stagiaire')
        solve('1.1.1')
        first = submit('1.1')
        check(first.count('À FAIRE') == 2 and 'ÉCHEC' not in first, 'Exercices intacts pénalisés')
        solve('1.1.2')
        fiche = next(exercise('1.1.2').glob('starter/src/**/AffichageFormate.java'))
        fiche.write_text(fiche.read_text(encoding='utf-8').replace('Nom    :', 'Nom   :'), encoding='utf-8')
        second = submit('1.1')
        check('ligne 2, colonne 7' in second and 'une espace' in second, 'Différence mal située')
        check(status('1.1.1') == 'done' and status('1.1.2') != 'done', 'Premier rendu incorrect')
        for code in ('6.1.1', '6.2.1'):
            solve(code)
            submit(code[:3])
            check(status(code) == 'done', f'{code} non validé')
            report = exercise(code) / '.piscine/reports' / (code + '.json')
            check(json.loads(report.read_text(encoding='utf-8'))['success'], 'Rapport incohérent')
        lab = api('terminal', cmd='atelier 1')
        check(lab['exitCode'] == 0 and '15' in lab['output'], lab)
        check(not any((work.parent / 'ateliers').glob('*/solution')), 'Corrigé copié dans les ateliers')
        if require_labs:
            for number in (3, 7, 8, 9):
                src = next((lib / 'app/piscine/ateliers').glob(f'0{number}-*'))
                dest = work.parent / 'ateliers' / src.name
                if number == 3:
                    red = api('terminal', cmd='atelier 3')
                    check(red['exitCode'] == 1 and '2/3 tests' in red['output'], red)
                shutil.copytree(src / 'solution', dest / 'src/main/java', dirs_exist_ok=True)
                result = api('terminal', cmd=f'atelier {number}')
                print('Atelier', number, result['output'], flush=True)
                check(result['exitCode'] == 0 and 'tests réussis' in result['output'], result)
            launch = api('terminal', cmd='atelier 9 demarrer')
            check(launch['exitCode'] == 0, launch)
            try:
                with urlopen('http://127.0.0.1:8080/', timeout=10) as page:
                    check(b'Mon client HTTP' in page.read(), 'Client API absent')
            finally:
                check(api('terminal', cmd='atelier arreter')['exitCode'] == 0, 'Arrêt de l’API impossible')
        print('Image vérifiée.', flush=True)
    finally:
        # Le lanceur jpackage de Windows crée un deuxième processus pour la JVM.
        if windows and proc.poll() is None:
            subprocess.run(['taskkill.exe', '/PID', str(proc.pid), '/T', '/F'], check=True)
        elif proc.poll() is None:
            proc.terminate()
        try:
            proc.wait(timeout=10)
        except subprocess.TimeoutExpired:
            proc.kill()
            proc.wait()


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('image', type=Path)
    parser.add_argument('--require-courses', action='store_true')
    parser.add_argument('--require-labs', action='store_true')
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix='pj test ') as folder:
        test_image(args.image.resolve(), Path(folder).resolve(), args.require_courses, args.require_labs)
