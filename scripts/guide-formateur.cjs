/* Création du guide HTML autonome depuis les textes du dépôt, sans serveur ni npm. */
const fs = require("node:fs");
const path = require("node:path");
const root = path.resolve(__dirname, "..");
const read = file => fs.readFileSync(path.join(root, file), "utf8");
const {parse} = require(path.join(root, "moulinette/gui/src/main/resources/web/vendor/marked.min.js"));
const output = process.argv[2];
if (!output) throw new Error("Indiquez le fichier HTML de destination.");
const steps = JSON.parse(read("ateliers/parcours.json"));
const guide = read("docs/guide-formateur.md").replace(/^# .+\r?\n/,"")
  .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1");
const parts = guide.split(/^## /m).slice(1).map(text => {
  const title = text.slice(0,text.indexOf("\n")).trim();
  return {title, content:parse(text.slice(text.indexOf("\n")))};
});
const esc = value => String(value).replace(/[&<>"']/g, c =>
  ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const chapters = parts.map(({title,content},i) =>
  `<section id="section-${i}"><h2>${esc(title)}</h2>${content}</section>`).join("\n");
const contents = parts.map(({title},i) =>
  `<a href="#section-${i}"><span>${i+1}</span>${esc(title)}</a>`).join("\n");
const grid = steps.map((step,i) => `
  <section class="step" data-step="${i+1}">
    <header>
      <span class="number">${String(i+1).padStart(2,"0")}</span>
      <h3>${esc(step.nom)}</h3>
      <select aria-label="Autonomie à l’étape ${i+1}" class="level">
        <option>À observer</option>
        <option>Avec aide</option>
        <option>Seul</option>
        <option>À revoir</option>
      </select>
    </header>
    <p>${esc(step.preuve)}</p>
    <p class="challenge"><strong>Variante</strong> ${esc(step.variante)}</p>
    <div class="fields">
      <label>Date de l’essai<input type="date" class="date"></label>
      <label>Preuve observée et prochain essai<textarea class="notes" rows="2" maxlength="1600"></textarea></label>
    </div>
    <p class="print-note"></p>
  </section>`).join("");
// Le guide ne garde que les libellés nécessaires à la lecture des bilans.
const names = {};
const headline = path => read(path).split(/\r?\n/,1)[0].replace(/^# /,"");
for (const mod of fs.readdirSync(path.join(root,"exercises")).filter(name=>name.startsWith("module-"))) {
  for (const dir of fs.readdirSync(path.join(root,"exercises",mod)).filter(name=>/^\d+\.\d+\.\d+-/.test(name))) {
    const id = dir.split("-")[0];
    names[id] = id+" · "+headline("exercises/"+mod+"/"+dir+"/sujet.md").replace(/^Exercice [\d.]+ — /,"");
  }
}
for(const [i,step] of steps.entries()) {
  const n = i+1;
  names["atelier-"+n] = "Atelier "+n+" · "+step.nom;
  names["luciole-"+n] = "Mission "+n+" · "+headline("ateliers/luciole/missions/"+n+"/sujet.md");
  for (const kind of ["enquete","defi"]) {
    const key = kind+"-"+n;
    names[key] = (kind==="enquete"?"Enquête ":"Défi ")+n+" · "+headline("ateliers/escales/"+key+"/sujet.md");
  }
}
names["projet-2"] = "Projet personnel de l’étape 6";
const cards = JSON.parse(read("ateliers/revisions.json")).map(({id,step,title,lesson})=>({id,step,title,lesson}));
const catalog = {names,cards,steps:steps.map(({theme,exos,variante})=>({theme,exos,variante}))};
if(Object.keys(names).length!==103 || cards.length!==36) throw new Error("Catalogue du guide incomplet");
const replacements = {
  '/* STYLE DU BILAN */':read("scripts/bilan.css"),
  '<!-- CATALOGUE -->':JSON.stringify(catalog).replace(/</g,"\\u003c"),
  '/* LECTEUR DU BILAN */':read("scripts/bilan.js"),
  '<!-- MARQUE -->':read("moulinette/gui/src/main/resources/web/marque.svg")
    .replace("<svg ", '<svg aria-hidden="true" width="36" height="36" '),
  '<!-- SOMMAIRE -->': contents,
  '<!-- GUIDE -->': chapters,
  '<!-- GRILLE -->': grid,
};
let html = read("scripts/guide-formateur.html");
for (const [marker,value] of Object.entries(replacements)) {
  if (!html.includes(marker)) throw new Error("Repère absent " + marker);
  html = html.replace(marker, () => value);
}
fs.mkdirSync(path.dirname(path.resolve(output)), {recursive:true});
fs.writeFileSync(output, html, {encoding:"utf8",flag:"wx"});
console.log(`${parts.length} rubriques et ${steps.length} fiches dans ${output}`);
