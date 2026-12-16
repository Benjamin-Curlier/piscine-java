/* Clé de session de l’interface (cle.js) : capture de ?cle=, en-tête, adresse du plateau et refus.
 * Lancé par WebScriptsTest. */
"use strict";
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

const source = fs.readFileSync(path.join(process.argv[2], "cle.js"), "utf8");
const KEY = "Kc9_-".repeat(8) + "abc";
const REFUSAL = "Clé de session absente ou périmée. Près de l’horloge, faites un clic droit sur l’icône Piscine Java "
  + "(au besoin, cliquez d’abord sur la flèche ^), puis choisissez Ouvrir Piscine Java. "
  + "Ne relancez pas l’application : elle tourne déjà.";

/** Charge cle.js comme le navigateur à cette adresse. blocked : stockage refusé par le navigateur. */
function load(address, {stored = null, blocked = false} = {}) {
  const url = new URL(address, "http://127.0.0.1:4321");
  const store = new Map(stored ? [["piscine-cle", stored]] : []);
  const replaced = [], prepended = [], classes = new Set();
  // Le bandeau va en tête de la colonne des pages (#frame) : il ne couvre ni le menu ni le logo.
  const frame = {id: "frame", prepend: node => prepended.push(node)};
  const document = {
    body: {
      prepend: () => assert.fail("Bandeau placé au-dessus du menu"),
      classList: {add: name => classes.add(name)}
    },
    getElementById: id => id === "frame" ? frame : prepended.find(node => node.id === id) || null,
    createElement: tag => ({tag, attributes: {}, setAttribute(name, value) { this.attributes[name] = value; }})
  };
  const context = vm.createContext({
    URLSearchParams, document,
    location: {search: url.search, pathname: url.pathname, hash: url.hash},
    history: {state: null, replaceState: (state, title, to) => replaced.push(to)}
  });
  Object.defineProperty(context, "localStorage", {get() {
    if (blocked) throw new Error("SecurityError: stockage refusé");
    return {getItem: name => store.get(name) ?? null, setItem: (name, value) => store.set(name, String(value))};
  }});
  const Cle = vm.runInContext(source + "\n;Cle", context);
  // Objets du contexte vm recopiés : deepEqual compare aussi les prototypes.
  const headers = extra => ({...Cle.headers(extra)});
  return {Cle, headers, store, replaced, prepended, classes};
}

// L’adresse de lancement : la clé est rangée puis retirée, l’ancre de la page est conservée.
let page = load("/?cle=" + KEY + "#fiche/1.1.1");
assert.equal(page.store.get("piscine-cle"), KEY);
assert.deepEqual(page.replaced, ["/#fiche/1.1.1"]);
assert.deepEqual(page.headers({"Content-Type": "application/json"}),
  {"Content-Type": "application/json", "X-Piscine-Cle": KEY});
assert.equal(page.Cle.query(), "", "Clé rangée : le plateau la relit, l’adresse ne la porte pas");
assert.deepEqual(load("/index.html?mode=java&cle=" + KEY + "&mission=2").replaced, ["/index.html?mode=java&mission=2"]);

// Un nouvel onglet ouvert au lancement suivant remplace la clé : les onglets déjà ouverts la relisent.
page.store.set("piscine-cle", "nouvelle-" + KEY);
assert.deepEqual(page.headers(), {"X-Piscine-Cle": "nouvelle-" + KEY});

// Rechargement ou ancre sans ?cle= : la clé rangée suffit, l’adresse n’est pas réécrite.
page = load("/#parcours/2", {stored: KEY});
assert.deepEqual(page.replaced, []);
assert.deepEqual(page.headers(), {"X-Piscine-Cle": KEY});

// Stockage refusé : la clé reste dans l’adresse pour un rechargement et part quand même.
page = load("/?cle=" + KEY, {blocked: true});
assert.deepEqual(page.replaced, []);
assert.deepEqual(page.headers(), {"X-Piscine-Cle": KEY});
// Le plateau ouvert dans un autre onglet ne peut pas la relire : son adresse la porte.
assert.equal(page.Cle.query(), "&cle=" + KEY);
assert.equal(load("/#parcours/2", {blocked: true}).Cle.query(), "");

// Toute page de l’interface qui appelle /api/ (plateau en mode Java) reçoit Cle.query() dans son adresse.
// mer.js range la clé ou la garde, puis la retire de sa barre d’adresse.
const web = process.argv[2];
const scripts = fs.readdirSync(web).filter(name => name.endsWith(".js"))
  .map(name => fs.readFileSync(path.join(web, name), "utf8")).join("\n");
const boards = scripts.match(/"\/cap\/index\.html\?mode=(?!essai")[^)]*\)/g) || [];
assert.ok(boards.length >= 2, "Liens du plateau en mode Java introuvables");
boards.forEach(link => assert.match(link, /\+Cle\.query\(\)$/, link));

// Sans aucune clé, aucun en-tête : le serveur répond 403 et la page l’explique.
page = load("/");
assert.deepEqual(page.headers({"Content-Type": "application/json"}), {"Content-Type": "application/json"});
assert.equal(page.Cle.refused(403, "Accès local uniquement"), false);
assert.equal(page.Cle.refused(500, REFUSAL), false);
assert.equal(page.prepended.length, 0);
assert.equal(page.classes.size, 0);
assert.equal(page.Cle.refused(403, REFUSAL), true);
assert.equal(page.Cle.refused(403, REFUSAL), true);
assert.equal(page.prepended.length, 1, "Un seul bandeau, même après plusieurs refus");
assert.equal(page.prepended[0].textContent, REFUSAL);
assert.equal(page.prepended[0].attributes.role, "alert");
// La page vide n’affiche plus « Ouverture… » : seul le bandeau explique quoi faire.
assert.deepEqual([...page.classes], ["cle-refusee"]);
console.log("Clé de session vérifiée : capture, relecture, stockage refusé, plateau et message de refus.");
