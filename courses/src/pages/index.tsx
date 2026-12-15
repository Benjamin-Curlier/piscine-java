import type {ReactNode} from 'react';
import {useState} from 'react';
import Link from '@docusaurus/Link';
import Layout from '@theme/Layout';
import HomepageFeatures from '@site/src/components/HomepageFeatures';
import Heading from '@theme/Heading';
import styles from './index.module.css';

function FirstRead(): ReactNode {
  const [picked, choose] = useState<number>();
  const values = [10, 15, 20];
  return (
    <section className={styles.sample} aria-labelledby="predict">
      <div className={styles.filename}>MesTaches.java</div>
      <pre><span>int</span> minutes = <b>15</b>;{'\n'}System.out.println(minutes);</pre>
      <div className={styles.quiz}>
        <strong id="predict">Quel nombre va s’afficher&nbsp;?</strong>
        <div className={styles.answers}>
          {values.map(n => (
            <button type="button" aria-pressed={picked === n} key={n} onClick={() => choose(n)}>
              {n}
            </button>
          ))}
        </div>
        <div aria-live="polite">
          {!picked ? 'Choisissez une réponse pour vérifier.'
            : picked === 15 ? 'Oui. La variable minutes contient 15.'
              : 'Relisez le nombre à droite du signe = puis réessayez.'}
        </div>
      </div>
    </section>
  );
}

export default function Home(): ReactNode {
  return (
    <Layout title="Les cours" description="Apprendre à programmer en Java, du premier affichage à une API Spring Boot testée.">
      <main>
        <header className={styles.hero}>
          <div className={styles.wrap}>
            <div className={styles.intro}>
              <span className={styles.kicker}>Les cours de Piscine Java</span>
              <Heading as="h1">Une tâche, neuf étapes pour apprendre Java.</Heading>
              <p>Affichez votre première tâche, enregistrez-la dans un fichier, puis retrouvez-la depuis votre navigateur avec Spring Boot.</p>
              <div className={styles.actions}>
                <Link className={styles.start} to="/docs/demarrage-rapide/">Mon premier essai <span aria-hidden="true">→</span></Link>
                <Link to="/docs/parcours/">Voir les neuf étapes</Link>
              </div>
            </div>
            <FirstRead />
          </div>
        </header>
        <HomepageFeatures />
      </main>
    </Layout>
  );
}
