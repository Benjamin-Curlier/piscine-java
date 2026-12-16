/* Interface locale. Les contenus d’élèves et les journaux sont toujours traités comme du texte. */
"use strict";

const $ = id => document.getElementById(id);
const html = value => String(value ?? "").replace(/[&<>"']/g, c =>
  ({"&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;"}[c]));
const icons = {
  ship:"M2 16h20l-4 5H6Zm9-14v11H4Zm3 3v8h6Z",
  search:"M16 10a6 6 0 1 1-12 0 6 6 0 1 1 12 0ZM15 15l6 6",
  flag:"M5 22V3m0 1c6-4 8 4 15 0v10c-7 4-9-4-15 0",
  medal:"M18 9a6 6 0 1 1-12 0 6 6 0 0 1 12 0ZM8 14l-2 8 6-4 6 4-2-8",
  game:"M9 6h6q4 0 5 5l1 6c0 3-2 4-4 2l-3-3h-4l-3 3q-5 3-4-2l1-6Q5 6 9 6M7 11h4m-2-2v4m6-1h.1m2-2h.1",
  review:"M3 11a9 9 0 1 1 2 7M3 4v7h6m3-4v5l3 2",
  download:"M12 3v12m-5-5 5 5 5-5M4 16v5h16v-5",
  bulb:"M9 17c0-4-4-4-4-9a7 7 0 0 1 14 0c0 5-4 5-4 9Zm0 4h6",
  route: "M5 8a3 3 0 1 1 0-6 3 3 0 1 1 0 6Zm14 14a3 3 0 1 1 0-6 3 3 0 1 1 0 6ZM8 5h8a3.5 3.5 0 0 1 0 7H8a3.5 3.5 0 0 0 0 7h8",
  grid: "M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z",
  list: "M4 5l1 1 2-2m4 1h9M4 12l1 1 2-2m4 1h9M4 19l1 1 2-2m4 1h9",
  terminal: "M4 6l6 6-6 6m8 0h8",
  book: "M12 6Q7 3 2 5v14q5-2 10 1 5-3 10-1V5q-5-2-10 1v14",
  external: "M8 16 19 5M9 5h10v10",
  folder: "M2 7V5a1 1 0 0 1 1-1h6l2 3h10a1 1 0 0 1 1 1v11H2Zm0 3h20",
  menu:"M3 5h18M3 12h18M3 19h18",
  next: "M4 12h16M14 6l6 6-6 6",
  prev: "M20 12H4M10 6l-6 6 6 6",
  right: "M9 5l7 7-7 7",
  check: "M4 12l5 5L20 6",
  play: "M6 4l13 8-13 8z",
  code:"M7 7l-5 5 5 5M17 7l5 5-5 5M14 4l-4 16",
  edit:"M4 16 16 4l4 4L8 20H4ZM14 6l4 4M12 20h8",
  star:"m12 3 3 6 6 1-4.5 4.5 1 6L12 18l-5.5 2.5 1-6L3 10l6-1z",
  file:"M5 2h10l4 4v16H5zM14 2v5h5M9 12h6M9 16h6",
  stop:"M5 5h14v14H5z",
  save:"M3 3h14l4 4v14H3zM8 3v6h8V3M7 21v-8h10v8",
  target:"M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0Zm-5 0a4 4 0 1 1-8 0 4 4 0 1 1 8 0Z",
  refresh:"M4 9a8 8 0 1 1 0 6M4 3v6h6",
  close:"m6 6 12 12M6 18 18 6"
};
const icon = name => `<svg class="icon" aria-hidden="true" viewBox="0 0 24 24"><path d="${icons[name]}"/></svg>`;
document.querySelectorAll("[data-icon]").forEach(node => node.outerHTML = icon(node.dataset.icon));

let stages = [], courses = {}, recommended = {}, state, modules, exercises, labs, profile;
let current = 1, active = 1, route = "", busy = false, editor = null, timer;
const moduleNames = ["", "Fondamentaux", "Tableaux, chaînes et méthodes", "Programmation objet",
  "Collections et fonctions", "Exceptions et fichiers", "Tests et Git"];
const projectNames = {
  "projet-1":"Concevoir un petit domaine", "projet-2":"Gestionnaire de tâches en console",
  "projet-3":"Mini-moulinette", "jeu-1":"Projet ludique 1", "jeu-2":"Projet ludique 2"
};

function notify(message) {
  $("toast").textContent = message;
  $("toast").hidden = false;
  clearTimeout(timer);
  // Un message long, par exemple avec un chemin à recopier, reste affiché plus longtemps.
  timer = setTimeout(() => { $("toast").hidden = true; }, Math.max(5000, 60 * message.length));
}

async function request(path, data) {
  const response = await fetch(path, data ? {
    method:"POST", headers:Cle.headers({"Content-Type":"application/json"}), body:JSON.stringify(data)
  } : {cache:"no-store", headers:Cle.headers()});
  if (!response.ok) {
    const text = await response.text();
    const error = new Error(text || "L’application locale ne répond pas.");
    error.refused = Cle.refused(response.status, text);
    throw error;
  }
  return response.headers.get("content-type").includes("json") ? response.json() : response.text();
}

function menu(open) {
  $("shell").classList.toggle("menu-open", open);
  $("mask").hidden = !open;
  $("menu").setAttribute("aria-expanded", String(open));
}
$("mask").onclick = () => menu(false);
$("menu").onclick = () => menu(true);
$("rail").onclick = event => { if (event.target.closest("a")) menu(false); };
document.addEventListener("keydown", event => { if (event.key === "Escape") menu(false); });

function openFolder(id, target = "explorer", path) {
  request("/api/open", {target,id,path}).catch(error => notify(error.message));
}
$("btn-explorer").onclick = () => openFolder();
$("btn-shell").onclick = () => openFolder(undefined, "terminal");

const done = id => exercises[id]?.status === "done";
const finished = n => labs[n - 1]?.done && stages[n - 1].exos.every(done);
const num = n => String(n).padStart(2, "0");
const folderOf = id => Cap.matches(id) ? Cap.stage(id) : id === "projet-2" ? 6 : id === "projet-final" ? 9
  : Solo.exam(id) ? Number(id.at(-1)) : id.startsWith("atelier-") ? Number(id.slice(8))
  : stages.findIndex(stage => stage.exos.includes(id)) + 1;
const navLink = (title, href) => `<a target="_blank" rel="noopener" href="${html(href)}">${html(title)} ${icon("external")}</a>`;

async function refresh() {
  const [snapshot, progress, points] = await Promise.all([
    request("/api/state"), request("/api/progress"), request("/api/profil"), Cap.refreshBook(), Solo.refreshGuide()
  ]);
  state = snapshot;
  modules = progress.modules;
  labs = progress.ateliers;
  profile = points;
  exercises = Object.fromEntries(modules.flatMap(m => m.sousGroupes.flatMap(g =>
    g.exos.map(ex => [ex.id, {...ex,group:g.id}]))));
  const selected = stages.flatMap(stage => stage.exos);
  const completed = selected.filter(done).length;
  current = Solo.enabled() ? Solo.focusStep() : stages.findIndex((_, i) => !finished(i + 1)) + 1 || stages.length;
  $("score").textContent = completed + " sur " + selected.length;
  $("pourcentage").textContent = Math.round(100 * completed / selected.length) + " %";
  $("progress").max = selected.length;
  $("progress").value = completed;
  $("profile").innerHTML = icon("star") + " Niveau " + profile.niveau + " <span>· " + profile.xp + " XP</span>";
  $("btn-explorer").title = state.repoRoot;
  if (state.coursesUrl) {
    $("nav-cours").hidden = false;
    $("nav-cours").href = state.coursesUrl + "docs/parcours/";
  }
  window.dispatchEvent(new CustomEvent("piscine:branch", {detail:state.branch}));
  Avis.show(state.notices);
}

/* Messages du démarrage (fichiers fournis mis à jour, dossier de travail recréé) : au-dessus du contenu de
 * chaque page jusqu’au clic sur « Compris ». Le clic est retenu par texte pour ce lancement, que désigne
 * sa clé de session : un même message revenu à un lancement suivant s’affiche de nouveau. */
const Avis = (() => {
  const read = new Set();
  const launch = () => Cle.headers()["X-Piscine-Cle"] || "";
  function seen(text) {
    if (read.has(text)) return true;
    try { return localStorage.getItem("piscine-avis:" + text) === launch(); } catch { return false; }
  }
  function show(notices) {
    const pending = (notices || []).filter(text => !seen(text));
    // Rien n’est réécrit sans changement : la zone role="status" n’annonce pas deux fois le même message.
    if (pending.join("\n") === [...$("avis").children].map(node => node.dataset.text).join("\n")) return;
    $("avis").replaceChildren(...pending.map(text => {
      const notice = document.createElement("div");
      notice.className = "avis";
      notice.dataset.text = text;
      notice.innerHTML = `<p>${html(text)}</p><button type="button" class="outline">Compris</button>`;
      notice.querySelector("button").onclick = () => {
        read.add(text);
        try { localStorage.setItem("piscine-avis:" + text, launch()); } catch { /* Stockage refusé : retenu jusqu’au rechargement. */ }
        const next = notice.nextElementSibling || notice.previousElementSibling;
        notice.remove();
        (next?.querySelector("button") || $("contenu")).focus({preventScroll:true});
      };
      return notice;
    }));
  }
  return {show};
})();

function rail(view, n) {
  for (const link of document.querySelectorAll("[data-page]")) {
    if (link.dataset.page === view) link.setAttribute("aria-current","page");
    else link.removeAttribute("aria-current");
  }
  $("steps").innerHTML = stages.map((s, i) =>
    `<a href="#parcours/${i+1}" class="${(Solo.enabled() ? Solo.complete(i+1) : finished(i+1)) ? "finished" : ""}" ${n === i+1 ? 'aria-current="step"' : ""}>
      <span class="step-n">${(Solo.enabled() ? Solo.complete(i+1) : finished(i+1)) ? icon("check") : i+1}</span>${html(s.theme)}</a>`).join("");
}

function exerciseLink(id, suggested, compact = false) {
  const ex = exercises[id];
  if (!ex) return "";
  const label = done(id) ? "Validé" : suggested ? "À suivre" : "À faire";
  return `<a href="#fiche/${id}" class="row ${done(id) ? "done" : ""} ${suggested ? "suggested" : ""}">
      <span class="dot">${done(id) ? icon("check") : ""}</span><code>${id}</code>
      <span class="row-title">${html(ex.title)}</span>
      <span class="status${compact ? " compact" : ""}">${label}</span>${icon("right")}</a>`;
}

function readings(stage) {
  if (!state.coursesUrl) return '<p class="muted">Le site de cours est absent de cette installation. Les sujets et le code restent disponibles.</p>';
  const first = stage.cours.includes("1-1") ? navLink("Mon premier essai", state.coursesUrl + "docs/demarrage-rapide/") : "";
  return `<div class="readings">${first}${stage.cours.map(code => {
    const lesson = courses[code];
    if (!lesson) return "";
    return navLink(lesson.title, state.coursesUrl + lesson.url);
  }).join("")}</div>`;
}

function bannerArt(n) {
  const lines = [
    ["String titre =",'"Lire";',"// Afficher"],
    ["while", "(minutes <= 0)", "nextInt();"],
    ["@Test", "titreValide", "assertFalse();"],
    ["record Tache", "id, titre", "statut"],
    ["service", ".terminer(2)", "FAITE"],
    ["taches.csv", "2,Lire,FAITE", "7,Écrire,A_FAIRE"],
    ["SELECT", "titre, statut", "FROM tache"],
    ["POST", "/taches", "201 Created"],
    ["GET", "?statut=FAITE", "200 OK"]
  ][n-1];
  return `<div class="art" aria-hidden="true"><div class="sheet"></div>
    <div class="code-paper"><div class="dots"><i></i><i></i><i></i></div>
    <span>${html(lines[0])}</span><span>${html(lines[1])}</span><span>${html(lines[2])}</span></div>
    <div class="art-icon">${icon(n < 7 ? "code" : "terminal")}</div></div>`;
}

function renderStage(n) {
  active = n;
  const stage = stages[n-1];
  const count = stage.exos.filter(done).length;
  const next = stage.exos.find(id => !done(id));
  const lab = labs[n-1];
  const task = Solo.nextTask(n);
  const target = lab?.done && next ? next : "atelier-" + n;
  const label = target === next ? "Continuer avec " + next : (lab?.done ? "Revoir" : lab?.attempted ? "Reprendre" : "Ouvrir") + " l’atelier";
  $("breadcrumb").innerHTML = `Mon parcours ${icon("right")} <strong>Étape ${n}</strong>`;
  $("page").innerHTML = `<div class="stage-head">
    <div class="overline">Étape ${num(n)} <span>/ 09</span></div>
    <div class="move">${n>1 ? `<a href="#parcours/${n-1}" aria-label="Étape précédente">${icon("prev")}</a>` : ""}
      ${n<9 ? `<a href="#parcours/${n+1}" aria-label="Étape suivante">${icon("next")}</a>` : ""}</div></div>
    <h1>${html(stage.nom)}</h1><p class="intro">${html(stage.but)}</p>
    <section class="banner"><div>
      <div class="eyebrow">${icon("code")} Atelier ${num(n)} <span>·</span> ${html(stage.fichier)}</div>
      <h2>${html(["Modifier ma première tâche","Classer une durée","Tester un titre","Terminer une tâche",
        "Retrouver une tâche","Charger un fichier CSV","Écrire deux requêtes","Relier le contrôleur au service","Ajouter un filtre par statut"][n-1])}</h2>
      <p>${html(stage.mission)}</p>
      <div class="actions"><a class="primary" href="${task ? task.href : "#fiche/"+target}">${task ? html(task.label) : label} ${icon("next")}</a>
      ${lab?.done ? `<span class="ok">${icon("check")} ${n===1 ? "Programme exécuté" : "Tests réussis"}</span>` : ""}
      ${target === next || task ? `<a class="textlink" href="#fiche/atelier-${n}">Revoir l’atelier</a>` : ""}</div>
    </div>${bannerArt(n)}</section>
    ${Solo.home(n)}
    ${Cap.home(n)}
    <div class="columns"><div class="stack">
    ${stage.exos.length ? `<section class="panel"><div class="panel-head"><h2>Exercices</h2>
      <span class="pill">${count} / ${stage.exos.length}</span></div>
      ${stage.exos.map(id => exerciseLink(id, id === next)).join("")}
      <p class="tip">${html(stage.conseil)}</p></section>`
     : `<section class="panel pad"><h2>À essayer</h2><p>${html(stage.conseil)}</p>
        <a class="textlink" href="#fiche/atelier-${n}">Voir le sujet et les tests ${icon("right")}</a></section>`}
    ${n===6 ? `<section class="panel pad"><h2>Projet individuel</h2><p>Réunissez le menu, les tâches et la sauvegarde dans une application console.</p>
    <a class="textlink" href="#fiche/projet-2">Ouvrir le projet individuel ${icon("right")}</a></section>`:""}
    ${Solo.available() ? `<section class="panel pad solo-access"><h2>${icon("medal")} Fin d’étape</h2>
      ${Cap.link("#entrainement/"+n,"Faire deux prévisions")}
      ${Cap.link("#fiche/epreuve-"+n,"Épreuve de Java "+n+(Solo.passed("epreuve-"+n)?" · réussie":""))}
      ${n===9?Cap.link("#fiche/projet-final","Projet final · La relève du port"):""}</section>`:""}
    <section class="panel pad"><h2>${icon("target")} À démontrer</h2><p>${html(stage.preuve)}</p>
     <details><summary>Variante à essayer seul</summary><p>${html(stage.variante)}</p></details></section>
    </div><div class="stack">
    <section class="panel pad"><h2>${icon("book")} Cours associés</h2>${readings(stage)}</section>
    ${n<9 ? `<a class="panel next-step" href="#parcours/${n+1}"><span><small>Étape suivante</small>${html(stages[n].nom)}</span>${icon("next")}</a>` : ""}
    </div></div>`;
}

function catalogue() {
  $("breadcrumb").textContent = "Catalogue";
  $("page").innerHTML = `<h1>Catalogue</h1>
    <p class="intro">${Object.keys(exercises).length} exercices en six modules. Les groupes sont indépendants. Dans chaque groupe, les validations suivent l’ordre des exercices.</p>
    <label class="filter">Rechercher <input type="search" id="search" placeholder="Numéro ou titre de l’exercice"></label>
    <div id="matches" class="stack"></div>
    <section class="panel pad projects"><h2>Projets individuels et en binôme</h2>
    <p>Le parcours individuel comprend le menu de l’étape 6 et l’API finale. Les autres projets sont facultatifs.</p>
    ${Solo.available()?Cap.link("#fiche/projet-final","Projet final · La relève du port"):""}
    ${Object.entries(projectNames).map(([id,title]) => `<a class="read" href="#fiche/${id}">${html(title)} ${icon("right")}</a>`).join("")}</section>`;
  const normalize = s => s.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase();
  function filter() {
    const term = normalize($("search").value.trim());
    $("matches").innerHTML = modules.map(m => {
      const entries = m.sousGroupes.flatMap(g => g.exos)
        .filter(e => normalize(e.id + " " + e.title + " " + e.slug).includes(term));
      if (!entries.length) return "";
      return `<details class="panel module" ${term || m.module===1 ? "open" : ""}>
        <summary>${m.module} · ${html(moduleNames[m.module])}
          <span class="pill">${entries.filter(e => done(e.id)).length} / ${entries.length}</span></summary>
        ${entries.map(e => exerciseLink(e.id,false,true)).join("")}</details>`;
    }).join("") || "<p>Aucun exercice ne correspond à cette recherche.</p>";
  }
  $("search").oninput = filter;
  filter();
}

async function results() {
  $("breadcrumb").textContent = "Mes résultats";
  const {reports} = await request("/api/reports");
  if (route !== "rapports") return;
  const guided = stages.flatMap(s => s.exos);
  const counters = [["Exercices guidés", guided.filter(done).length, guided.length],
    ["Ateliers réussis", labs.filter(l => l.done).length, labs.length],
    ["Catalogue complet", Object.keys(exercises).filter(done).length, Object.keys(exercises).length]];
  $("page").innerHTML = `<h1>Mes résultats</h1><p class="intro">Niveau ${profile.niveau} · ${html(profile.titre)} · ${profile.xp} XP</p>
    <div class="numbers">${counters.map(([label,score,total]) =>
      `<section class="panel pad"><small>${label}</small><div class="count">${score} <span>/ ${total}</span></div>
        <progress value="${score}" max="${total}" aria-label="${label}"></progress></section>`).join("")}</div>
    <p class="muted">Les validations d’exercices restent acquises. Les ateliers indiquent le dernier essai. Refaites une variante pour vérifier que vous savez l’expliquer.</p>
    ${Solo.resultLink()}
    ${profile.badges.length ? `<div class="badges">${profile.badges.map(b =>
      `<span class="level" title="${html(b.description)}">${icon("star")} ${html(b.nom)}</span>`).join("")}</div>` : ""}
    ${Cap.results()}
    <h2>Rapports des exercices</h2>
    ${reports.length ? `<div class="report-grid"><div class="report-list panel">${reports.map((name,i) => {
      const [group,year,month,day,hour] = name.slice(0,-3).split("-");
      const date = hour ? `${day}/${month}/${year} à ${hour.slice(0,2)} h ${hour.slice(2,4)}` : name;
      return `<button data-index="${i}">Groupe ${html(group)}<small>${html(date)}</small></button>`;
    }).join("")}</div><article id="report" class="panel pad doc"></article></div>`
    : `<section class="panel pad">Après la première vérification, retrouvez ici les résultats de chaque groupe.
      <p><a class="textlink" href="#fiche/1.1.1">Ouvrir Hello World ${icon("next")}</a></p></section>`}`;
  Cap.resetResults();
  for (const button of document.querySelectorAll("[data-index]")) {
    button.onclick = async () => {
      document.querySelectorAll("[data-index]").forEach(b => b.classList.remove("active"));
      button.classList.add("active");
      const source = await request("/api/report?name=" + encodeURIComponent(reports[button.dataset.index]));
      if (button.classList.contains("active") && $("report")) {
        $("report").replaceChildren(markdown(source));
      }
    };
  }
  document.querySelector("[data-index]")?.click();
}

/* Les sujets peuvent contenir du HTML et les rapports du texte saisi par l’apprenant.
 * Reconstruction d’un fragment sans script, attribut d’événement ou ressource distante. */
function markdown(source) {
  const temp = document.createElement("template");
  temp.innerHTML = marked.parse(source);
  const tags = new Set("H1 H2 H3 H4 H5 P EM STRONG BR CODE PRE UL OL LI HR A BLOCKQUOTE TABLE THEAD TBODY TH TR TD DEL KBD".split(" "));
  const safe = document.createDocumentFragment();
  function copy(parent, target) {
    for (const node of parent.childNodes) {
      if (node.nodeType === Node.TEXT_NODE) target.append(node.textContent);
      else if (node.nodeType === Node.ELEMENT_NODE && tags.has(node.tagName)) {
        const child = document.createElement(node.tagName);
        const link = node.getAttribute("href");
        if (node.tagName === "A" && /^https:\/\//.test(link)) {
          child.href = link;
          child.target = "_blank";
          child.rel = "noopener noreferrer";
        }
        copy(node, child);
        target.append(child);
      } else target.append(node.textContent);
    }
  }
  copy(temp.content, safe);
  return safe;
}

function codeExamples(files) {
  return files.map(source =>
    `<details class="sample"><summary>${icon("file")} ${html(source.path.split("/").pop())}</summary><pre>${html(source.content)}</pre></details>`).join("");
}
function modified() {
  return !!editor && editor.drafts.some((s, i) => s !== editor.originals[i]);
}
function leave() {
  if (busy) { notify("Attendez la fin de la vérification."); return false; }
  return !modified() || window.confirm("Des modifications ne sont pas enregistrées. Quitter la fiche et les abandonner ?");
}

function renderSource(i) {
  editor.index = i;
  const source = editor.lesson.files[i];
  $("file").value = String(i);
  $("source").value = editor.drafts[i];
  $("source").setAttribute("aria-label", source.path.split("/").pop());
  $("source").scrollTop = 0;
  $("source").scrollLeft = 0;
  $("filepath").textContent = editor.lesson.directory + "/" + source.path;
  sourceChanged();
}
// La zone de saisie reste un textarea natif. Le miroir coloré est ignoré par le lecteur d’écran.
function colorCode(text) {
  const pattern = /(?<comment>\/\/[^\n]*|\/\*[\s\S]*?(?:\*\/|$))|(?<literal>"(?:[^"\\\n]|\\.)*"|'(?:[^'\\\n]|\\.)*')|(?<annotation>@\w+)|(?<number>\b\d+(?:\.\d+)?[fLd]?\b)|(?<keyword>\b(?:abstract|boolean|break|byte|case|catch|char|class|continue|default|do|double|else|enum|extends|false|final|finally|float|for|if|implements|import|instanceof|int|interface|long|new|null|package|private|protected|public|record|return|sealed|short|static|super|switch|synchronized|this|throw|throws|true|try|var|void|while|yield)\b)|(?<type>\b[A-Z][a-zA-Z0-9_]*\b)/gu;
  let previous = 0, output = "";
  for (const match of text.matchAll(pattern)) {
    const kind = Object.keys(match.groups).find(k => match.groups[k] !== undefined);
    output += html(text.slice(previous,match.index)) + '<span class="java-' + kind + '">' + html(match[0]) + '</span>';
    previous = match.index + match[0].length;
  }
  $("colors").innerHTML = output + html(text.slice(previous)) + "\n";
  $("source").classList.add("colored");
}
function syncScroll() {
  $("lines").scrollTop = $("colors").scrollTop = $("source").scrollTop;
  $("colors").scrollLeft = $("source").scrollLeft;
}
function sourceChanged() {
  editor.drafts[editor.index] = $("source").value;
  $("lines").textContent = Array.from({length: $("source").value.split("\n").length}, (_,i) => i+1).join("\n");
  if (editor.lesson.files[editor.index].path.endsWith(".java")) colorCode($("source").value);
  else {
    $("source").classList.remove("colored");
    $("colors").replaceChildren();
  }
  syncScroll();
  $("encoding").hidden = editor.lesson.files[editor.index].utf8 !== false;
  $("dirty").textContent = modified() ? "Modifications en attente" : "Enregistré";
  $("save").disabled = busy || !modified();
}
async function saveSources() {
  for (let i=0; i<editor.drafts.length; i++) {
    if (editor.drafts[i] === editor.originals[i]) continue;
    const source = editor.lesson.files[i];
    const content = editor.drafts[i];
    try {
      await request("/api/save", {id:editor.id,path:source.path,initial:source.content,content});
    } catch (error) {
      renderSource(i);
      throw error;
    }
    source.content = content;
    source.utf8 = true;
    editor.originals[i] = content;
  }
  sourceChanged();
}
async function loadLesson(id, reveal = false) {
  return request("/api/lesson?id=" + encodeURIComponent(id) + (reveal ? "&correction=1" : ""));
}
async function showTab(tab) {
  const local = editor;
  const output = $("doc");
  const lesson = local.lesson;
  document.querySelectorAll("[data-tab]").forEach(button => {
    button.setAttribute("aria-pressed",String(button.dataset.tab === tab));
  });
  output.replaceChildren();
  output.scrollTop = 0;
  if (tab === "subject") {
    output.append(markdown(lesson.subject));
    if (local.id !== "projet-2" && lesson.resources?.length) {
      output.insertAdjacentHTML("beforeend", "<h3>Fichiers de référence</h3>" + codeExamples(lesson.resources));
    }
    const first = output.firstElementChild;
    if (first?.tagName === "H1" && first.textContent === $("page").querySelector("h1")?.textContent) first.remove();
  }
  if (tab === "brief") {
    const brief = lesson.resources.find(r => r.path === "Consignes du projet");
    if (brief) output.append(markdown(brief.content));
  }
  if (tab === "course") {
    const links = local.id === "projet-2" ? ["projet", "5-6", "5-7", "6-6"] : recommended[local.id];
    output.innerHTML = readings(links ? {cours: links} : stages[folderOf(local.id)-1]);
  }
  if (tab === "tests") {
    output.innerHTML = '<p>Comparez les entrées de ces tests aux résultats demandés.</p>' + codeExamples(lesson.tests);
    const first = output.querySelector("details");
    if (first) first.open = true;
  }
  if (tab === "hints") Cap.hintTab(local);
  if (tab === "coach") Solo.help(local);
  if (tab === "solution") {
    if (!lesson.attempted) {
      output.innerHTML = local.id === "projet-2" ? "<h3>Vérifiez votre projet</h3><p>Utilisez Vérifier mon projet, à côté du scénario, pour obtenir les quatre contrôles et les conseils de correction.</p>" : "<h3>Faites un premier essai</h3><p>Modifiez votre code puis lancez la vérification. Revenez ici pour demander le corrigé.</p>";
      return;
    }
    output.innerHTML = '<h3>Comparer les démarches</h3><p>Avant de lire la correction, expliquez ce que vous avez essayé et ce qui vous bloque.</p><button class="outline" id="reveal">Afficher le corrigé</button>';
    $("reveal").onclick = async () => {
      try {
        const answer = await loadLesson(local.id,true);
        if (editor !== local || !output.querySelector("#reveal")) return;
        output.replaceChildren(markdown(answer.correction || "Corrigé indisponible."));
        output.insertAdjacentHTML("beforeend",codeExamples(answer.answers));
      } catch (error) { notify(error.message); }
    };
  }
}
function message(text, kind) {
  if (!$("feedback")) return;
  $("feedback").hidden = false;
  $("feedback").className = "feedback " + kind;
  $("feedback-text").textContent = text.trim();
  Solo.hintAfter(kind,text);
}
function controls(pending) {
  busy = pending;
  for (const element of document.querySelectorAll("[data-run], #file, #reload, #trial-input")) element.disabled = pending;
  if ($("source")) {
    $("source").readOnly = pending;
    sourceChanged();
  }
}
async function action(command) {
  if (!editor || busy) return;
  const id = editor.id;
  controls(true);
  try {
    await saveSources();
    if (!command) {
      if (Solo.graded(id) || id === "atelier-9" || id === "atelier-6") {
        await refresh();
        if ($("grade-status")) $("grade-status").innerHTML=Solo.ribbon(id);
        rail("parcours",folderOf(id));
      }
      notify("Fichiers enregistrés.");
      return;
    }
    $("feedback-command").textContent = command === "trial" ? "Essai libre" : command;
    if (command === "trial") {
      message("Exécution de votre programme…", "working");
      const run = await request("/api/trial", {id,input:$("trial-input")?.value ?? ""});
      message(run.output, run.exitCode ? "error" : "neutral");
      $("feedback").scrollIntoView({block:"nearest"});
      return;
    }
    const extra = Cap.matches(id);
    const serving = id==="projet-final" && (command==="atelier final demarrer" || command==="atelier arreter");
    const grading = Solo.graded(id) && command !== "atelier projet" && !serving;
    const hadFlag = extra && Cap.won(Cap.stage(id));
    message(serving ? command==="atelier arreter"?"Arrêt du serveur…":"Préparation de votre API avec le bilan des tâches…"
      : grading ? id==="projet-final" ? "Construction de votre API, requêtes HTTP et redémarrage de Spring sur une base temporaire…"
      : "Compilation et vérification sur une copie de votre code…" : extra ? (Cap.stage(id) < 7 ? "Compilation et vérification de votre Java…" :
      "Vérification en cours… Le démarrage de Maven et de Spring peut prendre un moment.") :
      id === "projet-2" ? "Compilation et lecture du scénario…" : command.startsWith("atelier") ? "Exécution en cours… Le premier lancement de Maven peut prendre un moment." :
      "Vérification du groupe… Les exercices intacts seront laissés à faire.", "working");
    const result = await request("/api/terminal", {cmd:command,lesson:id});
    await refresh();
    const latest = await loadLesson(id);
    editor.lesson.attempted = latest.attempted;
    editor.lesson.lastResult = latest.lastResult;
    const lab = id.startsWith("atelier-");
    const success = !result.exitCode && (lab || (latest.attempted && latest.lastResult === "Tests réussis.") || done(id));
    let feedback = result.output;
    editor.lastFeedback = "";
    if (grading || serving) {
      message(feedback,result.exitCode?"error":"success");
      if ($("grade-status")) $("grade-status").innerHTML=Solo.ribbon(id);
    } else if (extra) {
      message(feedback,result.exitCode?"error":"success");
      if (hadFlag === false && Cap.won(Cap.stage(id))) notify("Fanion de l’escale "+Cap.stage(id)+" obtenu. Les trois activités sont réussies.");
      if ($("mission-banner")) $("mission-banner").innerHTML = Cap.situation(id);
      if ($("luciole-tools")) $("luciole-tools").outerHTML = Cap.projectActions(id);
    } else if (id === "projet-2") {
      message(feedback, result.exitCode ? "error" : "neutral");
    } else if (!lab && !result.exitCode) {
      const line = result.output.split("\n").find(l => l.includes("Exo " + id + "  "));
      feedback = (line || "").replace(/^\[console\]\s*▶\s*/, "") + "\n" +
        (latest.attempted ? latest.lastResult : "Votre fichier correspond au départ fourni. Modifiez le code, puis réessayez.");
      if (line?.includes("ÉCHEC") || line?.includes("TECHNIQUE")) {
        message(feedback,"error");
      } else message(feedback, line?.includes("✓ OK") ? "success" : "neutral");
    } else message(feedback, success ? "success" : "error");
    if ($("server-tools")) serverTools();
    if ($("next-move")) $("next-move").innerHTML = followLink(id);
    if (document.querySelector('[data-tab="solution"][aria-pressed="true"]')) await showTab("solution");
    if (document.querySelector('[data-tab="coach"][aria-pressed="true"]')) Solo.help(editor);
    rail(extra ? "escales" : folderOf(id) ? "parcours" : "catalogue", folderOf(id));
    if (extra && !result.exitCode && $("luciole-tools")) {
      $("luciole-tools").scrollIntoView({block:"nearest"});
    } else if (window.innerWidth < 950 || $("feedback").getBoundingClientRect().top > window.innerHeight - 80) {
      $("feedback").scrollIntoView({block:"nearest"});
    }
  } catch (error) {
    message(error.message,"error");
  } finally { controls(false); }
}

