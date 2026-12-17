/* Règles de diagnostic partagées par Lumi et le dépannage (aide.js). Lancé par WebScriptsTest. */
"use strict";
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const inserted = [];
const context = vm.createContext({
  html: value => String(value),
  document: {createElement: () => ({innerHTML:"", querySelector: () => ({}), querySelectorAll: () => []})}
});
const source = fs.readFileSync(path.join(process.argv[2], "aide.js"), "utf8");
const Rescue = vm.runInContext(source + "\n;Rescue", context);
const panel = {insertBefore: node => inserted.push(node), querySelector: () => null};
const quiz = output => {
  inserted.length = 0;
  Rescue.offer(panel, output);
  return inserted[0]?.innerHTML || "";
};

// Sorties réelles de WorkshopReport, obtenues avec Maven sur les ateliers et le projet final.
// Projet final : DepotJpa.enregistrer ne modifie plus l’entité suivie (défaut introduit par test-autonomie.py).
const transaction = "1/3 tests réussis.\n• retrouverLaReleveApresRedemarrage\n  Statut après redémarrage\n  attendu : FAITE\n"
  + "  obtenu  : A_FAIRE\n• distinguerDeuxNumerosEtConserverLesFiltres\n  Une seule tâche terminée\n  attendu : 1\n"
  + "  obtenu  : 0\nOuvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n";
// Projet final : corrigé de l’atelier 9 et BilanTaches de départ. Chaque échec commence par le nom du test.
const bilan = "1/3 tests réussis.\n• retrouverLaReleveApresRedemarrage\n  Bilan du port\n  3 vérifications échouent :\n"
  + "  – Nombre à faire\n    attendu : 2\n    obtenu  : 0\n  – Nombre terminé\n    attendu : 1\n    obtenu  : 0\n"
  + "  – Nombre total\n    attendu : 3\n    obtenu  : 0\n• distinguerDeuxNumerosEtConserverLesFiltres\n  Bilan du port\n"
  + "  3 vérifications échouent :\n  – Nombre à faire\n    attendu : 1\n    obtenu  : 0\n  – Nombre terminé\n"
  + "    attendu : 1\n    obtenu  : 0\n  – Nombre total\n    attendu : 2\n    obtenu  : 0\n"
  + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n";
// Atelier 3 : getFirst() sur une liste vide.
const emptyList = "1/3 tests réussis.\n• refuseUnTitreComposeDEspaces\n  a échoué : NoSuchElementException\n"
  + "• refuseLeTexteVide\n  a échoué : NoSuchElementException\n"
  + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n";
// Atelier 3 : TitresTest.java modifié, sa version fournie échoue (fixture atelier-3-modifie de WorkshopReportTest).
const provided = "Vos tests : 4/4 réussis, mais un test fourni échoue.\n"
  + "Vous avez modifié TitresTest.java : c’est permis, mais la version fournie de ce fichier s’exécute aussi, et elle échoue :\n"
  + "• refuseUnTitreComposeDEspaces\n  Trois espaces ne décrivent aucune tâche\n  attendu : false\n  obtenu  : true\n"
  + "Le test fourni reste exigé. Comparez son exemple au résultat de votre méthode.\n";
// Atelier 9 : findByStatusOrderByIdAsc au lieu de findByStatutOrderByIdAsc (fixture atelier-9-contexte).
const property = "1/9 tests réussis.\n• listeAccessibleEnJson\n"
  + "  Spring n’a pas pu démarrer : No property 'status' found for type 'EntiteTache'; Did you mean 'statut'\n"
  + "• creationLectureEtModificationConserventLaMemeAdresse\n  Spring n’a pas pu démarrer : même cause que ci-dessus.\n"
  + "Ouvrez le premier test en échec. Comparez son exemple au résultat de votre méthode.\n";

