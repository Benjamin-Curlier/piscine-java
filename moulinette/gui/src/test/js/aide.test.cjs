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

// Messages réels de javac (en anglais), de la moulinette et des tests d’ateliers : chaque règle est atteinte.
const samples = [
  "Main.java:4: error: ';' expected",
  "Main.java:4: error: unclosed string literal",
  "Main.java:9: error: reached end of file while parsing",
  "Main.java:5: error: cannot find symbol",
  "Main.java:5: error: incompatible types: String cannot be converted to int",
  "Le type de la saisie ne correspond pas à la lecture demandée.",
  "Le délai est dépassé. Revoyez la condition d’arrêt de la boucle.",
  "Première différence, ligne 2, colonne 7. Attendu une espace, obtenu « : ».",
  "Le port 8080 est occupé. Fermez le serveur précédent et réessayez.",
  "Outils Maven absents. Utilisez la version complète de Piscine Java.",
  "[console] ▶ Exo 1.1.2  Tests réussis — terminez d’abord les exercices précédents du groupe",
  "org.h2.jdbc.JdbcSQLSyntaxErrorException: Column \"QUAI\" not found",
  "distinguerDeuxNumerosEtConserverLesFiltres() Statut après redémarrage ==> expected: <FAITE> but was: <A_FAIRE>",
  "bilanApresRedemarrage() Entier attendu pour aFaire",
  "2/4 scénarios réussis.\nAprès les numéros 2 et 7, le numéro de Boussole doit dépasser 7.",
  "Status expected:<404> but was:<500>",
  "Compilation interrompue.\nMain.java:4: error: not a statement"
];
const advices = samples.map(Rescue.advice);
advices.forEach((text, i) => assert.ok(text, "Aucun conseil pour : " + samples[i]));
assert.equal(new Set(advices).size, samples.length, "Deux messages différents tombent sur la même règle");

// Lumi et le dépannage suivent la même règle : les anciennes divergences sont réconciliées.
for (const output of ["Entier attendu pour aFaire", "distinguerDeuxNumerosEtConserverLesFiltres()"]) {
  assert.notEqual(Rescue.advice(output), "", output);
  assert.notEqual(quiz(output), "", output);
}
assert.match(quiz("Main.java:4: error: ';' expected"), /Quelle ligne compile/);
assert.match(Rescue.advice("Main.java:4: error: ';' expected"), /point-virgule/);

// Une valeur fausse n’est pas un problème d’espace, même si la moulinette indique une colonne.
const wrongValue = "✗ leNomPuisLaReserveApresLeTrajet() attendu : \"Aube\\n17\\n\" obtenu : \"Port\\n10\\n\"\n"
  + "    Première différence, ligne 1, colonne 1. Attendu « A », obtenu « P ».";
assert.equal(Rescue.advice(wrongValue), "");
assert.equal(quiz(wrongValue), "");
const missingSpace = "Première différence, ligne 1, colonne 2. Attendu une espace, obtenu « B ».";
assert.match(Rescue.advice(missingSpace), /chaque espace/);
assert.match(quiz(missingSpace), /« A  B »/);
assert.equal(Rescue.advice(""), "");
assert.equal(Rescue.advice(undefined), "");
console.log("Règles de diagnostic vérifiées : " + samples.length + " messages réels.");
