/* Cap Luciole. Les fichiers modifiables restent ceux du dépôt local du stagiaire. */
"use strict";
const Cap = (() => {
  const kinds = ["luciole","enquete","defi"];
  const labelling = {luciole:"Mission",enquete:"Enquête",defi:"Défi final"};
  const symbols = {luciole:"ship",enquete:"search",defi:"flag"};
  const explain = {
    luciole:"Faites évoluer votre propre jeu.",
    enquete:"Observez la panne, trouvez sa cause et réparez le programme.",
    defi:"Essayez seul, puis expliquez votre solution sur un autre exemple."
  };
  const blank = () => ({missions:[],cards:[],reviews:{},hints:{},games:{},today:"",warnings:[]});
  let book = blank(), byId = {}, warning = "";
  const matches = id => /^(luciole|enquete|defi)-[1-9]$/.test(id || "");
  const stage = id => Number(id.split("-")[1]);
  const kind = id => id.split("-")[0];
  const items = n => kinds.map(k=>byId[k+"-"+n]).filter(Boolean);
  const title = id => byId[id]?.title;
  const label = id => labelling[kind(id)]+" "+stage(id);
  const command = id => "luciole " + (kind(id)==="luciole"?"":kind(id)+" ") + stage(id);
  const won = n => items(n).length===3 && items(n).every(item=>item.achieved);
  const count = key => book.missions.filter(item=>item.achieved && kind(item.id)===key).length;
  const first = () => book.missions.find(item=>kind(item.id)==="luciole" && !item.passed)?.id ?? "luciole-9";
  const earned = () => book.missions.filter(m=>m.achieved).length;
  const hints = id => Array.isArray(book.hints[id]);
  const activity = n => n===1 || labs[n-1]?.attempted || items(n).some(m=>m.attempts) ||
    stages[n-1].exos.some(id=>exercises[id]?.attempted) ||
    book.cards.some(c=>c.step===n && book.reviews[c.id]);
  const studied = () => stages.map((s,i)=>i+1).filter(activity);
  const isDue = c => book.reviews[c.id]?.due <= book.today;
  const due = () => book.cards.filter(isDue);
  // Un fichier de contenu abîmé n’empêche pas le reste du carnet de fonctionner.
  const notice = () => (book.warnings || []).join(" ");
  const contentNote = () => notice() ? `<p role="alert">${html(notice())}</p>` : "";

  function adopt(snapshot) {
    book = snapshot;
    byId = Object.fromEntries(book.missions.map(m=>[m.id,m]));
    const reminder = $("due-badge");
    if (reminder) {
      reminder.hidden = !due().length;
      reminder.textContent = String(due().length);
      reminder.setAttribute("aria-label",due().length+" à revoir");
    }
  }

  async function refreshBook() {
    try {
      adopt(await request("/api/aventure"));
      warning = "";
    } catch (error) {
      warning = error.message;
      adopt(blank());
    }
  }

  const demo = () => `<a class="play-cap" href="/cap/index.html?mode=essai" target="_blank" rel="noopener">${icon("play")} Jouer en découverte</a>`;
  const link = (href,caption) => `<a class="textlink" href="${href}">${html(caption)} ${icon("right")}</a>`;
  const home = n => !items(n).length ? "" : `<section class="sea-strip">
    <div><div class="sea-label">${icon("ship")} Cap Luciole · Escale ${num(n)}</div>
    <a class="sea-name" href="#escales/${n}">${html(title("luciole-"+n))} ${icon("next")}</a></div>
    <div class="sea-links">${n===1 ? demo() : ""}<a class="sea-open" href="#escales/${n}">Explorer les défis ${icon("right")}</a></div>
  </section>`;
  const unready = () => `<section class="panel pad"><h1>Activité indisponible</h1>
    <p>${html(warning || notice() || "Le dossier de cette activité est absent. Vérifiez que vous avez extrait tout le ZIP et relancez la Piscine.")}</p>
    ${link("#parcours","Revenir au parcours")}</section>`;

  function deck(n) {
    $("breadcrumb").innerHTML = `Cap Luciole ${icon("right")} <strong>Escale ${n}</strong>`;
    if (!items(n).length) { $("page").innerHTML = unready(); return; }
    const currentProject = stage(first());
    const suggested = n<=1 ? "signaux" : n<=4 ? "route" : n<=7 ? "cale" : "radio";
    const metric = items(n).filter(m=>m.achieved).length;
    const desc = [
      "Donnez son nom au bateau et fixez sa réserve de départ.",
      "Indiquez les caps autorisés sur une grille de cinq cases de côté.",
      "Mémorisez chaque phare atteint, même en cas de deuxième visite.",
      "Faites naviguer le bateau sur le plateau avec votre code Java.",
      "Affichez le record de chaque pilote sans doublon.",
      "Enregistrez les victoires et retrouvez-les à la partie suivante.",
      "Sélectionnez les traversées gagnées pour le classement.",
      "Reliez les commandes du plateau à votre serveur Spring Boot.",
      "Reprenez une partie après avoir fermé puis rouvert votre serveur."
    ];
    $("page").innerHTML = `${contentNote()}<section class="sea-cover">
      <div class="sea-label">${icon("ship")} Projet de jeu · 9 missions</div>
      <h1>Cap Luciole</h1>
      <p>Trois phares à rallumer et vingt unités d’énergie pour revenir au port. Découvrez le jeu, puis construisez votre propre version en Java.</p>
      <div class="actions">${demo()}<a href="#fiche/${first()}" class="sea-open">${count("luciole")===9?"Revoir la mission 9":"Ma mission "+currentProject} ${icon("next")}</a></div>
    </section>
    <nav class="voyage-steps" aria-label="Les neuf escales">${stages.map((s,i)=>`<a href="#escales/${i+1}"
        aria-label="Escale ${i+1} · ${html(s.theme)}" title="${html(s.theme)}"
        class="${won(i+1)?"won":""}" ${i+1===n?'aria-current="step"':""}>
        <span>${won(i+1)?icon("check"):num(i+1)}</span></a>`).join("")}</nav>
    <div class="columns adventure-grid"><div class="stack">
      <div class="panel opportunities">
        <div class="panel-head"><div><div class="overline">Escale ${num(n)}</div><h2>${html(stages[n-1].theme)}</h2></div>
          <span class="pill">${metric}/3 réussites</span></div>
        ${items(n).map(item=>`<a class="challenge-row ${item.passed?"done":""}" href="#fiche/${item.id}">
          <span class="crest ${kind(item.id)}">${icon(item.passed?"check":symbols[kind(item.id)])}</span>
          <div><span class="tiny">${labelling[kind(item.id)]} · ${item.passed?"Réussi":item.attempts?"À reprendre":"À découvrir"}</span>
          <h3>${html(item.title)}</h3><p>${kind(item.id)==="luciole"?desc[n-1]:explain[kind(item.id)]}</p></div>
          ${icon("right")}</a>`).join("")}
        <p class="tip">${n>currentProject ? `Pour construire le jeu, commencez par <a class="textlink" href="#fiche/${first()}">la mission ${currentProject}</a>. `:""}Les missions partagent les mêmes fichiers. Chaque enquête et chaque défi se jouent séparément.</p>
      </div>
      <div class="actions">${link("#parcours/"+n,"Retour au cours et à l’atelier")}${n<9 ? link("#escales/"+(n+1),"Escale suivante"):""}</div>
    </div>
    <div class="stack">
      <section class="panel pad quick-play">
        <div class="eyebrow">${icon("game")} Mini-jeu conseillé</div><h2>${Arcade.names[suggested]}</h2>
        <p>${Arcade.descriptions[suggested]}</p>
        <div class="actions"><a href="#jeux/${suggested}" class="primary">Jouer ${icon("play")}</a>${link("#jeux","Les 4 jeux")}</div>
      </section>
      <section class="panel pad"><h2>${icon("medal")} Carnet de bord</h2>
        <p>${earned()} activités réussies sur 27. Terminez les trois activités d’une escale pour gagner son fanion.</p>
        ${flags()}${link("#revisions","Faire une révision")}</section>
    </div></div>`;
  }

  function flags() {
    return `<div class="flags">${stages.map((s,i)=>`<a class="${won(i+1)?"won":""}" href="#escales/${i+1}"
      title="Escale ${i+1} · ${html(s.theme)}" aria-label="Escale ${i+1} ${won(i+1)?"complète":"à poursuivre"}">${won(i+1)?icon("flag"):i+1}</a>`).join("")}</div>`;
  }

  function returnLink(id) {
    const n = stage(id);
    return link("#escales/"+n,"Escale "+n);
  }

  function hintTab(local) {
    const id = local.id, visible = book.hints[id] || [], next = visible.length + 1;
    const hintTitles = ["Observer", "Retrouver la notion", "Essayer une action"];
    $("doc").innerHTML = `<div class="hint-box">
      <span class="eyebrow">${icon("bulb")} Aide progressive</span>
      <h3>Un indice à la fois</h3>
      <p>Essayez une modification entre deux indices. Les indices restent accessibles et vos points sont conservés.</p>
      ${visible.map((text,i)=>`<div class="clue"><b>${i+1} · ${hintTitles[i]}</b><p>${html(text)}</p></div>`).join("")}
      ${next<=3 ? `<button type="button" class="outline" id="more-hints">Voir l’indice ${next} sur 3</button>` :
        '<p>Vous avez les trois indices. Revenez au sujet et testez votre idée sur un exemple.</p>'}
      <p class="hint-foot">${Solo.coached() ? "Le bilan destiné au formateur indique" : "Le bilan exporté indique"} combien d’indices ont été ouverts.</p></div>`;
    const more = $("more-hints");
    if (more) more.onclick = async () => {
      more.disabled = true;
      try {
        const response = await request("/api/pratique",{type:"hint",id,value:next});
        book.hints[id] = response;
        if (editor !== local || more !== $("more-hints")) return;
        hintTab(local);
        const clue = $("doc").querySelector(".clue:last-of-type");
        if (clue) {
          clue.tabIndex = -1;
          clue.focus({preventScroll:true});
          clue.scrollIntoView({block:"nearest"});
        }
      } catch (e) { more.disabled=false; notify(e.message); }
    };
  }

  function projectActions(id) {
    if (!matches(id) || kind(id) !== "luciole") return "";
    const n = stage(id);
    const ready = byId[id]?.achieved;
    let links = "";
    if (n<8 && ready) {
      const touch = ["","Votre nom de bateau et votre réserve apparaissent sur la carte.",
        "Vos déplacements sont actifs. Les phares et la fin de partie sont encore simulés.",
        "Vos phares sont actifs. La fin de partie est encore simulée.",
        "Toutes les règles de la traversée utilisent maintenant votre Java.",
        "Comparez les records de la régate avant et après votre victoire.",
        "Enregistrez une victoire et rouvrez le plateau pour retrouver le fichier.",
        "Lancez votre sélection SQL et comparez les lignes avec le classement."];
      links = navLink("Jouer avec mon Java","/cap/index.html?mode=java&mission="+n+Cle.query()) +
        "<small>"+touch[n]+" Le plateau utilise la dernière version validée de cette mission.</small>";
    } else if (n<8) {
      links = navLink("Découvrir le jeu","/cap/index.html?mode=essai") +
        "<small>Validez cette mission pour voir votre code sur la carte.</small>";
    }
    if (n>=8) links = '<div id="server-tools" class="actions"></div>';
    return `<div id="luciole-tools" class="actions">${links}</div>`;
  }

  function situation(id) {
    if (!matches(id)) return "";
    const n = stage(id), wanted = stage(first()), task = byId[id];
    let detail = "";
    if (kind(id)==="luciole" && n>wanted) {
      detail = `Les tests reprennent les étapes précédentes. ${link("#fiche/luciole-"+wanted,"Revoir la mission "+wanted)}`;
    } else if (task?.passed) {
      detail = `${icon("check")} Réussi · ${won(n)?"Fanion de l’escale "+n+" obtenu":Solo.coached()?"Montrez votre variante":"Inventez une variante"}`;
    } else {
      detail = kind(id)==="enquete" ? "Lancez les tests avant de modifier le code." :
        kind(id)==="defi" ? "Essayez une première fois en autonomie." : "Chaque mission conserve le code de la précédente.";
    }
    const next = items(n).find(m=>!m.passed && m.id!==id);
    const play = task?.passed && kind(id)==="luciole" && n<8 ?
      navLink("Jouer avec mon Java","/cap/index.html?mode=java&mission="+n+Cle.query()) : "";
    return `<div class="mission-help ${task?.passed?"achieved":""}"><span>${detail}</span>${play}
      ${task?.passed && next ? link("#fiche/"+next.id,labelling[kind(next.id)]+" · "+next.title) :
        task?.passed && n<9 ? link("#escales/"+(n+1),"Escale suivante") :
        task?.passed ? link("#rapports","Voir mon bilan"):""}</div>`;
  }

  function results() {
    if (!book.missions.length) return warning || notice() ? `<p>${html(warning || notice())}</p>` : "";
    const completed = book.cards.filter(card=>book.reviews[card.id]?.lastOk).length;
    return `${contentNote()}<section class="panel pad cap-review">
      <div><h2>${icon("ship")} Cap Luciole</h2>
        <p>${count("luciole")}/9 missions · ${count("enquete")}/9 enquêtes · ${count("defi")}/9 défis</p>
        ${flags()}${link("#escales","Retrouver ma prochaine escale")}</div>
      <div><h2>${icon("review")} Révisions</h2>
        <p>${completed} cartes réussies sur ${book.cards.length} · ${due().length} à revoir</p>
        <p>${Object.keys(book.games).length} mini-jeux essayés sur 4</p>
        ${link("#revisions","Ouvrir les cartes")}</div>
    </section>
    <section class="panel pad export-box">
      <div><h2>Partager mon bilan</h2>
      <p>Le fichier contient les progressions, les dates, les indices ouverts et les résultats des activités. Votre code, vos saisies, vos pseudos et vos chemins de fichiers restent sur ce poste.</p>
      <small>${Solo.coached() ? "Décidez vous-même de remettre ce fichier au formateur." : "Décidez vous-même avec qui partager ce fichier."}</small></div>
      <button class="outline" type="button" id="export-progress">${icon("download")} Exporter le bilan</button>
    </section>`;
  }

  function exportFile() {
    const data = {
      format:"piscine-java-bilan",version:1,date:book.today,
      exercices:Object.fromEntries(Object.values(exercises).filter(ex=>ex.attempted || done(ex.id))
        .map(ex=>[ex.id,done(ex.id)?"ok":"essaye"])),
      ateliers:labs.map(l=>l.done?"ok":l.attempted?"essaye":"vide"),
      activites:Object.fromEntries(book.missions.filter(m=>m.attempts).map(m=>
        [m.id,{essais:m.attempts,reussi:m.passed,acquis:m.achieved,date:m.date}])),
      indices:Object.fromEntries(Object.entries(book.hints).filter(([,h])=>h.length).map(([id,h])=>[id,h.length])),
      revisions:Object.fromEntries(book.cards.filter(c=>book.reviews[c.id]).map(c=>{
        const r = book.reviews[c.id];
        return [c.id,{essais:r.attempts,bonnes:r.correct,niveau:r.level,dernier:r.lastOk,date:r.date,prochaine:r.due}];
      })),
      jeux:Object.fromEntries(Object.keys(Arcade.names).filter(id=>book.games[id]).map(id=>{
        const g = book.games[id];
        return [id,{essais:g.attempts,record:g.best,dernier:g.last,date:g.date}];
      }))
    };
    const blob = new Blob([JSON.stringify(data,null,2)],{type:"application/json"});
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.download = "Bilan-Piscine-"+book.today+".json";
    link.click();
    setTimeout(()=>URL.revokeObjectURL(link.href),2000);
    notify("Bilan prêt. Conservez votre fichier dans un dossier personnel.");
  }

  async function practice(type,id,value) {
    const records = type === "game" ? book.games : book.reviews;
    const event = {type,id,value,attempt:records[id]?.attempts || 0};
    const result = await request("/api/pratique",event);
    records[id] = type==="game" ? result : result.review;
    adopt(book);
    return result;
  }

  function resetResults() {
    const button = $("export-progress");
    if (button) button.onclick = async () => {
      button.disabled = true;
      try {
        await refresh();
        if (warning) throw new Error(warning);
        exportFile();
      } catch (e) { notify(e.message); }
      finally {button.disabled=false;}
    };
  }
  return {matches,stage,kind,title,label,command,home,deck,returnLink,hints,hintTab,projectActions,situation,results,
    resetResults,refreshBook,practice,studied,isDue,due,unready,won,first,link,get book(){return book;}};
})();