// Texte exact de PracticeServer.busy(8080), vérifié mot pour mot par PracticeServerTest.
const busy = "Le port 8080 est déjà utilisé par un autre programme, par exemple une application lancée depuis un autre éditeur "
  + "ou une deuxième Piscine Java. Fermez ce programme, ou redémarrez l’ordinateur si vous ne le trouvez pas, puis réessayez.\n";

// Messages réels de javac (en anglais), de la moulinette et des tests d’ateliers : chaque règle est atteinte.
const samples = [
  "Main.java:4: error: ';' expected",
  "Main.java:4: error: unclosed string literal",
  "Main.java:9: error: reached end of file while parsing",
  "Main.java:5: error: cannot find symbol",
  "Main.java:5: error: incompatible types: String cannot be converted to int",
  "Le type de la saisie ne correspond pas à la lecture demandée.",
  "Le délai est dépassé. Revoyez la condition d’arrêt de la boucle.",
  "Les tests se sont arrêtés avant leur verdict : votre code a arrêté Java (appel à System.exit, mémoire épuisée ou plantage).",
  "Première différence, ligne 2, colonne 7. Attendu une espace, obtenu « : ».",
  busy,
  "Arrêtez d’abord l’application avec atelier arreter.\n",
  "Impossible de lancer l’atelier. Le serveur précédent ne s’arrête pas. Ouvrez le Gestionnaire des tâches (Ctrl+Maj+Échap), cliquez sur Plus de détails s’il apparaît, ouvrez Détails, sélectionnez le processus java.exe dont le PID est 4242, puis cliquez sur Fin de tâche. Sinon, redémarrez l’ordinateur.",
  "Outils Maven absents. Utilisez la version complète de Piscine Java.",
  "[console] ▶ Exo 1.1.2  Tests réussis — terminez d’abord les exercices précédents du groupe",
  "org.h2.jdbc.JdbcSQLSyntaxErrorException: Column \"QUAI\" not found",
  transaction,
  "bilanApresRedemarrage() Entier attendu pour aFaire",
  "2/4 scénarios réussis.\nAprès les numéros 2 et 7, le numéro de Boussole doit dépasser 7.",
  "Status expected:<404> but was:<500>",
  "Compilation interrompue.\nMain.java:4: error: not a statement",
  "Compilation interrompue.\nLe test de cette activité lit et modifie lui-même la variable bateau.",
  emptyList,
  provided,
  property
];
const advices = samples.map(Rescue.advice);
advices.forEach((text, i) => assert.ok(text, "Aucun conseil pour : " + samples[i]));
assert.equal(new Set(advices).size, samples.length, "Deux messages différents tombent sur la même règle");

// Lumi et le dépannage suivent la même règle : les anciennes divergences sont réconciliées.
for (const output of ["Entier attendu pour aFaire", "Statut après redémarrage"]) {
  assert.notEqual(Rescue.advice(output), "", output);
  assert.notEqual(quiz(output), "", output);
}
assert.match(quiz("Main.java:4: error: ';' expected"), /Quelle ligne compile/);
assert.match(Rescue.advice("Main.java:4: error: ';' expected"), /point-virgule/);

