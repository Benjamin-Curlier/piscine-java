"""Contrôle l'application produite par jpackage, sans recourir au JDK de Gradle."""
import argparse
import json
import os
from pathlib import Path
import secrets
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


def test_image(image, home, require_courses, require_labs, interface, catalogue, aventure, autonomie=False):
    windows = os.name == 'nt'
    launcher = image / ('Piscine Java.exe' if windows else 'bin/Piscine Java')
    lib = image if windows else image / 'lib'
    runtime = lib / 'runtime/bin'
    exercises = lib / 'app/piscine/exercises'
    # Clé de session connue du banc de test : l'API locale la réclame dans X-Piscine-Cle.
    cle = secrets.token_urlsafe(32)
    env = dict(os.environ, PISCINE_HOME=str(home), GIT_CONFIG_GLOBAL=os.devnull, PISCINE_GUI_CLE=cle)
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
    # Adresse ouverte par l'application : la page range la clé puis la retire de la barre d'adresse.
    address = f'http://127.0.0.1:{port}/?cle={cle}'
    work = home / 'workspace/exercises'

    def api(route, **body):
        data = json.dumps(body).encode() if body else None
        req = Request(url + route, data=data, headers={'Content-Type': 'application/json', 'X-Piscine-Cle': cle})
        with urlopen(req, timeout=180) as response:
            return json.load(response)

    def browser(*args):
        subprocess.run(['node', str(Path(__file__).with_name('test-interface.cjs')),
                        address, str(work.parent), *args], check=True, timeout=180)

    def exercise(code):
        return next(work.glob(code + '-*'))

    def solve(code):
        folder = 'src/test/java' if code.startswith('6.1.') else 'src/main/java'
        source = next(exercises.glob('module-*/' + code + '-*/solution/' + folder))
        shutil.copytree(source, exercise(code) / 'starter' / folder, dirs_exist_ok=True)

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
            check(state.get('coursesUrl'), 'Cours indisponibles')
            with urlopen(f'http://127.0.0.1:{port}/chapitres.json', timeout=10) as response:
                index = json.load(response)
            paths = [ch['url'] for ch in index['chapitres'].values()]
            check(len(set(paths)) == 58 and len(index['exercices']) == 66, 'Index incomplet')
            for path in ['', 'docs/intro/', 'docs/lancer-la-piscine/', 'docs/demarrage-rapide/',
                         'docs/parcours/', *paths]:
                with urlopen(state['coursesUrl'] + path, timeout=10) as response:
                    check(response.status == 200 and b'<h1' in response.read(), 'Cours introuvable ' + path)
            print('58 chapitres et pages d’accueil disponibles.', flush=True)
        check(len(list(work.glob('*/sujet.md'))) == 66, 'Sujets manquants')
        check(len(list(work.glob('*/tests/src/test/java'))) == 62, 'Tests publics manquants')
        check(not any(work.glob('*/tests-prives')) and not any(work.glob('*/solution')),
              'Contenu de référence copié chez le stagiaire')
        if interface:
            browser()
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
        minutes = '20' if interface else '15'
        check(lab['exitCode'] == 0 and lab['output'].splitlines()[-1] == minutes
              and 'Tâche du jour' in lab['output'], lab)
        for name in ('solution', 'correction.md'):
            copied = list((work.parent / 'ateliers').rglob(name))
            check(not copied, f'Corrigé copié dans les ateliers {copied}')
        if require_labs:
            check(not (work.parent / 'ateliers/06-fichier/exemple-formateur').exists(),
                  'Exemple formateur copié dans le projet')
            for number in (2, 3, 4, 5, 6, 7, 8, 9):
                src = next((lib / 'app/piscine/ateliers').glob(f'0{number}-*'))
                dest = work.parent / 'ateliers' / src.name
                if number == 3:
                    red = api('terminal', cmd='atelier 3')
                    check(red['exitCode'] == 1 and '2/3 tests' in red['output'], red)
                shutil.copytree(src / 'solution', dest / 'src/main/java', dirs_exist_ok=True)
                result = api('terminal', cmd=f'atelier {number}')
                print('Atelier', number, result['output'], flush=True)
                check(result['exitCode'] == 0 and 'tests réussis' in result['output'], result)
                if number == 6:
                    teacher = Path(__file__).resolve().parents[1] / 'ateliers/06-fichier/exemple-formateur/src'
                    shutil.copytree(teacher, dest / 'projet/src', dirs_exist_ok=True)
                    scenario = dest / 'projet/scenario.txt'
                    scenario.write_text("ajouter\nÉcrire une tâche\nfait 1\nquitter\n", encoding='utf-8')
                    saved = api('terminal', cmd='atelier projet')
                    check(saved['exitCode'] == 0 and 'Tâche 1 créée' in saved['output'], saved)
                    scenario.write_text("lister\nquitter\n", encoding='utf-8')
                    loaded = api('terminal', cmd='atelier projet')
                    check(loaded['exitCode'] == 0 and '1 | Écrire une tâche | FAITE' in loaded['output'], loaded)
                    print('Menu, création, sauvegarde automatique et relecture validés.', flush=True)
            launch = api('terminal', cmd='atelier 9 demarrer')
            check(launch['exitCode'] == 0, launch)
            try:
                with urlopen('http://127.0.0.1:8080/', timeout=10) as page:
                    check(b'Mon client HTTP' in page.read(), 'Client API absent')
                if interface:
                    browser('--client')
            finally:
                check(api('terminal', cmd='atelier arreter')['exitCode'] == 0, 'Arrêt de l’API impossible')
        if catalogue:
            # Les essais n’ouvrent pas la correction et ne modifient pas la progression.
            solve('1.1.3')
            trial = api('trial', id='1.1.3', input='Élodie Anne\n21')
            check(trial['exitCode'] == 0 and 'Bonjour Élodie Anne, vous avez 21 ans.' in trial['output'], trial)
            check(status('1.1.3') != 'done' and not api('lesson?id=1.1.3')['attempted'], 'Essai noté')
            missing = api('trial', id='1.1.3', input='Élodie Anne')
            check(missing['exitCode'] and 'Il manque une saisie' in missing['output'], missing)
            print('Essai libre et saisies accentuées vérifiés.', flush=True)
            # Traiter les groupes dans le même espace pour repérer les régressions de progression.
            groups = [sg for m in api('progress')['modules'] for sg in m['sousGroupes']]
            total = runnable = 0
            failures = []
            for group in groups:
                for ex in group['exos']:
                    lesson = api('lesson?id=' + ex['id'])
                    check(lesson['subject'] and lesson['files'], 'Fiche invalide ' + ex['id'])
                    runnable += int(lesson['runnable'])
                    solve(ex['id'])
                submit(group['id'])
                for ex in group['exos']:
                    code = ex['id']
                    report = exercise(code) / '.piscine/reports' / (code + '.json')
                    total += 1
                    if not report.exists() or not json.loads(report.read_text(encoding='utf-8'))['success']:
                        failures.append(code)
            pending = [ex['id'] for m in api('progress')['modules'] for sg in m['sousGroupes']
                       for ex in sg['exos'] if ex['status'] != 'done']
            check(runnable == 17, f'{runnable} exercices disponibles pour les essais libres')
            check(not failures and not pending and total == 66,
                  f'{total} exercices, rapports en erreur {failures}, non validés {pending}')
            print(f'Catalogue vérifié. {total} exercices et {len(groups)} groupes validés.', flush=True)
        if aventure:
            from recette_aventure import verify
            verify(api, address, work.parent, interface)
        if autonomie:
            from recette_autonomie import verify as verify_solo
            verify_solo(api, address, work.parent, interface)
            if require_labs:
                from recette_autonomie import verify_server
                verify_server(api, address, work.parent, interface)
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
    parser.add_argument('--catalogue', action='store_true', help='Soumettre les 66 solutions depuis le produit fini')
    parser.add_argument('--interface', action='store_true', help='Scénario navigateur avec playwright-core')
    parser.add_argument('--aventure', action='store_true', help='Tester Cap Luciole, les enquêtes, les défis et le carnet')
    parser.add_argument('--autonomie', action='store_true', help='Vérifier le guide, les épreuves et les deux projets individuels')
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix='pj test ') as folder:
        test_image(args.image.resolve(), Path(folder).resolve(), args.require_courses, args.require_labs,
                   args.interface, args.catalogue, args.aventure, args.autonomie)
