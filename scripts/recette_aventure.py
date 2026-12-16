"""Vérification du jeu sur un profil de test temporaire créé par scripts/test-image.py."""
from pathlib import Path
import subprocess
import tempfile


def check(ok, detail):
    if not ok:
        raise AssertionError(detail)


def plateau(url, mode, reprise=False):
    cmd = ['node', str(Path(__file__).with_name('test-plateau.cjs')), url, mode]
    if reprise:
        cmd.append('reprise')
    subprocess.run(cmd, check=True, timeout=100)


def page(address, chemin):
    """Page de la console graphique. La clé de session de l’adresse (?cle=…) la suit."""
    base, _, cle = address.partition('?')
    return base + chemin + ('&' + cle if cle else '')


def navigateur(url, workspace, fin=False):
    cmd = ['node', str(Path(__file__).with_name('test-aventure.cjs')), url, str(workspace)]
    subprocess.run(cmd + (['--fin'] if fin else []), check=True, timeout=160)
    if fin:
        guide = workspace.parent / 'Guide formateur.html'
        subprocess.run(['node', str(Path(__file__).with_name('guide-formateur.cjs')), str(guide)],
                       check=True, timeout=30)
        subprocess.run(['node', str(Path(__file__).with_name('test-guide.cjs')), str(guide),
                        str(workspace.parent / 'bilan-fin.json'), str(workspace.parent / 'bilan-debut.json')],
                       check=True, timeout=90)


def exercise(api, kind, step):
    name = f'{kind}-{step}'
    card = 'lesson?id=' + name
    command = 'luciole ' + ('' if kind == 'luciole' else kind + ' ') + str(step)
    lesson = api(card + '&correction=1')
    check(lesson['subject'] and lesson['files'] and lesson['tests'], name)
    check(not lesson['attempted'] and not lesson['answers'] and not lesson['correction'], name)
    if step == 1:
        result = api('trial', id=name, input='')
        check(not result['exitCode'], result)
    red = api('terminal', cmd=command)
    check(red['exitCode'] == 1 and 'tests réussis' in red['output'], (name, red))
    check(not api(card)['answers'], 'Aucune réponse sans demande')
    lesson = api(card + '&correction=1')
    check(lesson['correction'] and lesson['answers'], name)
    for answer in lesson['answers']:
        filename = answer['path'].split('/')[-1]
        target = next(item for item in lesson['files'] if item['path'].split('/')[-1] == filename)
        content = answer['content']
        if name == 'luciole-1':
            content = content.replace('"Brise"', '"Éclair"')
        result = api('save', id=name, path=target['path'], initial=target['content'], content=content)
        check(result['ok'], name)
    green = api('terminal', cmd=command)
    check(not green['exitCode'] and 'tests réussis' in green['output'], (name, green))
    print(name, '·', green['output'].splitlines()[0], flush=True)


def server(api, step, interface):
    for launch in range(step - 7):
        start = api('terminal', cmd=f'luciole {step} demarrer')
        check(not start['exitCode'], start)
        try:
            state = api('state')
            check(state['serverRunning'] and state['activeLesson'] == f'luciole-{step}', state)
            check(api('terminal', cmd='atelier 8 demarrer')['exitCode'] == 1, 'Second lancement autorisé')
            if interface:
                plateau('http://127.0.0.1:8080/' + ('?mode=memoire' if step == 8 else ''),
                        'memoire' if step == 8 else 'persistant', launch > 0)
        finally:
            check(api('terminal', cmd='luciole arreter')['exitCode'] == 0, 'Arrêt du jeu impossible')
        check(not api('state')['serverRunning'], 'Serveur encore actif')


def verify(api, address, workspace, interface):
    absolute = Path(api('state')['repoRoot']).resolve()
    check(absolute == workspace.resolve() and absolute.is_relative_to(Path(tempfile.gettempdir()).resolve()),
          'Un espace de test temporaire est requis')
    root = workspace / 'ateliers'
    check(not list(root.rglob('correction.md')) and not list(root.rglob('solution')), 'Corrigés dans le dépôt stagiaire')
    check((root / 'luciole/src/main/resources/static/mer.js').is_file(), 'Plateau absent')
    if interface:
        navigateur(address, workspace)
        plateau(page(address, 'cap/index.html?mode=essai'), 'essai')
    verified = 0
    for step in range(1, 10):
        for kind in ('luciole', 'enquete', 'defi'):
            exercise(api, kind, step)
            verified += 1
            if kind == 'luciole' and step <= 7:
                cmd = 'luciole trajet' if step == 4 else f'luciole pont {step}'
                actual = api('terminal', cmd=cmd + ' OONNNNEEEESSSSOO')
                check(actual['exitCode'] == 0 and 'Éclair' in actual['output'], actual)
                expected = ['22|20|', '22|20|', '22|20|ABC'][step-1] if step < 4 else '22|4|ABC|true|true|120'
                check(expected == actual['output'].splitlines()[0], actual)
                if interface:
                    plateau(page(address, f'cap/index.html?mode=java&mission={step}'), 'java')
                elif step >= 5:
                    podium = api('terminal', cmd=f'luciole regate {step} OONNNNEEEESSSSOO')
                    check('Nova,120' in podium['output'] and 'Ali' not in podium['output'], podium)
        if step >= 8:
            server(api, step, interface)
    check(verified == 27, verified)
    book = api('aventure')
    check(len(book['hints']) == 103 and len(book['cards']) == 36, 'Carnet incomplet')
    check(len(book['missions']) == 27 and all(m['attempts'] == 2 and m['passed'] and m['achieved']
                                            for m in book['missions']), 'Historique incomplet')
    if interface:
        navigateur(address, workspace, fin=True)
    print(f'{verified} activités vérifiées, du départ au corrigé.', flush=True)