// Serveur d’entraînement : le message du port, l’arrêt d’un serveur suivi et le processus bloqué ont chacun leur conseil.
const compileAdvice = Rescue.advice("Compilation interrompue.\nMain.java:4: error: not a statement");
const portAdvice = Rescue.advice(busy);
assert.match(portAdvice, /autre programme/);
assert.match(portAdvice, /redémarrez l’ordinateur/);
assert.doesNotMatch(portAdvice, /arreter/, "Arrêter le serveur de la Piscine ne libère pas le port");
for (const output of ["Arrêtez d’abord l’application avec atelier arreter.", "Arrêtez d’abord le serveur avec luciole arreter."]) {
  assert.match(Rescue.advice(output), /commande atelier arreter/, output);
}
for (const output of [
  "Le serveur précédent ne s’arrête pas. Ouvrez le Gestionnaire des tâches (Ctrl+Maj+Échap), cliquez sur Plus de détails s’il apparaît, ouvrez Détails, sélectionnez le processus java.exe dont le PID est 4242, puis cliquez sur Fin de tâche. Sinon, redémarrez l’ordinateur.",
  "Vérification impossible. Le serveur précédent ne s’arrête pas. Terminez le processus java dont le PID est 4242, par exemple avec la commande kill -9 4242. Sinon, redémarrez l’ordinateur.\nVérifiez les fichiers de la mission avec Mes fichiers, puis réessayez."
]) {
  assert.match(Rescue.advice(output), /Gestionnaire des tâches/, output);
  assert.match(Rescue.advice(output), /Plus de détails/, output);
  assert.match(Rescue.advice(output), /redémarrez l’ordinateur/, output);
}
// La note de PracticeServer.PREVIOUS précède la sortie de luciole 8 demarrer : seule l’erreur qui suit compte.
const previous = "Le serveur resté ouvert après une fermeture de l’application a été arrêté.\n";
assert.equal(Rescue.advice(previous + "Main.java:12: error: missing return statement"), compileAdvice);
assert.equal(Rescue.advice(previous + "Vérification interrompue. Lisez la première erreur. Vérifiez le fichier, le numéro de ligne et les outils disponibles.\n"
  + "[ERROR] COMPILATION ERROR :\n[ERROR] /luciole/src/main/java/fr/piscine/luciole/Navire.java:[42,5] missing return statement"), compileAdvice);
assert.equal(Rescue.advice(previous + busy), portAdvice);
assert.equal(Rescue.advice(previous + "Serveur prêt sur http://127.0.0.1:8080/?mode=memoire — arrêt avec atelier arreter.\n"), "");
assert.equal(Rescue.advice(previous), "");

// Note de l’étape 1 (ReferenceTests.updateNote) : son conseil prime sur la première erreur, qui vise le test fourni.
const note = "Compilation interrompue.\nLe test de cette activité lit et modifie lui-même la variable bateau. Dans "
  + "Etiquette.java, déclarez-la en haut de la classe, juste au-dessus de main, avec static, sans final ni private :\n"
  + "    static String bateau = \"Lune\";\nSi main déclare encore String bateau, supprimez cette ligne.\n"
  + "Détail du compilateur :\n/espace/ateliers/escales/enquete-1/src/test/java/fr/piscine/escale/EtiquetteTest.java:30: error: ";
for (const error of ["cannot find symbol", "cannot assign a value to final variable bateau", "bateau has private access in Etiquette"]) {
  assert.match(Rescue.advice(note + error), /au-dessus de main, avec static, sans final ni private/, error);
  assert.match(Rescue.advice(note + error), /ne le modifiez pas/, error);
}

// Une valeur fausse n’est pas un problème d’espace, même si la moulinette indique une colonne.
const wrongValue = "✗ leNomPuisLaReserveApresLeTrajet() attendu : \"Aube\\n17\\n\" obtenu : \"Port\\n10\\n\"\n"
  + "    Première différence, ligne 1, colonne 1. Attendu « A », obtenu « P ».";
