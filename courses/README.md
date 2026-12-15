# Site de cours — Piscine Java

Site [Docusaurus 3](https://docusaurus.io/) hébergeant l'ensemble des cours de la Piscine Java.

## Prérequis

- **Node.js 22** pour reproduire le contrôle en intégration continue.
- **npm 9+**.

## Démarrage local

```bash
cd courses
npm ci
npm start
```

Le site s'ouvre sur `http://localhost:3000/` avec rechargement à chaud.

## Build de production

```bash
npm run build
```

Les fichiers statiques sont générés dans `courses/build/` (non versionné).

Pour prévisualiser le build :

```bash
npm run serve
```

## Structure

```
courses/
├── docs/                              # contenu pédagogique (versionné)
│   ├── intro.md                       # page d'accueil
│   ├── module-1-fondamentaux/
│   │   ├── _category_.json            # libellé et ordre du module dans la sidebar
│   │   ├── 1-1-installer-java.md      # chapitre
│   │   └── ...
│   ├── module-2-tableaux-chaines-methodes/
│   ├── module-3-poo/
│   ├── module-4-collections-generiques-lambdas/
│   ├── module-5-exceptions-io/
│   ├── module-6-tests-git/
│   ├── module-7-pour-aller-plus-loin/
│   ├── cap-spring/
│   └── parcours.md
├── src/                               # composants React custom (homepage, etc.)
├── static/                            # ressources statiques (images, etc.)
├── docusaurus.config.ts               # config principale
└── sidebars.ts                        # config sidebar (auto-générée depuis docs/)
```

## Conventions de rédaction

Tout chapitre doit suivre la structure et le ton définis dans la
[**charte de rédaction**](../docs/charte-redaction.md) (section 6 pour les chapitres de cours).

## Synchronisation du parcours

Depuis la racine du dépôt, `python scripts/sync-parcours.py` alimente la page
`docs/parcours.md`, les liens de lecture dans l’éditeur et le catalogue Markdown.
Le script utilise PyYAML. Les liens internes utilisent l’extension `.md`, par exemple
[le chapitre SQL](docs/cap-spring/sql.md) depuis ce fichier.

Marquez les exemples autonomes avec `java compile` dans l’ouverture du bloc.
Vérifiez-les avec `python scripts/check-lesson-snippets.py` et un JDK 25.

## Distribution

Le site statique est intégré au [paquet portable](../docs/deploiement-instructeur.md).
L’application le sert depuis la racine d’un serveur HTTP local. Le contenu de
`courses/build` doit être présent au moment du lancement de `jpackageApp`.
