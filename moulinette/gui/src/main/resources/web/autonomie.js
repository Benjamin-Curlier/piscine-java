/* Lumi choisit une prochaine action parmi des règles locales. Le serveur évalue le Java et les réponses. */
"use strict";
const Solo = (() => {
  let data, warning = "";
  const available = () => data?.stages?.length === 9;
  const enabled = () => available() && data.solo;
  const unit = n => data?.stages[n - 1];
  const exam = id => /^epreuve-[1-9]$/.test(id || "");
  const graded = id => exam(id) || id === "projet-final" || id === "projet-2";
  const result = id => data?.grades[id];
  const passed = id => result(id)?.passed && !result(id).changed;
  const trained = n => unit(n)?.practice.best >= 2;
  const complete = n => finished(n) && trained(n) && passed("epreuve-" + n) && (n !== 6 || passed("projet-2"));
  const count = test => stages.filter((_, i) => test(i + 1)).length;
  const completed = () => count(complete);
  const finishedAll = () => completed() === 9 && passed("projet-final");
  const lantern = `<svg aria-hidden="true" class="lumi" viewBox="0 0 64 68">
    <g fill="none" stroke="#163a49" stroke-width="3" stroke-linecap="round">
      <path d="M25 14v-3a7 7 0 0 1 14 0v3"/><path fill="#40c5ab" d="M13 24q2-12 19-12t19 12Z"/>
      <path fill="#fff5c3" d="M16 24h32l3 29H13Z"/>
      <path fill="#ffd46a" d="M15 43q9 6 18 2t17-8l1 16H13Z" stroke="none"/>
      <path d="M16 24h32l3 29H13Z"/><rect x="10" y="52" width="44" height="9" rx="4" fill="#40c5ab"/>
      <path d="M24 33v3m16-3v3m-12 4q4 5 8 0"/>
      <path d="M7 16 4 12m3 20H2m55-16 3-4m-3 20h5" stroke="#ecad32"/>
    </g></svg>`;
  const link = (href, text, cls="textlink") =>
    `<a class="${cls}" href="${html(href)}">${html(text)} ${icon("right")}</a>`;
  const lesson = id => "#fiche/" + id;
  const score = n => stages[n-1].exos.filter(done).length;
  const shortDate = date => date ? date.split("-").reverse().join("/") : "";
  const status = id => {
    const r = result(id);
    const success = exam(id)?"Réussie":"Réussi";
    return !r?.attempts ? "À essayer" : r.changed ? "Code modifié · à revérifier" :
      r.passed ? success : r.achieved ? "Déjà "+success.toLowerCase()+" · à reprendre" : "À reprendre";
  };

  async function refreshGuide() {
    try {
      data = await request("/api/autonomie");
      warning = "";
    } catch (error) {
      warning = error.message;
      data = null;
    }
  }

  // Les fiches de complément restent accessibles sans changer l’étape en cours.
  function step(id) {
    if (exam(id)) return Number(id.at(-1));
    if (id === "projet-final") return 9;
    const n = folderOf(id);
    if (n) return n;
    return ({"1":2, "2":3, "3":4, "4":5, "5":6, "6":6})[id?.[0]] || 0;
  }
  function failures(id) {
    if (graded(id)) return result(id)?.failures || 0;
    if (Cap.matches(id)) {
      const m = Cap.book.missions.find(m => m.id === id);
      return m && !m.passed ? m.attempts : 0;
    }
    return data?.blocks[id] || 0;
  }

  function plan(n) {
    const stage = stages[n-1], labId = "atelier-" + n, u = unit(n);
    const examId = "epreuve-" + n;
    const next = stage.exos.find(id => !done(id));
    const retry = !labs[n-1]?.done ? labId : next || (n===6 && !passed("projet-2") ? "projet-2" : examId);
    const misses = failures(retry);
    const help = (Cap.book.hints[retry]?.length || 0) === 3;
    const action = (href, title, why, label) => ({href,title,why,label});
    if (misses && (misses >= 2 || help) && !trained(n)) {
      return action("#entrainement/"+n, "Reprendre sur un exemple court",
        "Vous avez essayé "+(misses>1?"plusieurs fois":"les trois indices")+". "+u.repair, "Essayer un exemple");
    }
    if (!labs[n-1]?.done) {
      return action(lesson(labId), n===1 && !labs[0]?.attempted ? "Modifier ma première tâche" : stage.nom,
        labs[n-1]?.attempted ? u.tip : stage.mission, labs[n-1]?.attempted ? "Reprendre l’atelier" : "Ouvrir l’atelier");
    }
    if (next) return action(lesson(next), exercises[next].title, misses ? u.repair : stage.conseil, "Exercice " + next);
    if (n===6 && !passed("projet-2")) {
      return action(lesson("projet-2"), "Assembler le menu et la sauvegarde",
        "Exécutez un scénario puis faites vérifier votre menu sur un fichier temporaire.", "Ouvrir le projet console");
    }
    if (!trained(n)) return action("#entrainement/" + n, u.focus,
      "Prévoyez deux résultats de suite. Chaque réponse est expliquée avant la question suivante.", "M’entraîner");
    if (!passed(examId)) return action(lesson(examId), u.title, result(examId)?.changed ?
      "Votre code a changé depuis la dernière vérification. Relancez les tests." : misses ? u.repair :
      "Écrivez du Java dans une nouvelle situation. Gardez les aides fermées pour le premier essai.", "Passer l’épreuve");
    if (n < 9) return action("#autonomie/"+(n+1), stages[n].nom, "L’étape "+n+" est terminée. Découvrez la suite.", "Étape suivante");
    const earlier = stages.findIndex((_,i) => !complete(i+1));
    if (earlier >= 0) return action("#autonomie/"+(earlier+1), "Reprendre l’étape "+(earlier+1),
      "Il reste une étape à compléter avant le bilan du parcours.", "Voir ce qui manque");
    if (!passed("projet-final")) return action(lesson("projet-final"), "La relève du port",
      "Complétez votre API Spring Boot. Vérifiez le bilan des tâches après un redémarrage.", "Livrer mon API");
    return action("#autonomie/bilan", "La relève est prête", "Les neuf étapes et les deux projets ont réussi les contrôles.", "Voir mon bilan");
  }

  function home(n) {
    if (!available()) return warning ? link("#autonomie","Vérifier le guide") : "";
    if (!enabled()) return "";
    const u = unit(n);
    const p = plan(n);
    return `<section class="solo-ribbon">
      ${lantern}<div><a href="#autonomie/${n}">Lumi · Mon guide hors ligne ${icon("right")}</a>
        <p>${html(p.href.startsWith("#entrainement") || failures("atelier-"+n) ? p.why : complete(n) ?
          "Étape réussie. "+p.title+"." : u.tip)}</p></div>
      ${link("#autonomie/"+n,"Ma séance","outline")}
    </section>`;
  }

  function checklist(n) {
    const s = stages[n-1], u = unit(n);
    const lines = [];
    function row(name, href, ok, description) {
      lines.push(`<a class="solo-task ${ok?"is-ok":""}" href="${href}">
        <span class="dot">${ok?icon("check"):lines.length+1}</span>
        <span><strong>${html(name)}</strong><small>${html(description)}</small></span>${icon("right")}</a>`);
    }
    row("Atelier · " + s.fichier,lesson("atelier-"+n), labs[n-1]?.done,
        labs[n-1]?.done ? n===1 ? "Programme exécuté" : "Tests réussis" : s.but);
    if (s.exos.length) row("Exercices guidés", "#parcours/"+n, score(n)===s.exos.length,score(n)+" sur "+s.exos.length+" validés");
    if (n===6) row("Projet console", lesson("projet-2"),passed("projet-2"),status("projet-2")+" · 4 scénarios");
    row("Deux prévisions de suite","#entrainement/"+n,trained(n),trained(n)?"Objectif atteint":u.practice.streak+" sur 2 · "+u.focus);
    row("Épreuve · "+u.title,lesson("epreuve-"+n),passed("epreuve-"+n),status("epreuve-"+n)+" · mise en pratique en Java");
    if (n===9) row("Projet final · La relève du port",lesson("projet-final"),passed("projet-final"),status("projet-final")+" · API Spring Boot et H2");
    return lines.join("");
  }

  function backup(n) {
    const missed = Cap.book.cards.find(c=>c.step===n && Cap.book.reviews[c.id]?.lastOk===false);
    const stale = Cap.due().find(c=>c.step===n);
    const blocked = Cap.book.missions.find(m=>Cap.stage(m.id)===n && !m.passed && m.attempts>0);
    const forgotten = missed || stale;
    if (forgotten) return `<p>La carte « ${html(forgotten.title)} » mérite un nouvel essai. Justifiez la réponse à voix haute.</p>
      ${link("#revisions/"+n,"Revoir les cartes de l’étape")}`;
    if (blocked) return `<p>Votre dernier essai de « ${html(blocked.title)} » est à reprendre. Notez l’exemple en échec avant de changer une ligne.</p>
      ${link(lesson(blocked.id),"Retrouver ma fiche")}`;
    return `<p>${html(stages[n-1].variante)}</p>${link("#escales/"+n,"Jouer l’escale de Cap Luciole")}`;
  }

  function draw(key) {
    $("breadcrumb").innerHTML = `<a href="#autonomie">Mon guide</a> ${icon("right")} ${key==="bilan"?"Mes compétences":"Ma séance"}`;
    if (!available()) {
      $("page").innerHTML = `<section class="panel pad"><h1>Mon guide</h1><p>${html(warning || "Ouvrez la distribution complète avec ses épreuves.")}</p>${link("#parcours","Revenir aux ateliers")}</section>`;
      return;
    }
    if (key === "bilan") { report(); return; }
    const n = /^[1-9]$/.test(key) ? Number(key) : focusStep();
    const u = unit(n), p = plan(n);
    const entry = data.solo ? "En autonomie" : "Avec formateur";
    $("page").innerHTML = `<div class="heading solo-heading"><h1>Ma séance</h1>
      <label class="solo-mode" for="solo-mode">Parcours
      <select id="solo-mode">
        <option value="solo" ${data.solo?"selected":""}>En autonomie</option>
        <option value="accompagne" ${data.solo?"":"selected"}>Avec formateur</option>
      </select></label></div>
      ${data.warnings.map(x=>`<p role="alert">${html(x)}</p>`).join("")}
      <section class="solo-hero"><div>
        <div class="overline">Étape ${num(n)} / 09 · ${html(stages[n-1].theme)}</div>
        <h2>${html(p.title)}</h2><p>${html(p.why)}</p>
        <div class="actions">${link(p.href,p.label,"primary")}
        ${link("#autonomie/bilan","Mes compétences")}</div>
      </div><div class="beacon">${lantern}<span>Lumi</span><small>Guide hors ligne</small></div></section>
      <nav class="solo-path" aria-label="Choisir une étape">${stages.map((s,i)=>`<a title="${html(s.nom)}"
        aria-label="Étape ${i+1} · ${html(s.nom)}${complete(i+1)?" · terminée":""}" class="${complete(i+1)?"is-ok":""}"
        href="#autonomie/${i+1}" ${n===i+1?'aria-current="step"':""}>${i+1}${complete(i+1)?icon("check"):""}</a>`).join("")}</nav>
      <div class="columns solo-columns"><div class="stack">
        <section class="panel"><div class="panel-head"><h2>Mon plan de travail</h2><span class="pill">${completed()} / 9 étapes</span></div>
          ${checklist(n)}</section>
        <p>Vous pouvez ouvrir toutes les étapes. Les essais sont illimités. Fermez la correction avant de refaire une variante.</p>
      </div>
      <div class="stack"><section class="panel pad solo-note"><h2>${icon("bulb")} ${html(u.focus)}</h2>
        <p>${html(u.tip)}</p>${readings({cours:[u.course]})}</section>
        <section class="panel pad solo-note"><h2>${icon("review")} Un autre exemple</h2>${backup(n)}</section>
        <details class="panel pad solo-info" id="step-words"><summary>Lexique · Les mots de cette étape</summary>
          <div class="word-tool"></div></details>
        <details class="panel pad solo-info"><summary>Comment fonctionne Lumi ?</summary>
          <p>Le guide choisit des conseils écrits à l’avance selon vos essais, indices et révisions. Tout reste sur cet ordinateur.</p>
          <p>${html(entry)} · ${data.solo?"Les prévisions et les épreuves comptent dans les étapes.":"Vous suivez les ateliers et exercices avec votre formateur. Les épreuves restent accessibles ici."} Changer de mode conserve vos travaux.</p>
        </details></div></div>`;
    $("step-words").ontoggle = event => {
      const parent = event.currentTarget;
      if (parent.open && !parent.querySelector("input")) Lexique.render(parent.querySelector(".word-tool"),n);
    };
    $("solo-mode").onchange = async event => {
      const select = event.target;
      select.disabled = true;
      try {
        await request("/api/accompagnement",{type:"mode",value:select.value});
        await refresh();
        if (select.isConnected) await navigate();
        notify(enabled() ? "Parcours en autonomie activé." : "Parcours accompagné activé.");
      } catch (error) {
        select.disabled=false;
        select.value=data.solo?"solo":"accompagne";
        notify(error.message);
      }
    };
  }

  function focusStep() {
    const index = stages.findIndex((_,i)=>!complete(i+1));
    return index<0 ? 9 : index+1;
  }

  function diagnose(output, u) {
    const rules = [
      [/';' expected|';' attendu|point-virgule/i,"Il manque probablement un point-virgule. Regardez la fin de la ligne signalée et celle juste avant."],
      [/unclosed string|chaîne.*non fermée|chaîne.*non terminée/i,"Retrouvez le guillemet qui commence le texte et vérifiez que le deuxième est sur la même ligne."],
      [/reached end of file|fin du fichier|illegal start|début non conforme/i,"Associez chaque accolade ouvrante à sa fermeture. Vérifiez aussi l’instruction précédente."],
      [/cannot find symbol|symbole introuvable|symbole non trouvé/i,"Comparez le nom signalé et sa déclaration, y compris les majuscules. Vérifiez ensuite où la variable existe."],
      [/incompatible types|types incompatibles|cannot be converted/i,"Identifiez le type attendu à gauche ou après return. Quel est le type réel de la valeur fournie ?"],
      [/InputMismatch|type de la saisie|manque une saisie|NoSuchElementException/i,"Écrivez les réponses dans l’ordre des lectures. Une lecture d’entier attend des chiffres. Ajoutez une ligne par réponse."],
      [/délai.*dépassé|ne s’est pas arrêté|timed out/i,"Notez deux tours de boucle. La variable de la condition doit évoluer vers la sortie. Vérifiez aussi si une lecture attend encore une ligne."],
      [/une espace|espaces? (?:en trop|manquant)|colonne \d+/i,"Remplacez mentalement chaque espace par un point. Comparez les caractères un à un jusqu’à la colonne indiquée."],
      [/serveur.*(occu|arrêt)|port 8080|Arrêtez d’abord/i,"Arrêtez le serveur lancé depuis la Piscine avec son bouton ou la commande atelier arreter. Relancez ensuite une seule vérification."],
      [/outils Maven absents|offline mode|could not resolve|introuvable.*dossier|accès impossible au dossier/i,"Vérifiez que le ZIP complet est extrait, que les dossiers app et runtime sont présents et que vous pouvez écrire dans Mes fichiers. Sauvegardez le dossier de travail avant de réinstaller."],
      [/test[s]? réussi[s]?.*précédent|ordre du groupe/i,"Ouvrez le premier exercice non validé du groupe. Les rendus se valident dans l’ordre."],
      [/Statut après redémarrage|retrouverLaReleveApresRedemarrage/i,"Relisez DepotJpa.enregistrer dans l’atelier 9. Quel objet suivi par JPA est réellement modifié avant la fin de la transaction ?"],
      [/Nombre à faire|Nombre terminé|Nombre total|Bilan du port/i,"Tracez les identifiants sur papier. Un deuxième PATCH change le statut sans créer de tâche. Recomptez à partir de la liste relue."],
      [/scénarios réussis/i,"Repérez le premier scénario manquant à la fin du message. Rejouez ses commandes dans scenario.txt, puis relisez le CSV."],
      [/SQLSyntaxError|JdbcSQL|SQLException/i,"Vérifiez les noms de colonnes dans le schéma et l’ordre des paramètres. Les positions JDBC commencent à 1."],
      [/compilation|error:|erreur :/i,"Commencez par le premier fichier et la première ligne signalés. Une seule erreur peut provoquer tous les messages suivants."]
    ];
    return rules.find(([pattern])=>pattern.test(output))?.[1] || u.repair;
  }

  function help(local, reason) {
    const n = step(local.id), u = unit(n);
    if (!u || editor!==local) return;
    const target = $("doc");
    const tries = failures(local.id);
    const previous = local.lastFeedback || (tries ? local.lesson.lastResult : "") || "";
    const finding = diagnose(previous, u);
    const line = previous.match(/([\w$À-ÿ]+\.java)(?::|\:\[|\[|\s+ligne\s+)(\d+)/i);
    const position = line && local.lesson.files.findIndex(f=>f.path.split("/").pop()===line[1]);
    const options = [
      ["start","Démarrer"],["error","Comprendre l’erreur"],["stuck","Je bloque"],["retry","M’entraîner"],["words","Lexique"]
    ];
    const selected = reason || (tries>=2?"stuck":tries?"error":"start");
    target.innerHTML = `<div class="lumi-title">${lantern}<div><strong>Lumi</strong><small>Guide hors ligne · Étape ${n}</small></div></div>
      <div class="help-options">${options.map(([key,title])=>`<button data-help="${key}" aria-pressed="${selected===key}">${title}</button>`).join("")}</div>
      <div id="advice"></div>`;
    for (const button of target.querySelectorAll("[data-help]")) {
      button.onclick = () => help(local,button.dataset.help);
    }
    const panel = $("advice");
    if (selected==="words") {
      Lexique.render(panel,n);
    } else if (selected==="retry") {
      practice(n,panel,local);
    } else {
      const firstHint = Cap.book.hints[local.id]?.[0];
      const details = {
        start: [u.focus, firstHint || u.tip],
        error: ["À regarder en premier", previous ? finding : "Aucune erreur à expliquer pour le moment. Lancez une vérification après votre prochaine modification. "+u.tip],
        stuck: ["Découper le problème", previous ? finding : u.repair]
      }[selected];
      panel.innerHTML = `<h3>${html(details[0])}</h3><p>${html(details[1])}</p>
        ${line && position>=0 && selected!=="start" ? `<button class="outline" id="locate-error">Aller à ${html(line[1])} · ligne ${Number(line[2])}</button>`:""}
        ${selected==="stuck" ? `<ol><li>Recopiez le plus petit exemple du sujet sur papier.</li><li>${html(details[1]===u.repair?u.tip:u.repair)}</li>
          <li>Changez une seule instruction et relancez. Puis résolvez une autre version, correction fermée.</li></ol>`:""}
        <div class="help-links">
          ${Cap.hints(local.id)?'<button class="textlink" data-open="hints">Voir les indices de ma fiche</button>':""}
          ${local.lesson.tests.length?'<button class="textlink" data-open="tests">Lire un cas de test</button>':""}
          ${local.lesson.attempted?'<button class="textlink" data-open="solution">Comparer avec une correction</button>':""}
          <button class="textlink" id="try-mini">Essayer un exemple court</button>
        </div>
        ${local.id==="projet-final"?link("#fiche/atelier-9","Revenir à mon API d’origine"):""}
        ${state.coursesUrl?readings({cours:recommended[local.id] || [u.course]}):""}`;
      if (previous && selected!=="start") Rescue.offer(panel,previous);
      $("try-mini").onclick = () => help(local,"retry");
      panel.querySelectorAll("[data-open]").forEach(b=>b.onclick=()=>showTab(b.dataset.open));
      if ($("locate-error")) $("locate-error").onclick = () => {
        renderSource(position);
        const area = $("source"), lines = area.value.split("\n");
        const index = Math.max(0,Math.min(lines.length-1,Number(line[2])-1));
        const start = index ? lines.slice(0,index).join("\n").length+1 : 0;
        area.focus();
        area.setSelectionRange(start,start+lines[index].length);
        area.scrollTop = Math.max(0,(index-2)*parseFloat(getComputedStyle(area).lineHeight));
        syncScroll();
      };
    }
    target.scrollTop = 0;
  }

  function hintAfter(kind, text) {
    const panel = $("solo-feedback");
    if (!panel) return;
    panel.hidden = true;
    if (!enabled() || !editor || kind !== "error" || !unit(step(editor.id))) return;
    const local = editor;
    local.lastFeedback = text;
    const repeated = failures(local.id) >= 2;
    panel.innerHTML = `${lantern}<div><strong>${repeated?"Essayons autrement":"Un conseil de Lumi"}</strong>
      <p>${html(diagnose(text,unit(step(local.id))))}</p>
      <button class="textlink">${repeated?"Débloquer cette étape":"Comprendre et corriger"} ${icon("right")}</button></div>`;
    panel.hidden = false;
    panel.querySelector("button").onclick = async () => {
      await showTab("coach");
      help(local,repeated?"stuck":"error");
      $("doc").scrollIntoView({block:"nearest"});
      $("doc").querySelector('[data-help][aria-pressed="true"]')?.focus({preventScroll:true});
    };
  }

  function practice(n, panel, local=null) {
    const u = unit(n);
    const p = u.practice;
    panel.innerHTML = `<div class="solo-practice"><div class="overline">${html(u.focus)}</div>
      <h2>${html(u.prompt)}</h2><pre>${html(u.code)}</pre>
      <form id="solo-guess"><label for="guess">Votre prévision</label>
        <div><input id="guess" maxlength="80" autocomplete="off" required spellcheck="false">
        <button class="primary" type="submit">Vérifier</button></div></form>
      <small>${trained(n)?"Objectif atteint · vous pouvez continuer à vous entraîner.":p.streak+" sur 2 de suite · sans limite d’essais"}</small>
      <div id="solo-reply" role="status"></div></div>`;
    const form=$("solo-guess"), reply=$("solo-reply"), field=$("guess");
    form.onsubmit=async event=>{
      event.preventDefault();
      if (field.disabled) return;
      if (!field.value.trim()) {field.focus(); reply.textContent="Écrivez une prévision avant de vérifier.";return;}
      const value=field.value;
      field.disabled=form.querySelector("button").disabled=true;
      try {
        const response=await request("/api/accompagnement",{type:"drill",step:n,attempt:p.attempts,value});
        await refreshGuide();
        if (!form.isConnected) return;
        const now = response.practice;
        const won = now.streak>=2;
        form.hidden=true;
        form.nextElementSibling.hidden=true;
        reply.className = response.ok?"right-answer":"new-idea";
        const onward = available() ? plan(n) : null;
        reply.innerHTML=`<h3>${response.ok?won?"Deux bonnes prévisions de suite":"Bien vu":"Reprenons ensemble"}</h3>
          <p>Réponse attendue <strong>${html(response.answer)}</strong>. ${html(response.why)}</p>
          <small>${now.streak} de suite · ${now.correct} sur ${now.attempts} au total</small>
          <div class="actions">
          ${local?'<button class="outline" id="return-code">Revenir à mon code</button>':won && onward?link(onward.href,onward.label,"primary"):""}
          <button class="${won?"outline":"primary"}" id="another-drill">${won?"Encore un exemple":"Question suivante"}</button></div>`;
        if(!available()) { reply.append(" Rechargez la page pour retrouver le guide."); return; }
        if ($("return-code")) $("return-code").onclick=()=>{showTab("subject");$("source")?.focus();};
        $("another-drill").onclick=()=>{practice(n,panel,local);$("guess").focus();};
        rail(local?(Cap.matches(local.id)?"escales":"parcours"):"autonomie",n);
        if (!local && enabled()) current=focusStep();
        reply.querySelector(".actions > *")?.focus({preventScroll:true});
        reply.scrollIntoView({block:"nearest"});
      } catch(error) {
        field.disabled=form.querySelector("button").disabled=false;
        reply.textContent=error.message;
        const reset=document.createElement("button");
        reset.textContent="Retrouver ma question";
        reset.className="textlink";
        reset.onclick=async()=>{await refreshGuide();if (panel.isConnected && available()) practice(n,panel,local);};
        reply.append(" ",reset);
      }
    };
  }

  function training(key) {
    if (!available()) { draw(key); return; }
    const n = /^[1-9]$/.test(key) ? Number(key) : focusStep();
    $("breadcrumb").innerHTML=`<a href="#autonomie/${n}">Mon guide</a> ${icon("right")} Entraînement`;
    $("page").innerHTML=`<section class="training">
      <div class="heading"><h1>Avant de coder</h1>${link("#autonomie/"+n,"Ma séance")}</div>
      <p class="intro">Étape ${n} · Prévoyez deux résultats de suite. Une erreur vous donne une explication et un nouvel exemple.</p>
      <div class="panel pad" id="practice"></div>
      <details class="panel pad solo-info"><summary>Un indice de Lumi</summary>
      <p>${html(unit(n).tip)}</p>${readings({cours:[unit(n).course]})}</details></section>`;
    practice(n,$("practice"));
  }

  function ribbon(id) {
    if (!available() || !graded(id)) return "";
    const n=step(id), grade=result(id);
    const summary=grade?.attempts?`${status(id)} · ${grade.attempts} essai${grade.attempts>1?"s":""} · ${shortDate(grade.date)}`:"Premier essai";
    const text=grade?.changed ? "Relancez la vérification pour confirmer cette version."
      + (grade.achieved?" Votre réussite précédente reste dans le carnet.":"") :
      passed(id) ? id==="projet-final"?"Le serveur a conservé les tâches et le bilan après redémarrage.":
      "Tests réussis. Refaites une variante sans regarder l’aide pour vérifier votre compréhension." :
      id==="projet-final"?"Vos classes de l’atelier 9 sont utilisées sur une copie. Vous pouvez garder vos données de travail.":
      id==="projet-2"?"Exécuter le scénario sert à essayer. Vérifier mon projet teste une copie avec quatre contrôles." :
      grade?.attempts ? "Corrigez la première erreur puis recommencez. Chaque vérification porte sur une copie de votre code." :
      "Essayez une première fois sans aide. Les vérifications se font sur une copie de votre code.";
    const go = id==="projet-final" && !passed(id)?link("#fiche/atelier-9","Mon atelier 9"):
      id==="projet-2"?link("#autonomie/"+n,"Ma séance"): "";
    return `<section class="grade-ribbon ${passed(id)?"is-ok":""}"><div>${icon(passed(id)?"medal":"flag")}
      <strong>${html(summary)}</strong><p>${html(text)}</p></div>${go}</section>`;
  }

  function resultLink() {
    return available()?`<section class="panel pad solo-results"><div><h2>${icon("medal")} Mes compétences</h2>
      <p>${completed()} étapes sur 9 · ${count(n=>passed("epreuve-"+n))} épreuves réussies · Projet final ${html(status("projet-final").toLowerCase())}</p></div>
      ${link("#autonomie/bilan","Ouvrir mon bilan","outline")}</section>`:"";
  }

  function report() {
    const total = completed();
    const date = shortDate(Cap.book.today || new Date().toISOString().slice(0,10));
    const level = finishedAll() ? "Parcours terminé" : "Parcours en cours";
    const rows = stages.map((s,i)=>{
      const n = i+1, id="epreuve-"+n, r=result(id);
      const lab = labs[i]?.done ? i===0 ? "Exécuté" : "Réussi" : labs[i]?.attempted ? "À reprendre" : "À commencer";
      const train = trained(n) ? "2 de suite" : unit(n).practice.streak+" / 2";
      const practice = s.exos.length ? score(n)+" / "+s.exos.length : "—";
      return {n,skill:unit(n).skill,lab,train,practice,exam:status(id),date:shortDate(r?.date),ok:complete(n)};
    });
    const dateLabel = id => result(id)?.date?" · "+shortDate(result(id).date):"";
    const next = plan(focusStep());
    const advice = finishedAll() ? "Pour aller plus loin, ajoutez un cas de test sur une tâche rouverte et expliquez son chemin du navigateur à H2." :
      "Prochaine action · "+next.label+" — "+next.title;
    const caveat = "Ce bilan décrit les cas vérifiés sur ce poste. Il ne garantit pas que le travail a été réalisé sans aide. Refaites une variante pour tester votre autonomie.";
    const projects = [
      ["projet-2","Projet console","Création, erreurs, enregistrement CSV et relecture."],
      ["projet-final","Projet Spring Boot","HTTP, filtres, bilan des tâches et redémarrage avec H2."]
    ];
    $("page").innerHTML=`<article class="solo-report">
      <div class="heading"><h1>Mes compétences</h1><div class="actions">
        <button id="solo-text" class="outline">${icon("download")} Enregistrer le texte</button>
        <button id="solo-print" class="primary">Imprimer</button></div></div>
      <div class="solo-results panel pad"><div><span class="overline">Piscine Java · ${date}</span>
        <h2>${html(level)} · ${total} / 9 étapes</h2><p>${html(advice)}</p></div>
        ${link(finishedAll()?"#parcours/9":next.href,finishedAll()?"Revoir mon API":next.label,"outline")}</div>
      <p class="solo-legend">Une étape réunit l’atelier, les exercices guidés éventuels, deux prévisions de suite et l’épreuve. L’étape 6 inclut le menu. Le parcours se termine avec l’API finale.</p>
      <div class="panel solo-grid">
        <div class="grade-line header"><span>Compétence</span><span>Atelier</span><span>Exercices</span><span>Prévisions</span><span>Épreuve</span></div>
        ${rows.map(r=>`<a class="grade-line ${r.ok?"is-ok":""}" href="#autonomie/${r.n}">
          <strong><span>${r.n}</span>${html(r.skill)} ${r.ok?icon("check"):""}</strong>
          <span data-label="Atelier">${r.lab}</span><span data-label="Exercices">${r.practice}</span>
          <span data-label="Prévisions">${r.train}</span><span data-label="Épreuve">${r.exam} <small>${r.date}</small></span></a>`).join("")}
      </div>
      <div class="solo-projects">${projects.map(([id,title,checks])=>`<a href="#fiche/${id}" class="panel pad ${passed(id)?"is-ok":""}">
        <h2>${icon(passed(id)?"check":"code")} ${title}</h2><p>${checks}</p><strong>${status(id)}${dateLabel(id)}</strong></a>`).join("")}</div>
      <p class="solo-legend">${caveat}</p></article>`;
    $("solo-print").onclick=()=>window.print();
    $("solo-text").onclick=()=>{
      const lines=[`Piscine Java · ${level} · ${total}/9 étapes · ${date}`,advice,"",
        ...rows.flatMap(r=>[r.n+". "+r.skill,`Atelier ${r.lab} · Exercices ${r.practice} · Prévisions ${r.train} · Épreuve ${r.exam} ${r.date}`,""]),
        ...projects.map(([id,title,checks])=>title+" · "+status(id)+dateLabel(id)+" — "+checks),"",caveat];
      const url=URL.createObjectURL(new Blob(["\ufeff"+lines.join("\r\n")],{type:"text/plain;charset=utf-8"}));
      const a=document.createElement("a");
      a.href=url;
      a.download="Mes-competences-Java.txt";
      a.click();
      setTimeout(()=>URL.revokeObjectURL(url),2000);
    };
  }

  function nextTask(n) {
    if (!enabled() || !finished(n)) return null;
    return plan(n);
  }

  return {available,enabled,exam,graded,passed,complete,focusStep,refreshGuide,home,draw,training,help,hintAfter,ribbon,resultLink,nextTask};
})();