assert.equal(Rescue.advice(wrongValue), "");
assert.equal(quiz(wrongValue), "");
const missingSpace = "Première différence, ligne 1, colonne 2. Attendu une espace, obtenu « B ».";
assert.match(Rescue.advice(missingSpace), /chaque espace/);
assert.match(quiz(missingSpace), /« A  B »/);
// Échecs des ateliers vérifiés par Maven (WorkshopReport) : le type de l’exception est nommé.
const inputAdvice = Rescue.advice("Le type de la saisie ne correspond pas à la lecture demandée.");
assert.equal(Rescue.advice("1/3 tests réussis.\n• lireLesDurees\n  a échoué : NoSuchElementException — No line found\n"), inputAdvice);
// Sans message, l’exception vient d’un Scanner au bout de la saisie ou d’une liste vide : le conseil cite les deux.
const bareAdvice = Rescue.advice("1/3 tests réussis.\n• lireLesDurees\n  a échoué : NoSuchElementException\n");
assert.notEqual(bareAdvice, inputAdvice);
assert.match(bareAdvice, /lit au clavier/);
assert.match(bareAdvice, /isEmpty\(\) avant getFirst\(\)/);
assert.equal(Rescue.advice(emptyList), bareAdvice);
assert.equal(Rescue.advice("Exception in thread \"main\" java.util.NoSuchElementException\n\tat java.base/java.util.Scanner.throwFor"), bareAdvice);
for (const output of ["2/3 tests réussis.\n• trouverUneTache\n  a échoué : NoSuchElementException — No value present\n",
  "Exception in thread \"main\" java.util.NoSuchElementException: No value present"]) {
  assert.notEqual(Rescue.advice(output), inputAdvice, output);
}
assert.equal(Rescue.advice("1/6 tests réussis.\n• creationLectureEtModificationConserventLaMemeAdresse\n"
  + "  a échoué : AssertionError — Status expected:<201> but was:<405>\n"), Rescue.advice("Status expected:<404> but was:<500>"));
// Arrêt de Java (FailureText.stopped) : la ligne de l’erreur de mémoire contient « Error: », mais ce n’est pas
// une erreur de compilation. Le même conseil vaut avec Maven (ateliers) et sans Maven (escales, exercices).
const stopped = "Les tests se sont arrêtés avant leur verdict : votre code a arrêté Java (appel à System.exit, mémoire épuisée ou plantage).\n";
const stopAdvice = Rescue.advice(stopped);
assert.match(stopAdvice, /System\.exit/);
assert.notEqual(stopAdvice, compileAdvice);
for (const output of [
  stopped + "java.lang.OutOfMemoryError: Java heap space\nRetirez les appels à System.exit et vérifiez qu’aucune boucle ne remplit la mémoire, puis relancez.\n",
  stopped + "Arrêt pendant les tests de la version fournie de TitresTest.java.\n",
  "Les tests publics se sont arrêtés avant leur verdict : votre code a arrêté Java (appel à System.exit, mémoire épuisée ou plantage)."
]) {
  assert.equal(Rescue.advice(output), stopAdvice, output);
}
// Projet final : le bilan garde son conseil, même si chaque échec commence par le nom d’un test de la relève.
const bilanAdvice = Rescue.advice("bilanApresRedemarrage() Entier attendu pour aFaire");
assert.equal(Rescue.advice(bilan), bilanAdvice);
assert.doesNotMatch(Rescue.advice(bilan), /DepotJpa/);
assert.match(Rescue.advice(transaction), /DepotJpa\.enregistrer/);
// Test fourni en échec : un conseil plus précis sur son échec passe avant (ici, la colonne d’une espace).
const providedAdvice = Rescue.advice(provided);
assert.match(providedAdvice, /celle fournie échoue/);
for (const output of ["Vos tests : 3/3 réussis, mais des tests fournis échouent.\n", "Les tests fournis restent exigés. Comparez le premier cas en échec au sujet.\n"]) {
  assert.equal(Rescue.advice(output), providedAdvice, output);
}
assert.notEqual(Rescue.advice(provided + "Première différence, ligne 1, colonne 4. Attendu une espace, obtenu « B ».\n"), providedAdvice);
assert.notEqual(Rescue.advice(provided.replace("attendu : false", "a échoué : AssertionError — Status expected:<201> but was:<405>")), providedAdvice);
assert.match(Rescue.advice(property), /propriété absente de l’entité/);
assert.equal(Rescue.advice(""), "");
assert.equal(Rescue.advice(undefined), "");
console.log("Règles de diagnostic vérifiées : " + samples.length + " messages réels.");