function serverTools() {
  const id = editor.id;
  const n = folderOf(id);
  const isGame = Cap.matches(id);
  const finalApi = id === "projet-final";
  const path = "http://127.0.0.1:8080/" + (id === "luciole-8" ? "?mode=memoire" : finalApi?"?projet=final":"");
  const command = finalApi ? "atelier final demarrer" : (isGame?"luciole":"atelier")+" "+n+" demarrer";
  const open = state.activeLesson === id ? navLink(isGame?"Jouer sur mon serveur":"Ouvrir le client HTTP",path) :
    `<small>Le serveur actif est celui de ${html(state.activeLesson || "l’autre atelier")}.</small>`;
  $("server-tools").innerHTML = state.serverRunning ?
    `${open}<button class="outline" data-run="atelier arreter">${icon("stop")}Arrêter le serveur</button>` :
    `<button class="outline" data-run="${command}">${icon("play")}Démarrer le serveur</button>
    <small>Port 8080 · ${n===8?"données en mémoire":finalApi?"données du projet final sur disque":"données sur disque"}</small>`;
}
function trialPane(id, lesson) {
  if (!lesson.runnable) return "";
  const sample = {"atelier-2":"0\n-2\n16", "1.1.3":"Camille\n20"}[id] ?? "";
  return `<details class="file-note trial">
    <summary>${lesson.keyboard ? "Essai libre avec mes saisies" : "Essai libre avant le rendu"}</summary>
    <p>L’essai enregistre le code et montre sa sortie. Votre progression reste inchangée.</p>
    ${lesson.keyboard ? `<label for="trial-input">Saisies au clavier, une ligne par réponse</label>
      <textarea id="trial-input" rows="3" maxlength="16000" spellcheck="false"
        placeholder="Saisissez les valeurs de votre exemple">${sample}</textarea>` : ""}
    <button class="outline" data-run="trial">${icon("play")}Essayer mon programme</button>
  </details>`;
}
function followLink(id) {
  if (Cap.matches(id)) return Cap.returnLink(id);
  if (id === "projet-final") return Cap.link("#autonomie/bilan","Mes compétences");
  if (Solo.exam(id)) return Cap.link("#autonomie/"+folderOf(id),"Voir ma séance");
  const n = folderOf(id);
  if (!n) return '<a class="textlink" href="#catalogue">Retour au catalogue</a>';
  const task = Solo.nextTask(n);
  if (task && task.href!=="#fiche/"+id) return Cap.link(task.href,task.label);
  if (id === "projet-2") return '<a class="textlink" href="#parcours/6">Retour à l’étape 6</a>';
  const list = stages[n-1].exos;
  const next = list.find(ex => !done(ex));
  if (next && id !== next) return `<a class="textlink" href="#fiche/${next}">Exercice ${next} ${icon("next")}</a>`;
  return `<a class="textlink" href="#parcours/${n}">Retour à l’étape ${n} ${icon("next")}</a>`;
}

