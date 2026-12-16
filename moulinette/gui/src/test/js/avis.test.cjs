/* Messages du démarrage en tête des pages (Avis, dashboard.js) : texte échappé, « Compris » et lancement.
 * Lancé par WebScriptsTest. */
"use strict";
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const vm = require("node:vm");

// dashboard.js lance toute l’interface au chargement : seuls html() et le module Avis sont évalués.
const source = fs.readFileSync(path.join(process.argv[2], "dashboard.js"), "utf8");
const pick = (pattern, name) => {
  const found = source.match(pattern);
  assert.ok(found, name + " introuvable dans dashboard.js");
  return found[0];
};
const code = [pick(/^const html = [\s\S]*?;$/m, "html"), pick(/^const Avis = \(\(\) => \{[\s\S]*?^\}\)\(\);$/m, "Avis")]
  .join("\n");

/** Élément réduit à ce qu’Avis utilise. */
class Element {
  constructor(tag, page) {
    Object.assign(this, {tag, page, dataset: {}, children: [], parent: null, button: null, markup: ""});
  }
  set innerHTML(value) {
    this.markup = value;
    this.button = value.includes("<button") ? new Element("button", this.page) : null;
  }
  get innerHTML() { return this.markup; }
  querySelector(selector) {
    assert.equal(selector, "button");
    return this.button;
  }
  replaceChildren(...nodes) {
    this.page.writes++;
    this.children.forEach(node => { node.parent = null; });
    this.children = nodes;
    nodes.forEach(node => { node.parent = this; });
  }
  remove() {
    if (!this.parent) return;
    this.parent.children = this.parent.children.filter(node => node !== this);
    this.parent = null;
  }
  get nextElementSibling() { return this.sibling(1); }
  get previousElementSibling() { return this.sibling(-1); }
  sibling(step) {
    const nodes = this.parent ? this.parent.children : [];
    return nodes[nodes.indexOf(this) + step] || null;
  }
  focus() { this.page.focused = this; }
}

/** Interface ouverte avec la clé de ce lancement. blocked : stockage refusé par le navigateur. */
function load(key, {store = new Map(), blocked = false} = {}) {
  const page = {writes: 0, focused: null, store};
  const elements = {avis: new Element("div", page), contenu: new Element("main", page)};
  const localStorage = {
    getItem: name => { if (blocked) throw new Error("SecurityError"); return store.has(name) ? store.get(name) : null; },
    setItem: (name, value) => { if (blocked) throw new Error("SecurityError"); store.set(name, String(value)); }
  };
  const context = vm.createContext({
    $: id => elements[id],
    document: {createElement: tag => new Element(tag, page)},
    Cle: {headers: () => (key ? {"X-Piscine-Cle": key} : {})},
    localStorage
  });
  page.Avis = vm.runInContext(code + "\n;Avis", context);
  page.avis = elements.avis;
  page.contenu = elements.contenu;
  page.texts = () => page.avis.children.map(node => node.dataset.text);
  page.click = text => page.avis.children.find(node => node.dataset.text === text).querySelector("button").onclick();
  return page;
}

const UPDATE = "Piscine Java a été mise à jour : 2 fichiers fournis (sujets, tests, fichiers de départ et de "
  + "configuration) que vous n’aviez pas modifiés ont reçu leur version corrigée.";
const RENAMED = "Il a été renommé en /home/zoé/<b>essai</b> & \"copie\" sans rien supprimer.";
const KEY = "Kc9_-".repeat(8);

// Chaque message est du texte : un chemin contenant < ou & ne devient pas du HTML.
let page = load(KEY);
page.Avis.show([UPDATE, RENAMED]);
assert.deepEqual(page.texts(), [UPDATE, RENAMED]);
assert.equal(page.writes, 1);
const markup = page.avis.children[1].innerHTML;
assert.ok(markup.startsWith("<p>Il a été renommé en /home/zoé/&lt;b&gt;essai&lt;/b&gt; &amp; &quot;copie&quot; "), markup);
assert.ok(!markup.includes("<b>"), markup);
assert.match(markup, /<button type="button" class="outline">Compris<\/button>$/);
assert.equal(page.avis.children[0].className, "avis");

// Le rafraîchissement suivant ne réécrit rien : la zone role="status" n’annonce pas deux fois.
page.Avis.show([UPDATE, RENAMED]);
assert.equal(page.writes, 1);

// « Compris » masque le message, le retient pour ce lancement et passe au bouton du message suivant.
page.click(UPDATE);
assert.deepEqual(page.texts(), [RENAMED]);
assert.equal(page.store.get("piscine-avis:" + UPDATE), KEY);
assert.equal(page.focused, page.avis.children[0].querySelector("button"));
page.Avis.show([UPDATE, RENAMED]);
assert.deepEqual(page.texts(), [RENAMED]);
assert.equal(page.writes, 1);
// Le dernier message masqué : le contenu de la page reçoit le focus.
page.click(RENAMED);
assert.deepEqual(page.texts(), []);
assert.equal(page.focused, page.contenu);
page.Avis.show([UPDATE, RENAMED]);
assert.deepEqual(page.texts(), []);

// Rechargement pendant ce lancement : les messages lus ne reviennent pas.
const store = page.store;
page = load(KEY, {store});
page.Avis.show([UPDATE, RENAMED]);
assert.deepEqual(page.texts(), []);
// Lancement suivant, avec une autre clé : le même message s’affiche de nouveau.
page = load("autre-" + KEY, {store});
page.Avis.show([UPDATE, RENAMED]);
assert.deepEqual(page.texts(), [UPDATE, RENAMED]);

// Stockage refusé : les messages s’affichent, « Compris » les masque jusqu’au rechargement.
page = load(KEY, {blocked: true});
page.Avis.show([UPDATE]);
assert.deepEqual(page.texts(), [UPDATE]);
page.click(UPDATE);
page.Avis.show([UPDATE]);
assert.deepEqual(page.texts(), []);
page = load(KEY, {blocked: true});
page.Avis.show([UPDATE]);
assert.deepEqual(page.texts(), [UPDATE]);

// Aucun message : rien n’est écrit.
page = load(KEY);
page.Avis.show(undefined);
page.Avis.show([]);
assert.equal(page.writes, 0);
console.log("Messages du démarrage vérifiés : texte échappé, « Compris », lancement et stockage refusé.");
