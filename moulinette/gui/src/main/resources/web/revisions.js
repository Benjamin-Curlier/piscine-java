/* Quatre cartes à la fois. Les cartes à revoir passent avant les nouvelles. */
"use strict";
const Recall = (() => {
  const formatDay = iso => new Date(iso+"T12:00:00").toLocaleDateString("fr-FR",{day:"numeric",month:"long"});
  function mix(values) {
    const a = [...values];
    for (let i=a.length-1;i>0;i--) {
      const j = Math.floor(Math.random()*(i+1));
      [a[i],a[j]]=[a[j],a[i]];
    }
    return a;
  }

  function ordered(set) {
    const {reviews} = Cap.book;
    const due = mix(set.filter(Cap.isDue)).sort((a,b)=>reviews[a.id].due.localeCompare(reviews[b.id].due));
    const unseen = mix(set.filter(c=>!reviews[c.id]));
    const other = mix(set.filter(c=>reviews[c.id] && !Cap.isDue(c)));
    return [...due,...unseen,...other].slice(0,4);
  }

  // Le rendez-vous de la semaine se termine par une démonstration au clavier.
  const boatChallenges = [
    "Changez le nom du bateau, prévoyez les trois lignes puis retrouvez ce nom sur la carte.",
    "Partez du port. Prévoyez la case atteinte après deux pas vers le nord. Comparez avec deux pas vers l’ouest.",
    "Allumez deux phares, puis revenez sur le premier. Expliquez pourquoi une seule lumière reste à allumer.",
    "Faites un aller-retour près du port avant votre trajet habituel. Prévoyez la différence de score et vérifiez-la.",
    "Avant de regarder les records, placez Nova à égalité avec Lise sur le papier. Expliquez leur ordre et le nombre de lignes.",
    "Enregistrez une victoire, fermez le plateau puis rouvrez-le. Retrouvez la ligne du carnet et le record correspondant.",
    "Comptez les parties de la régate et les victoires. Expliquez pourquoi le classement peut avoir moins de lignes que la requête.",
    "Ouvrez le journal HTTP. Montrez la requête qui crée une partie, puis celle qui déplace le bateau. Expliquez une réponse de refus.",
    "Commencez une partie avec un pseudo fictif. Après redémarrage, essayez un autre pseudo puis le premier. Expliquez le filtre appliqué."
  ];
  function week() {
    const monday = new Date(Cap.book.today+"T00:00:00Z");
    monday.setUTCDate(monday.getUTCDate()-(monday.getUTCDay()+6)%7);
    const date = formatDay(monday.toISOString().slice(0,10));
    const available = Cap.studied();
    const n = available.at(-1);
    const boat = Cap.book.missions.find(m=>m.id==="luciole-"+n)?.achieved;
    const workshop = labs[n-1]?.done;
    const useGame = boat && (!workshop || Math.floor(monday.getTime()/604800000)%2===0);
    const item = (useGame?"luciole-":"atelier-")+n;
    const text = useGame ? boatChallenges[n-1] : stages[n-1].variante;
    const exercise = `<div class="weekly-task"><strong>Étape ${n} · ${html(stages[n-1].theme)}</strong>
      <p>${html(text)}</p>${Cap.link("#fiche/"+item,useGame?"Rejouer ma mission":"Ouvrir mon atelier")}</div>`;
    return {date,n,exercise};
  }

  function weeklyCards(set, n) {
    const latest = ordered(set.filter(c=>c.step===n));
    const older = ordered(set.filter(c=>c.step!==n));
    return mix([...latest.slice(0,2),...older,...latest.slice(2)].slice(0,4));
  }

  function hub() {
    const {cards,reviews} = Cap.book;
    const weekly = week();
    const studied = Cap.studied();
    const available = cards.filter(c=>studied.includes(c.step));
    const due = Cap.due().length;
    const next = Object.values(reviews).map(r=>r.due).filter(d=>d>Cap.book.today).sort()[0];
    const remaining = available.filter(c=>!reviews[c.id]).length;
    const total = Object.values(reviews).filter(r=>r.lastOk).length;
    const summary = due ? `${due} carte${due>1?"s":""} à revoir aujourd’hui` :
      remaining ? "Un rappel en quatre cartes" : "Vos rappels sont à jour";
    $("page").innerHTML = `<h1>Révisions</h1>
      <p class="intro">Prévoyez le résultat avant de répondre. Une explication et une fiche de code accompagnent chaque carte.</p>
      <section class="review-banner panel pad">
        <div><span class="eyebrow">${icon("review")} Rappel du jour</span><h2>${summary}</h2>
          <p>Les cartes à reprendre passent en premier. La série se complète avec les étapes que vous avez déjà essayées.</p>
          <a class="primary" href="#revisions/rappel">Commencer la série ${icon("next")}</a>
        </div><div class="card-count"><strong>${total}<small> / ${cards.length}</small></strong><span>Cartes réussies</span>
        <span>${next?"Prochaine échéance le "+formatDay(next):"4 cartes par étape"}</span></div>
      </section>
      <section class="panel pad weekly">
        <div><span class="overline">Semaine du ${weekly.date}</span><h2>Le défi de la semaine</h2>
          <p>Quatre cartes sur les étapes abordées, puis une démonstration au clavier. ${Solo.coached() ? "Gardez une dizaine de minutes avant votre prochain point." : "Prévoyez une dizaine de minutes."}</p></div>
        <a class="outline" href="#revisions/semaine">Relever le défi ${icon("flag")}</a>
        <details><summary>Voir la démonstration de la semaine</summary>${weekly.exercise}</details>
      </section>
      <section class="panel pad review-info"><h2>Choisir une étape</h2>
        <p>Une erreur remet la carte dans les révisions du jour. Une réussite espace les rappels de 1, 3, 7, 14 puis 30 jours. Rejouer plus tôt reste libre. Aucune réponse ne retire de points.</p>
        <div class="review-list">${stages.map((s,i)=>{
          const row = cards.filter(c=>c.step===i+1);
          const again = row.filter(Cap.isDue).length;
          const ok = row.filter(c=>reviews[c.id]?.lastOk).length;
          return `<a href="#revisions/${i+1}" class="review-step">
            <span class="tiny">Étape ${num(i+1)} · ${ok}/${row.length}</span>
            <strong>${html(s.theme)}</strong>
            <span class="textlink">${again ? again+" à revoir" : ok?"Rejouer":"Découvrir"} ${icon("right")}</span></a>`;
        }).join("")}</div>
      </section>`;
  }

  function series(key) {
    let index = 0, correct = 0;
    const previous = [];
    const weekly = key==="semaine" && week();
    const scope = key==="rappel" || weekly ? Cap.studied() : [Number(key)];
    const available = Cap.book.cards.filter(c=>scope.includes(c.step));
    const queue = weekly ? weeklyCards(available,weekly.n) : ordered(available);
    const main = $("page");
    function question() {
      const card = queue[index];
      if (!card) {
        const mistakes = previous.filter(r=>!r.ok);
        main.innerHTML = `<section class="panel pad quiz finished-set"><span class="eyebrow">${icon("check")} Série terminée</span>
          <h1>${correct} bonne${correct===1?"":"s"} réponse${correct===1?"":"s"} sur ${queue.length}</h1>
          ${weekly?`<h2>Démonstration de la semaine</h2>${weekly.exercise}`:""}
          <p>${mistakes.length?"Rouvrez la fiche correspondant à une erreur et modifiez un exemple avant de réessayer.":
            "Vous pouvez maintenant expliquer une réponse sans regarder le code."}</p>
          <div class="recap">${previous.map(({q,ok,review})=>`<a href="#fiche/${q.lesson}">
            <span class="tiny">${ok?"À revoir le "+formatDay(review.due):"À reprendre aujourd’hui"}</span>
            <strong>${html(q.title)}</strong> ${icon("right")}</a>`).join("")}</div>
          <div class="actions"><a href="#revisions" class="primary">Mes révisions</a>
          ${Cap.link("#parcours","Continuer le parcours")}</div></section>`;
        return;
      }
      const last = Cap.book.reviews[card.id];
      main.innerHTML = `<div class="quiz">
        <div class="heading"><span class="overline">${weekly?"Défi de la semaine · ":""}Carte ${index+1} sur ${queue.length} · Étape ${card.step}</span>
          ${Cap.link("#revisions","Quitter la série")}</div>
        <progress value="${index}" max="${queue.length}" aria-label="Cartes terminées"></progress>
        <section class="panel pad">
          <span class="eyebrow">${icon("review")} ${html(card.title)} · ${!last?"Nouvelle carte":Cap.isDue(card)?"Rappel":"Entraînement"}</span>
          <h1>${html(card.prompt)}</h1>
          ${card.code?`<pre class="quiz-code">${html(card.code)}</pre>`:""}
          <div class="choices">${mix(card.choices.map((choice,i)=>({choice,i}))).map(({choice,i},j)=>
            `<button type="button" class="choice" data-choice="${i}"><span>${String.fromCharCode(65+j)}</span>${html(choice)}</button>`).join("")}</div>
          <div id="quiz-explain" role="status"></div>
        </section></div>`;
      const group = main.querySelector(".choices");
      const buttons = group.querySelectorAll("button");
      for (const b of buttons) b.onclick = async () => {
        for (const x of buttons) x.disabled = true;
        try {
          const result = await Cap.practice("review",card.id,Number(b.dataset.choice));
          if (!group.isConnected) return;
          const {ok,answer,why,review} = result;
          if (ok) correct++;
          previous.push({q:card,ok,review});
          if (!ok) b.classList.add("mistake");
          const right = group.querySelector('[data-choice="'+answer+'"]');
          right.classList.add("right-choice");
          right.insertAdjacentHTML("beforeend",icon("check"));
          $("quiz-explain").innerHTML = `<div class="explanation ${ok?"good":"retry"}">
            <strong>${ok?"Bien vu":"La bonne réponse est "+html(card.choices[answer])}</strong>
            <p>${html(why)}</p><small>${ok?"Prochain rappel le "+formatDay(review.due):"À reprendre à la prochaine série."}</small>
            </div><div class="actions"><button type="button" class="primary" id="next-card">${index+1===queue.length?"Voir le bilan":"Carte suivante"} ${icon("next")}</button>
              ${Cap.link("#fiche/"+card.lesson,"Revoir la fiche")}</div>`;
          main.querySelector("progress").value = index+1;
          $("next-card").onclick=()=>{index++;question();window.scrollTo(0,0);};
          $("next-card").focus({preventScroll:true});
          $("quiz-explain").scrollIntoView({block:"nearest"});
        } catch (error) {
          for (const x of buttons) x.disabled = false;
          notify(error.message);
        }
      };
    }
    question();
  }

  async function render(key) {
    const currentRoute = route;
    await Cap.refreshBook();
    if (route!==currentRoute) return;
    $("breadcrumb").innerHTML = `<a href="#revisions">Révisions</a>${key?icon("right")+" Série":""}`;
    if (!Cap.book.cards.length) { $("page").innerHTML = Cap.unready(); return; }
    if (key==="rappel" || key==="semaine" || /^[1-9]$/.test(key)) series(key);
    else hub();
  }
  return {render,mix};
})();