async function showLesson(id) {
  const snapshot = route;
  const lesson = await loadLesson(id);
  if (route !== snapshot) return;
  const n = folderOf(id);
  const lab = id.startsWith("atelier-");
  const extra = Cap.matches(id);
  const back = extra ? `<a href="#escales/${n}">Cap Luciole</a>` : n ? `<a href="#parcours/${n}">Étape ${n}</a>` : '<a href="#catalogue">Catalogue</a>';
  const type = Solo.exam(id) ? "Épreuve " + n : extra ? Cap.label(id) : lab ? "Atelier " + n : exercises[id] ? "Exercice " + id : "Projet";
  const title = lab ? stages[n-1].nom : projectNames[id] || lesson.title;
  $("breadcrumb").innerHTML = back + icon("right") + `<strong>${html(type)}</strong>`;
  if (!lesson.files.length) {
    $("page").innerHTML = `<article class="panel pad doc" id="project"></article>`;
    $("project").append(markdown(lesson.subject));
    if (extra || lab || exercises[id] || Solo.graded(id)) {
      const warning = document.createElement("p");
      warning.textContent = "Le fichier Java est introuvable. Vérifiez le dossier " + lesson.directory;
      $("project").prepend(warning);
    }
    return;
  }
  const sources = lesson.files.map(f => f.content.replace(/\r\n?/g,"\n"));
  // Un fichier lu en Windows-1252 reste à enregistrer : la vérification attend de l’UTF-8.
  editor = {id,lesson,index:0,drafts:[...sources],originals:sources.map((s,i) => lesson.files[i].utf8 === false ? null : s)};
  const solo = id === "projet-2";
  const command = Solo.exam(id) ? "atelier epreuve " + n : id==="projet-final" ? "atelier final" : extra ? Cap.command(id) : solo ? "atelier projet" : lab ? "atelier " + n : "submit " + exercises[id].group;
  const runTitle = Solo.exam(id) ? "Vérifier mon épreuve" : id==="projet-final" ? "Évaluer mon API" : extra ? "Lancer les tests" : solo ? "Exécuter le scénario" : lab ? (n === 1 ? "Exécuter" : "Lancer les tests") : "Vérifier le groupe " + exercises[id].group;
  $("page").innerHTML = `<div class="heading lesson-title"><h1>${html(title)}</h1>
    <div id="next-move">${followLink(id)}</div></div>
    ${Solo.graded(id)?`<div id="grade-status">${Solo.ribbon(id)}</div>`:""}
    ${extra?`<div id="mission-banner">${Cap.situation(id)}</div>`:""}
    <div class="workbench">
      <section class="panel instructions">
        <div class="tabs">
          <button data-tab="subject">Sujet</button>
          ${Solo.enabled()?'<button data-tab="coach">Lumi</button>':""}
          ${lesson.tests.length ? '<button data-tab="tests">Tests publics</button>' : ""}
          ${Cap.hints(id)?'<button data-tab="hints">Indices</button>':""}
          ${solo ? '<button data-tab="brief">Consignes</button>' : ""}
          <button data-tab="solution">Correction</button>
          ${(n || recommended[id]) && state.coursesUrl ? '<button data-tab="course">Cours</button>' : ""}
        </div>
        <article class="doc" id="doc"></article>
      </section>
      <section class="panel editor" aria-label="Éditeur du dossier de travail">
        <div class="filebar">${icon("file")}
          <select id="file" aria-label="Fichier à modifier">${lesson.files.map((f,i) =>
            `<option value="${i}">${html(f.path.split("/").pop())}${f.priority && lesson.files.length > 1 ? " · à compléter" : ""}</option>`).join("")}</select>
          <div class="grow"></div>
          <button id="reload" title="Recharger le fichier depuis le disque" aria-label="Recharger le fichier">${icon("refresh")}</button>
          <button id="open-source" title="Ouvrir le dossier du code" aria-label="Ouvrir le dossier du code">${icon("folder")}</button>
        </div>
        <p id="encoding" class="file-note encoding" role="status" hidden>Ce fichier n’était pas enregistré en UTF-8.
          Ses accents ont été lus en Windows-1252 : vérifiez-les, puis enregistrez. Le fichier sera converti en UTF-8, le format attendu par la vérification.</p>
        <div class="codearea"><pre aria-hidden="true" id="lines"></pre>
          <div class="surface"><pre id="colors" aria-hidden="true"></pre>
          <textarea id="source" spellcheck="false" autocorrect="off" autocapitalize="off" wrap="off"></textarea></div>
        </div>
        <div class="savebar"><span id="dirty"></span>
          <button id="save" class="outline" title="Ctrl + S">${icon("save")}Enregistrer</button>
          <button class="primary" data-run="${command}">${icon("play")}${runTitle}</button>
          ${solo?`<button class="outline" data-run="atelier projet verifier">${icon("check")}Vérifier mon projet</button>`:""}
        </div>
        ${trialPane(id,lesson)}
        <div id="feedback" aria-live="polite" hidden>
          <div class="feedback-head"><strong>Résultat</strong><code id="feedback-command">${command}</code></div>
          <pre id="feedback-text"></pre>
        </div>
        <div id="solo-feedback" hidden></div>
        ${Cap.projectActions(id)}
        ${(lab && n >= 8) || id === "projet-final" ? '<div id="server-tools" class="actions"></div>' : ""}
        <details class="file-note"><summary>Fichier et enregistrement</summary>
          <p>Les actions enregistrent le code dans votre dossier avant l’exécution.
          ${Solo.graded(id) ? "Les évaluations utilisent des copies temporaires, sans modifier vos données." : extra ? "Les résultats de l’activité restent dans votre carnet local." : lab ? "Les résultats d’ateliers sont séparés des exercices." : "La vérification crée un commit local des modifications du dossier et évalue le groupe."}</p>
          <p id="filepath" class="path"></p></details>
      </section>
    </div>`;
  if ($("server-tools")) serverTools();
  for (const button of document.querySelectorAll("[data-tab]")) button.onclick = () => showTab(button.dataset.tab);
  $("file").onchange = e => renderSource(Number(e.target.value));
  $("source").oninput = sourceChanged;
  $("source").onscroll = syncScroll;
  $("save").onclick = () => action(null);
  $("open-source").onclick = () => openFolder(id, "explorer", editor.lesson.files[editor.index].path);
  $("reload").onclick = async () => {
    if (!leave()) return;
    try { await showLesson(id); notify("Fichiers rechargés."); }
    catch (error) { notify(error.message); }
  };
  document.querySelector(".editor").onclick = event => {
    const run = event.target.closest("[data-run]");
    if (run) action(run.dataset.run);
  };
  const initial = solo ? lesson.files.findIndex(f => f.path.endsWith("/Main.java"))
    : lab ? lesson.files.findIndex(f => f.path.endsWith("/" + stages[n-1].fichier)) : 0;
  renderSource(Math.max(0,initial));
  if (lesson.lastResult) {
    if (solo) $("feedback-command").textContent = "Dernier essai";
    message(lesson.lastResult,"neutral");
  }
  await showTab("subject");
}

