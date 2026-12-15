/* Lecteur local de l’export produit par Cap.exportFile. Aucune saisie du stagiaire n’est nécessaire. */
(() => {
  "use strict";
  const {steps:stages,names,cards} = JSON.parse(byId("catalog").textContent);
  const games = {
    signaux:"Signaux du phare",route:"Pilote automatique",cale:"La grue du port",radio:"Radio HTTP"
  };
  const guided = stages.flatMap(s=>s.exos);
  const exercises = Object.keys(names).filter(id=>/^\d/.test(id));
  const extra = exercises.filter(id=>!guided.includes(id));
  const types = ["luciole","enquete","defi"];
  const missions = n=>types.map(type=>type+"-"+n);
  const activities = stages.flatMap((s,i)=>missions(i+1));
  const cardIds = cards.map(c=>c.id);
  const dateFr = s=>s.split("-").reverse().join("/");
  const nb = (n,text)=> n+" "+text+(n===1?"":"s");
  const count = (items,predicate)=>items.filter(predicate).length;
  let current, earlier, demo = false;

  // Toute clé inconnue fait échouer la lecture avant de modifier le tableau affiché.
  const obj = o=>!!o && typeof o==="object" && !Array.isArray(o);
  const keys = (o,expected)=>obj(o) && Object.keys(o).length===expected.length && expected.every(k=>Object.hasOwn(o,k));
  const entries = (o,known,test)=>obj(o) && Object.entries(o).every(([id,value])=>known.includes(id) && test(value));
  const integer = (n,min,max=2147483647)=>Number.isInteger(n) && n>=min && n<=max;
  const bool = x=>typeof x==="boolean";
  const date = x=>{
    if (typeof x!=="string" || !/^\d{4}-\d\d-\d\d$/.test(x)) return false;
    const d = new Date(x+"T12:00:00Z");
    return Number.isFinite(d.getTime()) && d.toISOString().slice(0,10)===x;
  };
  const tried = x=>date(x.date) && integer(x.essais,1);
  const challenge = m=>keys(m,["essais","reussi","acquis","date"]) && tried(m) &&
    bool(m.reussi) && bool(m.acquis) && (!m.reussi || m.acquis);
  const review = r=>keys(r,["essais","bonnes","niveau","dernier","date","prochaine"]) && tried(r) &&
    integer(r.bonnes,0,r.essais) && integer(r.niveau,0,5) && bool(r.dernier) && date(r.prochaine) &&
    (r.dernier ? r.bonnes>0 && r.niveau>0 && r.prochaine>r.date : r.bonnes<r.essais && r.niveau===0 && r.prochaine===r.date);
  const game = g=>keys(g,["essais","record","dernier","date"]) && tried(g) &&
    integer(g.record,0,4) && integer(g.dernier,0,g.record);
  const status = value=>value==="ok" || value==="essaye";
  function valid(data) {
    return keys(data,["format","version","date","exercices","ateliers","activites","indices","revisions","jeux"]) &&
      data.format==="piscine-java-bilan" && data.version===1 && date(data.date) &&
      entries(data.exercices,exercises,status) &&
      Array.isArray(data.ateliers) && data.ateliers.length===9 && data.ateliers.every(v=>v==="vide" || status(v)) &&
      entries(data.activites,activities,challenge) && entries(data.indices,Object.keys(names),v=>integer(v,1,3)) &&
      entries(data.revisions,cardIds,review) && entries(data.jeux,Object.keys(games),game);
  }

  // Les textes sont affectés avec textContent, y compris les libellés intégrés à la construction du guide.
  function el(tag,css="",value) {
    const node = document.createElement(tag);
    if(css) node.className = css;
    if(value!==undefined) node.textContent = value;
    return node;
  }
  function block(title,desc) {
    const panel = el("section","board-panel");
    panel.append(el("h2","",title));
    if(desc) panel.append(el("p","summary-note",desc));
    return panel;
  }
  const done = (d,id)=>d.exercices[id]==="ok";
  const earned = (d,id)=>d.activites[id]?.acquis;
  const flag = (d,n)=>missions(n).every(id=>earned(d,id));
  const errors = d=>activities.filter(id=>d.activites[id] && !d.activites[id].reussi)
    .sort((a,b)=>d.activites[b].date.localeCompare(d.activites[a].date) || d.activites[b].essais-d.activites[a].essais);
  const missing = (d,i)=>d.ateliers[i]!=="ok" || stages[i].exos.some(id=>!done(d,id));
  const pending = d=>cards.filter(c=>d.revisions[c.id]?.prochaine<=d.date)
    .sort((a,b)=>Number(d.revisions[a.id].dernier)-Number(d.revisions[b.id].dernier) ||
      d.revisions[a.id].prochaine.localeCompare(d.revisions[b.id].prochaine));
  function counters(d) {
    return [
      ["Exercices guidés",count(guided,id=>done(d,id)),guided.length],
      ["Ateliers validés",count(d.ateliers,x=>x==="ok"),9],
      ["Missions du jeu",count(activities,id=>id.startsWith("luciole-") && earned(d,id)),9],
      ["Fanions obtenus",count(stages,(_,i)=>flag(d,i+1)),9]
    ];
  }
  function totals() {
    const list = el("div","metrics");
    const previous = earlier && counters(earlier);
    counters(current).forEach(([caption,value,max],i)=>{
      const metric = el("div","metric");
      const digits = el("div","digits",value);
      digits.append(el("span",""," / "+max));
      const progress = el("progress");
      progress.setAttribute("aria-label",caption);
      progress.max = max;
      progress.value = value;
      metric.append(el("strong","",caption),digits,progress);
      if(previous) {
        const diff = value-previous[i][1];
        metric.append(el("div","delta"+(diff>0?" rise":""),diff===0?"Inchangé":(diff>0?"+":"")+diff+" depuis le bilan précédent"));
      }
      list.append(metric);
    });
    return list;
  }
  function linkToNotes(n) {
    const button = el("button","to-notes","Noter mon observation · étape "+n);
    button.onclick = ()=>{
      show("tracking");
      const row = steps[n-1];
      row.querySelector(".notes").focus({preventScroll:true});
      row.scrollIntoView({block:"center"});
    };
    return button;
  }
  function proposal() {
    const retry = errors(current)[0];
    const card = pending(current)[0];
    const first = stages.findIndex((s,i)=>missing(current,i));
    const triedExercise = guided.find(id=>current.exercices[id]==="essaye");
    let n,goal,why;
    if(retry) {
      const m = current.activites[retry];
      n = Number(retry.split("-")[1]);
      goal = names[retry];
      why = nb(m.essais,"essai")+" au total. Le dernier test est à reprendre. Demandez de relire la première erreur et de prédire le résultat sur un autre exemple.";
    } else if(card && !current.revisions[card.id].dernier) {
      n = card.step;
      goal = "Carte à reprendre · "+card.title;
      why = "Faites expliquer le dernier choix, puis ouvrez la fiche « "+names[card.lesson]+" » et changez une donnée avec l’apprenant.";
    } else if(triedExercise) {
      n = 1+stages.findIndex(s=>s.exos.includes(triedExercise));
      goal = names[triedExercise];
      why = "L’exercice a été essayé. Reprenez un exemple, comparez le résultat prévu au résultat observé et laissez l’apprenant faire la correction.";
    } else if(first>=0) {
      n = first+1;
      goal = "Étape "+n+" · "+stages[first].theme;
      why = "Première étape du parcours guidé encore ouverte. Demandez une courte démonstration de ce qui fonctionne déjà avant de poursuivre.";
    } else {
      n = 9;
      goal = "Démonstration en autonomie";
      why = "Demandez de gagner une partie ou de modifier une tâche, de relancer le serveur, puis de retrouver les données en expliquant où elles sont enregistrées.";
    }
    const panel = el("section","board-panel coaching");
    panel.append(el("div","kicker","Prochain échange possible"),el("h2","",goal),el("p","",why));
    const variant = el("p","variation");
    variant.append(el("strong","","Variante de l’atelier · "),stages[n-1].variante);
    panel.append(variant,linkToNotes(n));
    return panel;
  }
  function tag(label,tone="") {return el("span","state-chip "+tone,label);}
  function listLine(container,title,desc,tone="") {
    const row = el("div","list-line");
    row.append(el("span","",title),tag(desc,tone));
    container.append(row);
  }
  function activityTag(id) {
    const value = current.activites[id];
    if(!value) return tag("À découvrir");
    if(!value.reussi) return tag(value.acquis?"À retester":"À reprendre","again");
    return tag(earlier && !earned(earlier,id) ? "Nouveau succès" : "Réussi","yes");
  }

  function byStep() {
    const section = block("Les neuf étapes","Ouvrez une ligne pour voir les essais, les indices et les cartes. Une réussite reste acquise si un test ultérieur échoue.");
    const header = el("div","map-grid map-head");
    for(const text of ["Étape","Exercices","Atelier","Mission","Enquête","Défi"]) header.append(el("b","",text));
    section.append(header);
    const mark = (value,previous)=>value==="ok" ? tag(earlier && previous!=="ok"?"Nouveau succès":"Validé","yes") :
      value==="essaye" ? tag("Essayé","again") : tag("À découvrir");
    stages.forEach((s,i)=>{
      const n = i+1, folder = el("details","stage-details");
      const summary = el("summary","map-grid");
      const caption = el("span","map-title");
      caption.append(el("span","step-id",String(n).padStart(2,"0")),el("strong","",s.theme));
      summary.append(caption);
      const doneCount = count(s.exos,id=>done(current,id));
      const stats = [tag(s.exos.length?doneCount+" / "+s.exos.length:"Sans exercice",
        s.exos.length && doneCount===s.exos.length?"yes":""),mark(current.ateliers[i],earlier?.ateliers[i]),
        ...missions(n).map(activityTag)];
      for (const [j,chip] of stats.entries()) {
        const cell = el("span","map-cell");
        cell.append(el("span","mini-label",header.children[j+1].textContent),chip);
        summary.append(cell);
      }
      const content = el("div","stage-info");
      const ids = [...s.exos,"atelier-"+n,...missions(n)];
      if(n===6) ids.push("projet-2");
      for(const id of ids) {
        const m = current.activites[id];
        const facts = [];
        if(s.exos.includes(id)) {
          facts.push(done(current,id)?"Validé":current.exercices[id]?"Essayé":"À découvrir");
        }
        if(m) {
          facts.push(nb(m.essais,"essai"),dateFr(m.date),m.reussi?"Réussi":m.acquis?"Déjà réussi, à retester":"À reprendre");
          const diff = earlier && m.essais-(earlier.activites[id]?.essais || 0);
          if(diff>0) facts.push("+"+diff+" depuis la comparaison");
        }
        if(current.indices[id]) facts.push(nb(current.indices[id],"indice"));
        if(facts.length) listLine(content,names[id],facts.join(" · "));
      }
      for(const c of cards.filter(c=>c.step===n)) {
        const r = current.revisions[c.id];
        if(!r) continue;
        listLine(content,"Carte · "+c.title,r.bonnes+" / "+r.essais+" · "+
          (r.prochaine<=current.date?"À revoir":"Rappel le "+dateFr(r.prochaine)),r.dernier?"yes":"again");
      }
      content.append(linkToNotes(n));
      folder.append(summary,content);
      section.append(folder);
    });
    const text = types.map((type,i)=>["Missions","Enquêtes","Défis"][i]+" "+
      count(activities,id=>id.startsWith(type+"-") && earned(current,id))+"/9").join("  ·  ");
    section.append(el("p","summary-note foot",text));
    return section;
  }
  function reviews() {
    const due = pending(current);
    const seen = Object.values(current.revisions);
    const n = count(seen,r=>r.dernier);
    const panel = block("Cartes de révision",seen.length+" cartes vues sur 36. Dernière réponse correcte sur "+n+" de ces cartes.");
    if(!due.length) {
      const first = seen.map(r=>r.prochaine).sort()[0];
      panel.append(el("p","",first?"Prochain rappel le "+dateFr(first)+".":"Commencez par quatre cartes de l’étape 1."));
    } else {
      panel.append(el("h3","",nb(due.length,"carte")+" à revoir à la date du bilan"));
      for(const c of due) listLine(panel,"Étape "+c.step+" · "+c.title,
        current.revisions[c.id].dernier?"Rappel":"À reprendre",current.revisions[c.id].dernier?"":"again");
    }
    return panel;
  }
  function assistance() {
    const ids = Object.keys(current.indices).sort((a,b)=>current.indices[b]-current.indices[a]);
    const panel = block("Indices ouverts",ids.length ? "Demandez quelle piste a aidé et pourquoi. Le nombre d’indices ne mesure pas l’autonomie." :
      "Aucun indice ouvert dans ce bilan.");
    const more = el("details","other-clues");
    more.append(el("summary","","Voir les autres fiches"));
    for (const [i,id] of ids.entries()) {
      listLine(i<4 ? panel : more,names[id],current.indices[id]+" / 3");
    }
    if(ids.length>4) panel.append(more);
    return panel;
  }
  function play() {
    const panel = block("Mini-jeux","Chaque partie compte quatre manches. Une manche rapporte un point au premier essai.");
    for(const [id,title] of Object.entries(games)) {
      const g = current.jeux[id];
      listLine(panel,title,g?nb(g.essais,"partie")+" · dernière "+g.dernier+"/4 · record "+g.record+"/4":"À découvrir");
    }
    return panel;
  }
  function more() {
    const panel = block("Catalogue complémentaire","Ces "+extra.length+" exercices sont facultatifs. Ils ne changent pas le total du parcours guidé.");
    const ids = extra.filter(id=>current.exercices[id]);
    if(!ids.length) panel.append(el("p","","Aucun exercice complémentaire essayé."));
    for(const id of ids) listLine(panel,names[id],done(current,id)?"Validé":"Essayé",done(current,id)?"yes":"");
    return panel;
  }
  function recent() {
    const list = errors(current);
    const panel = block("Essais à reprendre","Derniers tests en échec dans les missions, enquêtes et défis. Un essai peut servir à observer une panne volontaire.");
    if(!list.length) panel.append(el("p","","Aucun dernier test en échec dans les escales."));
    for(const id of list) {
      const m = current.activites[id];
      listLine(panel,names[id],dateFr(m.date)+" · "+nb(m.essais,"essai"),"again");
    }
    return panel;
  }
  function render() {
    const result = byId("balance");
    result.replaceChildren();
    byId("readEarlier").hidden = !current || demo || !!earlier;
    byId("forgetEarlier").hidden = !earlier || demo;
    byId("forgetAll").hidden = !current;
    byId("demoBalance").hidden = !!current;
    result.hidden = byId("balanceDates").hidden = !current;
    byId("dashboard").classList.toggle("has-data",!!current);
    byId("readCurrent").textContent = current ? "Ouvrir un autre bilan" : "Ouvrir un bilan";
    if(!current) {
      byId("balanceDates").textContent = "";
      return;
    }
    byId("balanceDates").textContent = (demo?"Exemple fictif · ":"")+"Bilan du "+dateFr(current.date)+
      (earlier?" · Comparé au "+dateFr(earlier.date):"");
    const focus = el("div","board-pair");
    focus.append(proposal(),recent());
    const details = el("div","board-pair");
    details.append(reviews(),assistance(),play(),more());
    result.append(totals(),focus,byStep(),details);
  }

  function sample() {
    const date="2027-01-15";
    const first="2027-01-08";
    const result = (when,essais,reussi=true)=>({essais,reussi,acquis:reussi,date:when});
    const old = {
      format:"piscine-java-bilan",version:1,date:first,
      exercices:{"1.1.1":"ok","1.1.2":"ok","1.1.3":"essaye"},
      ateliers:["ok",...Array(8).fill("vide")],
      activites:{"luciole-1":result(first,2)},
      indices:{"luciole-1":1},revisions:{},jeux:{}
    };
    const latest = {
      ...old,date,
      exercices:{...old.exercices,"1.1.3":"ok","1.2.1":"ok","1.2.2":"ok","1.2.3":"essaye"},
      ateliers:["ok","ok",...Array(7).fill("vide")],
      activites:{...old.activites,"enquete-1":result(first,3),"defi-1":result(date,1),"luciole-2":result(date,3,false)},
      indices:{...old.indices,"enquete-1":2,"1.2.3":1,"luciole-2":2},
      revisions:{
        "r1-1":{essais:1,bonnes:1,dernier:true,niveau:1,date:first,prochaine:"2027-01-09"},
        "r1-2":{essais:2,bonnes:2,dernier:true,niveau:2,date,prochaine:"2027-01-18"},
        "r2-1":{essais:1,bonnes:0,dernier:false,niveau:0,date,prochaine:date}
      },
      jeux:{signaux:{essais:2,record:4,dernier:4,date},route:{essais:1,record:2,dernier:2,date}}
    };
    if(!valid(old) || !valid(latest)) throw new Error("Exemple incomplet.");
    earlier = old; current = latest; demo = true;
    render();
    inform("Données de démonstration. Ouvrez un fichier pour les remplacer.");
  }

  function inform(text,invalid=false) {
    const message = byId("balanceMessage");
    message.textContent = text;
    message.dataset.invalid = String(invalid);
  }
  function picker(field,previous) {
    const input = byId(field);
    input.onchange = async ()=>{
      const file = input.files[0];
      if(!file) return;
      try {
        if(file.size>200000) throw new Error();
        const data = JSON.parse(await file.text());
        if(!valid(data)) throw new Error();
        if(previous) {
          if(!current || demo) return;
          if(data.date>current.date) {
            inform("Le fichier de comparaison est plus récent que le bilan ouvert. Ouvrez d’abord le plus récent.",true);
            return;
          }
          earlier=data;
        } else {
          demo=false; current=data; earlier=null;
        }
        render();
        inform(previous?"Comparaison chargée.":"Bilan chargé.");
      } catch {
        inform("Fichier incompatible. Choisissez un bilan JSON issu de Mes résultats. Les données affichées sont conservées.",true);
      } finally { input.value=""; }
    };
  }
  byId("demoBalance").onclick=sample;
  byId("readCurrent").onclick=()=>byId("currentFile").click();
  byId("readEarlier").onclick=()=>byId("earlierFile").click();
  byId("forgetEarlier").onclick=()=>{earlier=null;render();inform("Comparaison retirée.");};
  byId("forgetAll").onclick=()=>{
    earlier=null; current=null; demo=false; render(); inform("Bilan fermé.");
    byId("readCurrent").focus();
  };
  picker("currentFile",false);
  picker("earlierFile",true);
})();
