/* Quatre jeux courts. Le résultat et le record restent dans le carnet du poste. */
"use strict";
const Arcade = (() => {
  const names = {signaux:"Signaux du phare",route:"Pilote automatique",cale:"La grue du port",radio:"Radio HTTP"};
  const levels = {signaux:1,route:2,cale:5,radio:8};
  const descriptions = {
    signaux:"Reliez les lignes de Java aux messages qui s’allument sur les phares.",
    route:"Programmez une suite de caps pour atteindre la lumière sans toucher les récifs.",
    cale:"Ordrez les caisses et choisissez laquelle le quai va recevoir.",
    radio:"Réglez la radio sur le bon verbe HTTP et le statut attendu pour chaque message."
  };
  const labels = {signaux:"Textes et nombres",route:"Instructions et boucles",cale:"Files et piles",radio:"Requêtes et réponses"};
  const entries = Object.keys(names);
  const pictures = {
    signaux:`<path fill="#ffe397" d="M56 34 8 11V54ZM72 34l48-19v38Z" opacity=".8"/>
       <path fill="#fff1d7" d="M55 38H73L80 85H48Z"/><path fill="#f98652" d="M53 51h22l2 13H51ZM48 28l16-15 16 15Z"/>
       <path stroke="#17334b" stroke-width="4" fill="#ffdd7d" d="M55 28h18v13H55Z"/>
       <path fill="#19374d" d="M46 40h36v5H46zm12 45v-8a6 6 0 0 1 12 0v8Z"/>
       <path d="M9 85q12-8 26 0t27 0 27 0 27 0" fill="none" stroke="#77ead0" stroke-width="5"/>`,
    route:`<path stroke="#cff9ec" stroke-width="3" stroke-linecap="round" stroke-dasharray="4 7" d="M27 81H105V18H62" fill="none"/>
       <circle cx="62" cy="18" r="7" fill="#ffd46a"/><circle cx="62" cy="18" r="14" fill="none" stroke="#ffed96"/>
       <g transform="translate(5 29)">${boat()}</g>`,
    cale:`<path d="M21 84V16H108M21 47l32-31M90 16v18l-7 7h14l-7-7" stroke-width="6" stroke-linecap="round" stroke-linejoin="round" stroke="#ffdb83" fill="none"/>
       <g stroke="#112f45" stroke-width="3"><rect x="34" y="58" width="30" height="27" rx="3" fill="#81e1be"/>
       <rect x="67" y="58" width="30" height="27" rx="3" fill="#f69569"/><rect x="78" y="40" width="26" height="24" rx="3" fill="#b5c5fe"/></g>
       <path d="M9 86H115" stroke="#84ded4" stroke-width="4"/>`,
    radio:`<rect x="23" y="41" width="81" height="48" rx="10" fill="#edb45e"/>
       <rect x="30" y="49" width="66" height="13" rx="3" fill="#14324c"/>
       <path stroke="#d8fbf2" stroke-width="4" stroke-linecap="round" d="M35 41 21 9m45 63h25M66 79h18"/>
       <path stroke="#6bedd2" stroke-width="4" stroke-linecap="round" fill="none" d="M61 29q11-11 22 0M51 18q21-19 42 0"/>
       <circle fill="#14324c" cx="44" cy="75" r="9"/><path stroke="#ffbf5d" stroke-width="3" d="M73 50v11"/>`
  };
  function boat() {
    return `<path fill="#ffd36d" d="M4 35h53L45 48H15Z"/><path fill="#fafff7" d="M27 2 7 31h20Z"/>
      <path fill="#8decd1" d="M31 9v22h20Z"/>`;
  }
  const image = kind => `<svg aria-hidden="true" viewBox="0 0 128 100">${pictures[kind]}</svg>`;
  function catalogue() {
    $("page").innerHTML=`<h1>Mini-jeux</h1>
      <p class="intro">Quatre manches par jeu, sans chronomètre. Essayez les commandes, observez leur effet et améliorez votre record.</p>
      <div class="game-shelf">${entries.map(id=>{
        const stat = Cap.book.games[id];
        return `<a class="game-box panel" href="#jeux/${id}">
          <div class="mini-art ${id}">${image(id)}</div>
          <div><div class="overline">Étape ${levels[id]} · ${labels[id]}</div><h2>${names[id]}</h2><p>${descriptions[id]}</p>
          <span class="textlink">${stat?"Rejouer · record "+stat.best+"/4":"Jouer"} ${icon("play")}</span></div></a>`;
      }).join("")}</div>
      <section class="sea-strip"><div><div class="sea-label">${icon("ship")} Cap Luciole</div>
      <a href="#escales" class="sea-name">Construire mon jeu en Java ${icon("next")}</a></div>
      <a class="play-cap" href="/cap/index.html?mode=essai" target="_blank" rel="noopener">${icon("play")} Jouer en découverte</a></section>`;
  }

  const rand = (low,high) => low+Math.floor(Math.random()*(high-low+1));
  const ok = text => `<span class="ok">${icon("check")} ${html(text)}</span>`;

  function signals(turn) {
    const n = rand(2,7), m = rand(2,8);
    const sum = n+m, concat = String(n)+String(m);
    const options = [
      {code:`System.out.println(${n} + ${m});`,answer:String(sum),
        why:"Les deux valeurs sont des nombres. Le signe + indique une addition."},
      {code:`System.out.println("${n}" + ${m});`,answer:concat,
        why:"Le premier élément est du texte. Le chiffre suivant vient se coller à sa droite."},
      {code:`int a = ${n};\nSystem.out.println("a" + ${m});`,answer:"a"+m,
        why:"Entre guillemets, a est une lettre. La valeur de la variable a ne change pas le message."},
      {code:`int a = ${m};\nSystem.out.println("a" + (${n} + a));`,answer:"a"+sum,
        why:"La somme entre parenthèses est évaluée en premier. La lettre a est ensuite placée devant le résultat."}
    ];
    const task = options[turn];
    $("table-jeu").innerHTML=`<p>Retrouvez le phare qui reçoit ce message.</p>
      <pre class="quiz-code">${html(task.code)}</pre>
      <div class="lanterns">${Recall.mix(options).map(opt=>`<button type="button" class="lantern" data-beam="${html(opt.answer)}">
        ${image("signaux")}<code>${html(opt.answer)}</code></button>`).join("")}</div>`;
    for (const b of document.querySelectorAll("[data-beam]")) b.onclick = () => {
      for (const x of document.querySelectorAll("[data-beam]")) {
        x.classList.toggle("on", x.dataset.beam===task.answer);
      }
      turnDone(b.dataset.beam===task.answer,`Le signal est « ${task.answer} ». ${task.why}`);
    };
  }

  function cargo(turn) {
    const codes = Recall.mix(["B7","C3","D5","A1","T9","M2"]).slice(0,4);
    const [a,b,c,d] = codes;
    const methods = [
      [["addLast",a],["addLast",b],["addLast",c],["pollFirst"]],
      [["addLast",a],["addLast",b],["addLast",c],["pollLast"]],
      [["addLast",a],["addFirst",b],["addLast",c],["pollFirst"]],
      [["addFirst",a],["addFirst",b],["addLast",c],["pollFirst"],["addFirst",d],["pollLast"]]
    ][turn];
    const box = [];
    const steps = methods.map(([op,x]) => {
      if(op==="addFirst") box.unshift(x);
      if(op==="addLast") box.push(x);
      if(op==="pollFirst") box.shift();
      if(op==="pollLast") box.pop();
      return {op,rows:[...box],code:"file."+op+"("+(x?`"${x}"`:"")+");"};
    });
    const final = steps.pop();
    const before = steps.at(-1).rows;
    const left = final.op==="pollFirst";
    const expected = left ? before[0] : before.at(-1);
    $("table-jeu").innerHTML=`<p>Le quai est vide au départ. Choisissez la caisse retirée par la <strong>dernière ligne</strong>.</p>
      <div class="quay"><pre class="quiz-code">${steps.map(step=>html(step.code)).join("\n")}\n<span>${final.code}</span></pre>
        <div><b>Le registre du quai</b><p>First désigne la gauche et Last la droite. add ajoute une caisse. poll retire une caisse et donne son étiquette.</p></div></div>
      <div class="crates">${Recall.mix(codes.slice(0,turn===3?4:3)).map(x=>`<button class="crate" data-crate="${x}">${x}</button>`).join("")}</div>
      <div id="dock-replay"></div>`;
    for (const btn of document.querySelectorAll("[data-crate]")) btn.onclick=()=>{
      document.querySelector('[data-crate="'+expected+'"]').classList.add("lift");
      $("dock-replay").innerHTML=`<div class="dock-story">${[...steps,final].map(step=>`<div><code>${step.code}</code><span>${step.rows.join(" → ") || "vide"}</span></div>`).join("")}</div>`;
      turnDone(btn.dataset.crate===expected, `Juste avant le retrait, les caisses sont ${before.join(", ")}. Vous retirez ${expected} à ${left?"gauche":"droite"}.`);
    };
  }

  const scenarios = [
    ["Consulter la partie numéro 8, qui existe.","/api/parties/8","GET",200,"Une lecture réussie rend la représentation demandée."],
    ["Créer une partie avec le pseudo Nova.","/api/parties","POST",201,"Une création rend une adresse dans Location et un nouvel identifiant."],
    ["Retrouver une partie dont le numéro 72 est inconnu.","/api/parties/72","GET",404,"L’adresse a un format valide. L’objet recherché est absent."],
    ["Commencer une nouvelle partie avec un pseudo vide.","/api/parties","POST",400,"La requête est lisible mais l’inscription demande un pseudo valide."],
    ["Déplacer le bateau au nord depuis le port avec la bonne énergie.","/api/parties/8","PATCH",200,"Le déplacement modifie la partie en cours et renvoie son nouvel état."],
    ["Rejouer le même déplacement avec une réserve déjà dépassée.","/api/parties/8","PATCH",409,"Le serveur refuse de modifier un état qui a changé entre-temps."],
    ["Consulter le classement vide du port.","/api/classement","GET",200,"Une liste vide est une réponse valide."],
    ["Envoyer le déplacement X, qui est une direction inconnue.","/api/parties/8","PATCH",400,"La commande doit être un des quatre caps reconnus."],
    ["Aller de la case 12 vers le récif en 13 avec une énergie à jour.","/api/parties/8","PATCH",422,"Le serveur reconnaît l’est, mais le récif empêche le mouvement. La réserve reste intacte."]
  ];
  function radio(turn) {
    const [question,url,verb,status,why] = round.exchanges[turn];
    $("table-jeu").innerHTML=`<p>Réglez les deux paramètres pour traiter le message reçu à la capitainerie.</p>
      <div class="radio-screen">${image("radio")}<div><strong>${question}</strong><code>${url}</code></div></div>
      <fieldset class="tuner"><legend>Verbe à émettre</legend>${["GET","POST","PATCH"].map(v=>
        `<button type="button" aria-pressed="false" data-verb="${v}">${v}</button>`).join("")}</fieldset>
      <fieldset class="tuner"><legend>Statut à recevoir</legend>${[200,201,400,404,409,422].map(s=>
        `<button type="button" aria-pressed="false" data-status="${s}">${s}</button>`).join("")}</fieldset>
      <button class="primary" id="transmit" disabled>Transmettre ${icon("next")}</button>`;
    const selected = type=>document.querySelector("[data-"+type+"][aria-pressed=true]")?.dataset[type];
    for (const button of document.querySelectorAll(".tuner button")) button.onclick=()=>{
      for(const b of button.parentElement.querySelectorAll("button")) b.setAttribute("aria-pressed",String(b===button));
      $("transmit").disabled = !selected("status") || !selected("verb");
    };
    $("transmit").onclick=()=>turnDone(selected("verb")===verb && Number(selected("status"))===status,
      `${verb} ${url} → ${status}. ${why}`);
  }

  function pilot(turn) {
    const plan=[
      [12,9,[13],2],
      [12,6,[13,9,10,7],4],
      [15,0,[6,4,9,14],6],
      [12,3,[13,4,5,11,7,15],6]
    ][turn];
    const mirror = Math.random()<.5;
    const flip = pos => mirror ? pos+3-2*(pos%4) : pos;
    const start=flip(plan[0]), goal=flip(plan[1]), reefs=plan[2].map(flip), max=plan[3];
    const directions = {N:"↑",S:"↓",O:"←",E:"→"};
    const code = [];
    let boatPos=start, tried=false, playing=false;
    const board = $("table-jeu");
    board.innerHTML=`<p>Programmez le bateau en ${max} pas au maximum. Atteignez le phare doré en évitant les récifs.</p>
      <div class="pilot"><div class="water" aria-label="Carte de quatre cases de côté">${Array.from({length:16},(_,i)=>
        `<div class="tile ${i===goal?"goal":reefs.includes(i)?"reef":""}" data-pos="${i}"><span>${i}</span>
        ${i===goal ? "✦" : reefs.includes(i)?"▲":""}</div>`).join("")}</div>
        <div><label class="overline" for="repeat">Nombre de pas par cap</label>
        <select id="repeat"><option value="1">Un pas</option><option value="2">Répéter 2 fois</option><option value="3">Répéter 3 fois</option></select>
        <div class="commands">${Object.entries(directions).map(([key,value])=>
          `<button type="button" class="outline" aria-label="Ajouter le cap ${key}" data-cap="${key}">${value}</button>`).join("")}</div>
        <div class="pilot-output"><code id="program"></code><small id="limit"></small></div>
        <div class="actions"><button id="sail" type="button" class="primary">${icon("play")} Exécuter</button>
        <button id="undo" type="button" class="textlink">Retirer un pas</button></div>
        <div id="route-help" role="status"></div>
        <p class="tiny">Départ en ${start} · Phare en ${goal} · Récifs en ${reefs.join(", ")}</p></div></div>`;
    const draw = () => {
      board.querySelector(".token")?.remove();
      board.querySelector('[data-pos="'+boatPos+'"]').insertAdjacentHTML("beforeend",
        `<svg class="token" viewBox="0 0 62 54" aria-label="Bateau en ${boatPos}">${boat()}</svg>`);
      $("program").textContent=code.map(key=>directions[key]).join(" ") || "Votre trajet";
      $("limit").textContent=code.length+" / "+max+" pas";
      for (const b of board.querySelectorAll("[data-cap]")) b.disabled=playing || code.length+Number($("repeat").value)>max;
      $("sail").disabled=playing || !code.length;
      $("undo").disabled=playing || !code.length;
      $("repeat").disabled=playing;
    };
    for (const b of board.querySelectorAll("[data-cap]")) b.onclick=()=>{
      for(let i=0;i<Number($("repeat").value) && code.length<max;i++) code.push(b.dataset.cap);
      boatPos=start; $("route-help").textContent="";draw();
    };
    $("repeat").onchange=draw;
    $("undo").onclick=()=>{code.pop();boatPos=start;draw();};
    $("sail").onclick=async()=>{
      if (playing) return;
      playing=true;boatPos=start;draw();
      $("route-help").textContent="";
      let obstacle="";
      for (const key of code) {
        if (!matchMedia("(prefers-reduced-motion: reduce)").matches) {
          await new Promise(resolve=>setTimeout(resolve,300));
        }
        if (!board.isConnected || board!==$("table-jeu") || !$("sail")) return;
        const dest=boatPos+({N:-4,S:4,E:1,O:-1})[key];
        if (dest<0 || dest>=16 || (key==="O"&&boatPos%4===0) || (key==="E"&&boatPos%4===3)) {
          obstacle="Le bateau atteint le bord.";break;
        }
        if (reefs.includes(dest)) {obstacle="La case "+dest+" contient un récif.";break;}
        boatPos=dest;draw();
      }
      if (!obstacle && boatPos===goal) {
        turnDone(!tried,`Le bateau a rejoint le phare en ${code.length} pas. ${code.map(key=>directions[key]).join(" ")}`,true);
      } else {
        tried=true;
        playing=false;
        $("route-help").textContent=(obstacle || "Vous êtes en case "+boatPos+".")+" Modifiez le trajet et réessayez depuis le départ.";
        draw();
      }
    };
    draw();
  }

  let round;
  const games = {signaux:signals,route:pilot,cale:cargo,radio};
  function turnDone(success, explanation, retried=false) {
    if (round.answered) return;
    round.answered=true;
    if (success) round.score++;
    for (const btn of $("table-jeu").querySelectorAll("button")) btn.disabled=true;
    const comment = success ? "Bien joué" : retried ? "Réussi après un nouvel essai" : "Observez la différence";
    $("response").innerHTML=`<div class="explanation ${success||retried?"good":"retry"}">
      <strong>${comment}</strong><p>${html(explanation)}</p></div>
      <button class="primary" id="another">${round.turn===3?"Voir le résultat":"Manche suivante"} ${icon("next")}</button>`;
    $("mini-points").textContent=round.score+" / 4";
    $("another").focus({preventScroll:true});
    $("response").scrollIntoView({block:"nearest"});
    $("another").onclick=async()=>{
      if (round.turn<3) {
        round.turn++;
        show();
        window.scrollTo(0,0);
      } else {
        const currentRound=round;
        const view=route;
        const button=$("another");button.disabled=true;
        try {
          const result=await Cap.practice("game",round.id,round.score);
          if (currentRound!==round || view!==route) return;
          finish(result);
        } catch (e) { button.disabled=false; notify(e.message); }
      }
    };
  }

  function show() {
    const id=round.id;
    round.answered=false;
    $("page").innerHTML=`<div class="quiz mini-board">
      <div class="heading"><span class="overline">Manche ${round.turn+1} sur 4</span>${Cap.link("#jeux","Tous les mini-jeux")}</div>
      <progress value="${round.turn}" max="4" aria-label="Manches jouées"></progress>
      <section class="panel pad">
        <div class="heading"><h1>${names[id]}</h1><span class="pill" id="mini-points">${round.score} / 4</span></div>
        <div id="table-jeu"></div><div id="response" role="status"></div>
      </section>
      <p class="mini-note">Chaque manche réussie du premier coup rapporte un point. Votre record reste acquis. Les mini-jeux sont indépendants des points du catalogue.</p></div>`;
    games[id](round.turn);
  }

  function finish(result) {
    const id=round.id;
    $("page").innerHTML=`<section class="panel pad quiz finished-set">
      <div class="mini-art ${id}">${image(id)}</div><span class="overline">${names[id]}</span>
      <h1>${result.last} sur 4 au premier essai</h1>
      <p>${ok("Record personnel · "+result.best+"/4")} · ${result.attempts===1?"Première partie":result.attempts+" parties"}</p>
      <p>${({signaux:"Dans votre programme, comparez une somme et deux chiffres écrits comme du texte.",
        route:"Dans Cap Luciole, formulez votre prochain trajet en donnant les pas à répéter.",
        cale:"Expliquez ce qui change si le premier colis doit ressortir en dernier.",
        radio:"Essayez à présent le même échange avec votre serveur."})[id]}</p>
      <div class="actions"><button id="replay" class="primary">Rejouer ${icon("refresh")}</button>
      ${Cap.link("#escales/"+levels[id],"Escale "+levels[id])}${Cap.link("#jeux","Tous les jeux")}</div></section>`;
    $("replay").onclick=()=>render(id);
    window.scrollTo(0,0);
  }

  function render(id) {
    if (!Cap.book.missions.length) { $("page").innerHTML=Cap.unready(); return; }
    const play=entries.includes(id);
    $("breadcrumb").innerHTML=`<a href="#jeux">Mini-jeux</a> ${play?icon("right")+"<strong>"+names[id]+"</strong>":""}`;
    if (!play) {catalogue();return;}
    // Au moins un échange réussi, une erreur et un mouvement par partie de radio.
    const extra = Recall.mix(scenarios.slice(6))[0];
    const exchanges = Recall.mix([0,2,4].map(i=>scenarios[i+rand(0,1)]).concat([extra]));
    round={id,turn:0,score:0,answered:false,exchanges};
    show();
  }
  return {render,names,descriptions};
})();