window.addEventListener("beforeunload", e => {
  if (modified() || busy) { e.preventDefault(); e.returnValue = ""; }
});
window.addEventListener("keydown", e => {
  if (editor && (e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "s") {
    e.preventDefault();
    action(null);
  }
  if (editor && (e.ctrlKey || e.metaKey) && e.key === "Enter") {
    e.preventDefault();
    if (e.target.id === "trial-input") action("trial");
    else document.querySelector(".savebar [data-run]")?.click();
  }
});
function resizeTerm() {
  if ($("view-terminal").hidden || !window.piscineTerm) return;
  const width = $("terminal").clientWidth - 44;
  window.piscineTerm.resize(Math.max(20,Math.floor(width/9.3)), Math.max(12, Math.floor((innerHeight-335)/19)));
}
window.addEventListener("resize", resizeTerm);

async function navigate() {
  menu(false);
  if (route && !leave()) { history.replaceState(null,"","#" + route); return; }
  let hash = location.hash.slice(1) || "parcours";
  if (hash === "contenu") {
    history.replaceState(null,"","#" + (route || "parcours"));
    $("contenu").focus();
    return;
  }
  if (hash === "escales") {
    hash = "escales/"+Cap.stage(Cap.first());
    history.replaceState(null,"","#" + hash);
  }
  if (hash === "parcours") {
    hash = "parcours/" + current;
    history.replaceState(null,"","#" + hash);
  }
  route = hash;
  editor = null;
  let [view,key] = route.split("/");
  if (!["parcours","catalogue","rapports","terminal","fiche","escales","revisions","jeux","autonomie","entrainement"].includes(view)) view = "parcours";
  const n = view === "fiche" ? folderOf(key || "") : ["parcours","escales"].includes(view) ? (/^[1-9]$/.test(key) ? Number(key) : current) : 0;
  rail(view === "fiche" ? (Cap.matches(key) ? "escales" : n ? "parcours" : "catalogue") : view==="entrainement"?"autonomie":view,n);
  $("page").setAttribute("aria-busy","true");
  $("view-terminal").hidden = view !== "terminal";
  $("page").hidden = view === "terminal";
  $("page").classList.toggle("wide",view === "fiche");
  $("page").replaceChildren();
  $("contenu").focus({preventScroll:true});
  window.scrollTo(0,0);
  try {
    if (view === "autonomie" || view === "entrainement") {
      await refresh();
      if (route!==hash) return;
      rail("autonomie",/^[1-9]$/.test(key) ? Number(key) : 0);
      if (view === "autonomie") Solo.draw(key);
      else Solo.training(key);
    } else if (view === "parcours") renderStage(n);
    else if (view === "escales") Cap.deck(n);
    else if (view === "revisions") await Recall.render(key);
    else if (view === "jeux") Arcade.render(key);
    else if (view === "catalogue") catalogue();
    else if (view === "rapports") await results();
    else if (view === "fiche") await showLesson(key);
    else {
      $("breadcrumb").textContent = "Terminal";
      resizeTerm();
      window.piscineTerm?.focus();
    }
    document.title = ($("page").querySelector("h1")?.textContent || $("breadcrumb").textContent) + " · Piscine Java";
  } catch (error) {
    $("page").innerHTML = `<p>${html(error.message)}</p><a class="textlink" href="#parcours">Revenir au parcours</a>`;
  } finally { $("page").setAttribute("aria-busy","false"); }
}
window.addEventListener("piscine:refresh", async () => {
  try {
    await refresh();
    if (route === "terminal") rail("terminal",0);
    else if (!editor && !busy) await navigate();
  } catch (error) { notify(error.message); }
});
(async () => {
  try {
    [stages,{chapitres:courses,exercices:recommended}] = await Promise.all([request("/parcours.json"),request("/chapitres.json")]);
    await refresh();
    window.addEventListener("hashchange", navigate);
    await navigate();
  } catch (error) {
    $("page").setAttribute("aria-busy","false");
    // Un refus de clé est déjà affiché en haut de la page.
    if (error.refused) $("page").replaceChildren();
    else $("page").innerHTML = `<p>Ouverture impossible. Vérifiez que Piscine Java est en cours d’exécution.</p><pre>${html(error.message)}</pre>`;
  }
})();
