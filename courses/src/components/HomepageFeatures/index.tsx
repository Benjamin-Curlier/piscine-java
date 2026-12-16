import type {ReactNode} from 'react';
import Link from '@docusaurus/Link';
import Heading from '@theme/Heading';
import styles from './styles.module.css';

const modules = [
  ['01 – 03', 'Lire et modifier', 'Variables, conditions, boucles et première méthode testée.', '/docs/demarrage-rapide/'],
  ['04 – 06', 'Construire le gestionnaire', 'Objets, listes, fichiers et projet individuel en console.', '/docs/cap-spring/projet/'],
  ['07 – 09', 'Ouvrir une API', 'Base de données, requêtes HTTP, tests web et persistance.', '/docs/cap-spring/sql/'],
];

export default function HomepageFeatures(): ReactNode {
  return (
    <section className={styles.content}>
      <Heading as="h2">Où reprendre le cours&nbsp;?</Heading>
      <div className={styles.grid}>
        {modules.map(([range, title, text, link]) => (
          <Link className={styles.item} to={link} key={range}>
            <span>Étapes {range}</span>
            <Heading as="h3">{title} <span aria-hidden="true">→</span></Heading>
            <p>{text}</p>
          </Link>
        ))}
      </div>
    </section>
  );
}
