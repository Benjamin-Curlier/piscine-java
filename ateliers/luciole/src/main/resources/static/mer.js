/* Le même plateau s’utilise en découverte, avec le code compilé puis avec Spring Boot. */
(() => {
  "use strict";
  const $ = id => document.getElementById(id);
  const mode = new URLSearchParams(location.search).get("mode");
  const demo = mode === "essai" || location.protocol === "file:" || document.body.hasAttribute("data-demo");
  const java = !demo && mode === "java";
  const stage = java ? Number(new URLSearchParams(location.search).get("mission")) || 4 : 0;
  const keyInUrl = takeKey();
  const works = ["","Nom et énergie","Déplacements","Phares","Traversée","Records","Fichier CSV","Requête SQL"];
  const live = !demo && !java;
  const beacons = {15:"A",2:"B",19:"C"};
  const arrows = {ArrowUp:"N",ArrowDown:"S",ArrowLeft:"O",ArrowRight:"E"};
  const orders = ["ABC","ACB","BAC","BCA","CAB","CBA"];
  const routes = new Map();
  const xx = i => 50 + (i % 5) * 100;
  const yy = i => 50 + Math.floor(i / 5) * 100;
  let game, path = "", stops = [], busy = false, log = [], record = 0, sound, enabled = false;

  function lighthouse(id, position, angle) {
    return `<g id="phare-${id}" class="tower" transform="translate(${xx(position)} ${yy(position)})">
      <g transform="translate(0 -14)">
        <path class="beam" d="M0 0L135 -33L135 33Z" fill="url(#beam)" transform="rotate(${angle})"/>
        <circle class="aura" r="73" fill="url(#ray)"/>
      </g>
      <ellipse cx="-2" cy="21" rx="38" ry="15" fill="#6de5df" opacity=".23"/>
      <ellipse cx="-2" cy="21" rx="31" ry="11" fill="none" stroke="#90d5d9" stroke-dasharray="14 5" opacity=".7"/>
      <path d="M-30 20 -15 5 5 2 24 11 28 20 9 29 -15 28Z" fill="#243f55"/>
      <path d="M-29 17 -16 6 -1 4 22 9 25 15 9 23 -15 22Z" fill="#4a8d87"/>
      <path d="M-29 17 -16 6 -1 4 21 9 17 12 -9 11Z" fill="#82c5a5"/>
      <path d="M-8 -10H7L12 17Q0 21 -12 17Z" fill="#f3e7d0"/>
      <path d="M0 -10H7L12 17L0 19Z" fill="#ccafa1"/>
      <path d="M-9 -5H8L9 2Q0 5 -10 2Z" fill="#f47550"/>
      <path d="M-3 18V11Q0 7 3 11V18" fill="#20354b"/>
      <path class="window" d="M-7 -20H7V-11H-7Z" stroke="#304758" stroke-width="2" fill="#628b9c"/>
      <path d="M-11 -10H11" stroke="#24354c" stroke-width="4" stroke-linecap="round"/>
      <path d="M-10 -21 0 -29 10 -21Z" fill="#f17451"/><path d="M0 -29v-5" stroke="#d7ddc9" stroke-width="2"/>
      <g transform="translate(26 -25)">
        <circle class="plate" r="13" fill="#102c44" stroke="#86c8ca" stroke-width="1.5"/>
        <text class="letter" text-anchor="middle" y="5" font-size="15" font-weight="700" fill="#fbffff">${id}</text>
      </g>
    </g>`;
  }

  function buildMap() {
    const waves = Array.from({length:85}, (_,i) => {
      const x = (i * 97 + (i % 3) * 21) % 493;
      const y = (i * 53 + (i % 7) * 7) % 497;
      return `<path transform="translate(${x} ${y}) scale(${.45+(i%5)/6})" d="M0 1q4-3 8 0t8 0" opacity="${.09+(i%4)*.06}"/>`;
    }).join("");
    const reefs = [11,13].map(pos => `<g transform="translate(${xx(pos)} ${yy(pos)})">
      <ellipse cx="0" cy="10" rx="37" ry="15" fill="#122d46"/>
      <ellipse cx="0" cy="11" rx="39" ry="15" fill="none" stroke="#96d5d9" opacity=".6" stroke-dasharray="23 5 17"/>
      <path d="M-32 10 -23 -9 -12 -13 -3 -5 5 -24 13 -27 25 -15 31 8 14 17 -19 16Z" fill="#294461"/>
      <path d="M-32 10 -23 -9 -12 -13 -8 3 -14 11ZM-2 3 5 -24 13 -27 16 -8 9 7Z" fill="#8299af"/>
      <path d="M13 -27 25 -15 31 8 17 5 16 -8ZM-12 -13 -3 -5 -8 5Z" fill="#4d6481"/>
      <path d="M-5 12 1 4 8 2 13 12 7 17Z" fill="#648296"/>
      <path d="M-26 16q15 7 26 5m8-1 16-3" stroke="#bbede5" fill="none" stroke-width="2"/>
    </g>`).join("");
    $("map").innerHTML = `<defs>
      <linearGradient id="tide" x1="0" y1="0" x2=".95" y2="1">
        <stop stop-color="#155b70"/><stop offset=".52" stop-color="#123956"/><stop offset="1" stop-color="#19556b"/>
      </linearGradient>
      <radialGradient id="shallow"><stop stop-color="#28b2b4" stop-opacity=".65"/><stop offset="1" stop-color="#42d4bd" stop-opacity="0"/></radialGradient>
      <radialGradient id="ray"><stop stop-color="#fffcc2" stop-opacity=".96"/><stop offset=".29" stop-color="#ffc74d" stop-opacity=".32"/><stop offset="1" stop-color="#ffcf6a" stop-opacity="0"/></radialGradient>
      <linearGradient id="beam"><stop stop-color="#fff6a1" stop-opacity=".6"/><stop offset="1" stop-color="#f8e077" stop-opacity="0"/></linearGradient>
      <pattern id="grid" width="100" height="100" patternUnits="userSpaceOnUse">
        <path d="M100 0H0V100" fill="none" stroke="#a3e6e5" stroke-opacity=".35" stroke-width="2"/>
        <circle cx="50" cy="50" r="2" fill="#acdfeb" opacity=".3"/>
      </pattern>
    </defs>
    <rect width="500" height="500" fill="url(#tide)"/>
    <path d="M0 0H310C110 70 245 184 0 235Z" fill="#25868b" opacity=".14"/>
    <path d="M0 500H500V309C251 371 310 255 0 431Z" fill="#409cb0" opacity=".15"/>
    <g fill="url(#shallow)"><circle cx="250" cy="50" r="109"/><circle cx="16" cy="335" r="130"/><circle cx="455" cy="340" r="112"/><circle cx="250" cy="475" r="119"/></g>
    <g stroke="#c1fbf2" stroke-width="1.5" stroke-linecap="round" fill="none">${waves}</g>
    <g stroke="#91dadd" stroke-width="1" fill="none" opacity=".18">
      <path d="M-15 272Q106 230 180 130T335 -15M-15 266Q102 221 175 125T331 -15"/>
      <path d="M140 510Q189 359 344 341T514 130M149 510Q196 365 345 349T521 132"/>
      <circle cx="248" cy="245" r="220" stroke-dasharray="4 10"/>
    </g>
    <rect width="500" height="500" fill="url(#grid)"/>
    <g id="gridNums" fill="#bddde4" font-size="10" font-family="monospace" opacity=".72">${Array.from({length:25},(_,i) =>
      `<text x="${xx(i)-42}" y="${yy(i)-34}">${i}</text>`).join("")}</g>
    <g transform="translate(250 450)">
      <path d="M-69 53Q-59 35 -31 36T0 33 32 32 66 40L77 54Z" fill="#67c1a8"/>
      <path d="M-64 53Q-56 39 -33 40T0 37 31 37 61 43L68 54Z" fill="#477d76"/>
      <path d="M-34 40V18H34V40M-38 17H38" stroke="#2b3844" stroke-width="8" fill="none"/>
      <path d="M-34 39V15H34V39M-37 13H37" stroke="#cb9259" stroke-width="7" fill="none"/>
      <path d="M-37 22h6m-6 8h6M31 22h6m-6 8h6" stroke="#ffe0a2" stroke-width="2"/>
      <text fill="#dcfff7" text-anchor="middle" font-weight="700" font-size="12" letter-spacing="2" y="34">PORT</text>
      <path d="M-34 10V-13h16l-5 5 5 5h-16Z" fill="#8ef0c8" stroke="#b3ffe9"/>
    </g>
    <polyline id="trail" fill="none" stroke="#fff1bc" stroke-width="3"/>
    ${reefs}${lighthouse("A",15,-21)}${lighthouse("B",2,58)}${lighthouse("C",19,199)}
    <g id="ship">
      <ellipse cy="9" rx="27" ry="11" fill="#102940" opacity=".64"/>
      <ellipse cy="7" rx="31" ry="16" fill="none" stroke="#fff7c0" stroke-dasharray="6 4" opacity=".8"/>
      <g class="swell">
        <path d="M-24 0H25L15 12H-13Z" stroke="#663d26" stroke-width="1.6" fill="#f28a36"/>
        <path d="M-22 1H22" stroke="#ffdf90" stroke-width="3"/>
        <path d="M-2 -34V0" stroke="#473c39" stroke-width="3"/>
        <path d="M-4 -28 -21 -4 -4 -3Z" fill="#fff5c8"/>
        <path d="M0 -30Q15 -23 20 -5L0 -3Z" fill="#ffc047"/>
        <path d="M0 -19Q9 -16 15 -13" stroke="#ffe9ad" stroke-width="4" fill="none"/>
        <path d="M-3 -36H12L-3 -30Z" fill="#fc7c4c"/>
      </g>
    </g>`;
  }

  function signal(message, kind = "") {
    $("signal").textContent = message;
    $("signal").className = "message " + kind;
  }

  function play(notes) {
    if (!enabled || !sound) return;
    notes.forEach((hz,i) => {
      const osc = sound.createOscillator(), gain = sound.createGain(), start = sound.currentTime + i * .12;
      osc.type = "sine"; osc.frequency.value = hz;
      gain.gain.setValueAtTime(.0001, start);
      gain.gain.exponentialRampToValueAtTime(.075,start+.015);
      gain.gain.exponentialRampToValueAtTime(.0001,start+.39);
      osc.connect(gain); gain.connect(sound.destination);
      osc.start(start); osc.stop(start+.4);
    });
  }

  const initial = () => ({pseudo:"",bateau:"Brise",position:22,energie:20,phares:"",finie:false,gagnee:false,points:0});

  // Les trois premières missions remplacent les règles de découverte une par une.
  function preview(cap) {
    const pos = game.position;
    if ((cap === "O" && pos%5 === 0) || (cap === "E" && pos%5 === 4)) return game;
    const dest = pos + ({N:-5,S:5,E:1,O:-1})[cap];
    if (dest < 0 || dest > 24 || dest === 11 || dest === 13) return game;
    return completeMove(dest);
  }

  function completeMove(dest, lights) {
    if (dest===game.position) return game;
    const next = {...game,position:dest,energie:game.energie-1};
    const beacon = beacons[dest];
    if (lights!==undefined) next.phares=lights;
    else if (beacon && !next.phares.includes(beacon)) next.phares += beacon;
    next.gagnee = dest === 22 && next.phares.length === 3;
    next.finie = next.gagnee || next.energie === 0;
    next.points = next.gagnee ? 100 + 5 * next.energie : 0;
    return next;
  }

  // Clé de session de la console graphique : ?cle=… ou celle que l’interface a rangée pour ce port.
  // Le serveur Spring du jeu n’en reçoit jamais.
  function takeKey() {
    const params = new URLSearchParams(location.search);
    const value = params.get("cle");
    if (!value) return null;
    try {
      localStorage.setItem("piscine-cle", value);
      params.delete("cle");
      const rest = params.toString();
      history.replaceState(history.state, "", location.pathname + (rest ? "?" + rest : "") + location.hash);
    } catch { /* Stockage refusé : la clé reste dans l’adresse. */ }
    return value;
  }

  function sessionKey() {
    try { return localStorage.getItem("piscine-cle") || keyInUrl; } catch { return keyInUrl; }
  }

  async function terminal(cmd) {
    const key = sessionKey();
    const result = await fetch("/api/terminal",{method:"POST",
      headers:key ? {"Content-Type":"application/json","X-Piscine-Cle":key} : {"Content-Type":"application/json"},
      body:JSON.stringify({cmd})});
    if (!result.ok) {
      const text = await result.text();
      throw new Error(result.status === 403 && text.startsWith("Clé de session") ? text
        : "Rouvrez le plateau depuis votre projet.");
    }
    const value = await result.json();
    if (value.exitCode) throw new Error(value.output);
    return value.output;
  }

  async function local(route) {
    if (stage===1 && route) return preview(route.at(-1));
    const output = await terminal("luciole pont "+stage+" "+route);
    const [line,bateau] = output.split(/\r?\n/);
    const [position,energie,phares,gagnee,finie,points] = line.split("|");
    if (!/^\d+$/.test(position) || Number(position)>24 || !/^\d+$/.test(energie) || !/^[ABC]*$/.test(phares) ||
        (stage>=4 && !/^\d+$/.test(points)) || !bateau) throw new Error("État inattendu. Relancez les tests de la mission "+stage+".");
    if (stage<4) {
      if (!route) return {...initial(),bateau,energie:Number(energie)};
      return completeMove(Number(position),stage===3 ? phares : undefined);
    }
    return {position:Number(position),energie:Number(energie),phares,gagnee:gagnee==="true",
      finie:finie==="true",points:Number(points),bateau};
  }

  // Le journal conserve les huit derniers échanges de cet onglet uniquement.
  function remember(path, method, body, response, raw) {
    const status = response.status;
    const address = method+" /api/"+path;
    const entry = {path,method,body,status,address,raw,location:response.headers.get("Location")};
    log.unshift(entry);
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = address+" → "+status;
    button.classList.toggle("refused",!response.ok);
    button.onclick = () => { if (!busy) inspect(entry); };
    $("log").prepend(button);
    $("log").scrollTop = 0;
    if (log.length > 8) {
      log.pop();
      $("log").lastElementChild.remove();
    }
    $("logHelp").textContent = "Ouvrez une ligne pour comparer la requête et la réponse. La plus récente est en haut.";
  }

  function explanation(entry) {
    if (entry.status===201) return "Spring Boot a créé la partie. L’en-tête Location indique où la relire avec GET.";
    if (entry.status===200) return entry.method==="PATCH"
      ? "Le navigateur a envoyé un cap et l’énergie avant le coup. Repérez la nouvelle position et l’énergie restante dans la réponse."
      : "GET lit les données du serveur. Aucune unité d’énergie n’est dépensée.";
    return {
      400:"Le serveur ne reconnaît pas les valeurs reçues. Comparez les champs de la demande à ceux du contrôleur.",
      404:"Ce numéro ne correspond à aucune partie sur ce serveur.",
      409:"L’énergie envoyée ne correspond plus à la partie ou la traversée est finie. Le serveur a refusé le coup. Fermez puis cliquez sur « Relire ma partie » pour vérifier.",
      422:"Le cap est reconnu mais le bord ou un récif bloque le bateau. La position et l’énergie restent identiques."
    }[entry.status] || "Comparez le statut au résultat que vous attendiez.";
  }

  function inspect(entry) {
    $("exchangeTitle").textContent = entry.address;
    $("analysis").textContent = explanation(entry);
    $("sent").textContent = entry.body ? JSON.stringify(entry.body,null,2) : "Pas de corps de requête.";
    $("status").textContent = "Réponse de Spring Boot · "+entry.status;
    $("status").classList.toggle("refused",entry.status>=400);
    let response = entry.raw || "Pas de corps de réponse.";
    if (entry.raw) {
      try { response = JSON.stringify(JSON.parse(entry.raw),null,2); }
      catch { /* Une réponse non JSON se lit telle quelle. */ }
    }
    $("received").textContent = (entry.location ? "Location: "+entry.location+"\n\n" : "") + response;
    const canRepeat = entry===log[0] && game && !game.finie && entry.method==="PATCH" &&
      entry.path==="parties/"+game.id && entry.status===200 && entry.body.energie===game.energie+1;
    $("experiment").hidden = !canRepeat;
    $("duplicate").onclick = canRepeat ? () => repeatMove(entry) : null;
    if (!$("exchange").open) $("exchange").showModal();
    $("exchange").scrollTop = 0;
  }

  function repeatMove(entry) {
    if (busy || entry!==log[0]) return;
    once(async () => {
      $("duplicate").disabled = true;
      try {
        // Reproduire le même corps JSON. Une nouvelle pression sur une flèche
        // utiliserait déjà l’énergie mise à jour par le premier appel.
        const actual = await rest(entry.path,entry.method,entry.body);
        begin(actual,"Le serveur a accepté le doublon. Vérifiez le contrôle de l’énergie.");
      } catch (error) {
        if (!error.status) {
          $("analysis").textContent = "Échange interrompu. Vérifiez votre serveur avant de réessayer.";
          return;
        }
      } finally {
        $("duplicate").disabled = false;
      }
      if ($("exchange").open) {
        inspect(log[0]);
        $("exchange").querySelector("form button").focus();
      }
    });
  }

  async function rest(path, method="GET", body) {
    const r = await fetch("/api/" + path,{method,headers:{"Content-Type":"application/json"},
      cache:"no-store",body:body ? JSON.stringify(body) : undefined});
    const raw = await r.text();
    remember(path,method,body,r,raw);
    if (!r.ok) {
      const message = {
        400:"Vérifiez votre pseudo ou la saisie envoyée au serveur.",
        404:"Partie introuvable. Vérifiez le serveur et le numéro.",
        409:"La partie a changé dans un autre onglet. Relisez son état.",
        422:"Mouvement bloqué par le bord ou un récif. L’énergie est intacte."
      }[r.status] || "Le serveur ne peut pas traiter ce coup. Consultez le journal HTTP.";
      const error = new Error(message);
      error.status = r.status;
      throw error;
    }
    return JSON.parse(raw);
  }

  const compte = (n, mot) => n + " " + mot + (n > 1 ? "s" : "");

  function showRoutes() {
    if (game?.gagnee && orders.includes(game.phares)) {
      routes.set(game.phares,Math.max(game.points,routes.get(game.phares) || 0));
    }
    if (!routes.size) return;
    $("routes").hidden = false;
    $("collected").textContent = routes.size+" / 6 dans cet onglet";
    $("orders").replaceChildren();
    for (const order of orders) {
      const score = routes.get(order);
      const item = document.createElement("li");
      item.textContent = order;
      item.className = score===120 ? "perfect" : score ? "won" : "";
      const note = document.createElement("small");
      note.textContent = score ? score+" pts" : "À faire";
      item.append(note);
      $("orders").append(item);
    }
    const target = orders.find(o=>!routes.has(o)) || orders.find(o=>routes.get(o)<120);
    $("nextOrder").textContent = !target ? "Six routes à 120 points. Pouvez-vous expliquer pourquoi seize pas suffisent ?"
      : (routes.has(target) ? "Essayez 120 points dans l’ordre " : "Défi facultatif · Rallumez les phares dans l’ordre ")+
          [...target].join(" → ")+".";
  }

  function journal(value) {
    $("notebook").hidden = !path;
    if (!path) {
      $("notebook").open = false;
      return;
    }
    const partial = path.length !== 20-value.energie;
    const order = [...value.phares].join(" → ");
    $("routeDescription").textContent = (partial ? "Depuis la reprise" : "Depuis le port")+
      " · "+compte(path.length,"déplacement")+" · "+(order ? "Phares "+order : "Aucun phare allumé");
    $("caps").textContent = (partial ? "" : "luciole trajet ")+path;
    $("replayHelp").textContent = partial ?
      "Seuls les caps joués après la reprise figurent ici. L’ordre des phares tient compte de toute la partie." :
      "Après la mission 4, saisissez cette commande dans le terminal de Piscine Java. Les caps refusés ne font pas partie du trajet.";
  }

  function draw() {
    const value = game || initial();
    const {position,energie,phares,finie,gagnee} = value;
    $("ship").style.transform = `translate(${xx(position)}px,${yy(position)}px)`;
    $("trail").setAttribute("points", stops.map(i => xx(i) + "," + yy(i)).join(" "));
    $("position").textContent = "Case " + position;
    $("boatName").textContent = value.bateau + (value.pseudo ? " · " + value.pseudo : "");
    $("power").textContent = energie + " / 20";
    $("gauge").classList.toggle("low",energie <= 5);
    $("gauge").innerHTML = Array.from({length:20},(_,i) => `<i class="${i<energie?"full":""}"></i>`).join("");
    $("lights").innerHTML = ["A","B","C"].map(id => {
      const on = phares.includes(id);
      $("phare-"+id).classList.toggle("on",on);
      return `<span class="${on?"lit":""}" aria-label="Phare ${id} ${on?"allumé":"éteint"}"><i>${id}</i>${on?"Allumé":"Éteint"}</span>`;
    }).join("");
    $("players").hidden = !live || !!game;
    $("kit").hidden = !game;
    $("helm").hidden = !game || finie;
    $("refresh").hidden = !game;
    $("end").hidden = !game || !finie;
    $("chapter").textContent = java ? "Mission "+stage+" · "+works[stage]
      : (demo?"Découverte":"Spring Boot") + " · " + (game ? "Carte 01":"Au port");
    $("title").textContent = finie ? (gagnee ? "Mission accomplie" : "En panne en mer")
      : phares.length === 3 ? "Cap sur le port" : "Rallumez les trois phares";
    $("goal").textContent = finie ? (gagnee ? "Les trois lumières veillent sur l’archipel." : "Votre prochain trajet peut être plus court.")
      : phares.length === 3 ? "Revenez en case 22. Votre énergie restante compte pour le score."
      : "Passez par A, B et C dans l’ordre de votre choix. Revenez au port avant la panne.";
    if (finie) {
      $("result").textContent = gagnee ? value.points + " points · " + (20-energie) + " déplacements"
        : compte(phares.length,"phare") + " sur 3 · Essayez de suivre un bord de la carte.";
      if (value.points > record) {
        record = value.points;
        $("record").textContent = "Record de cette session · " + record + " points";
      }
    }
    if (java && stage>=5) prepareRace(gagnee);
    journal(value);
    showRoutes();
  }

  function prepareRace(won) {
    $("regatta").hidden = false;
    $("standings").hidden = true;
    $("compare").hidden = false;
    $("compare").textContent = stage===6 && won ? "Inscrire ma victoire dans le CSV" :
      stage===7 ? "Lancer ma requête SQL" : "Comparer les records";
    $("regattaInfo").textContent = {
      5:"Vous êtes Nova. Lise a 110 points, Noa et Nova ont 100. "+(won
        ? "Prévoyez votre place avec cette victoire." : "Observez le classement, puis essayez de battre votre record."),
      6:won ? "Gardez ce score sous le pseudo Nova, puis retrouvez-le à la prochaine partie."
        : "Comparez le carnet des victoires de Nova aux trois scores de départ. Le fichier est conservé sur ce poste.",
      7:"Votre base d’essai contient les trois scores de départ, le carnet CSV et deux parties sans victoire. "+
        (won?"Votre victoire est aussi incluse. ":"")+"Quels pilotes resteront après la sélection ?"
    }[stage];
  }

  $("compare").onclick = ()=>once(async()=>{
    const route = game?.gagnee ? path : "";
    const output = await terminal("luciole regate "+stage+" "+route);
    const [raw,csv] = output.replace(/\r/g,"").split("\n---\n");
    const [total,...rows] = raw.trim().split("\n");
    $("summary").textContent = stage===7 ?
      "SQL · "+total+" victoires retenues sur "+(Number(total)+2)+" lignes" :
      total+" victoires · "+compte(rows.length,"pilote");
    $("rankLocal").replaceChildren();
    for (const row of rows) {
      const [name,score] = row.split(",");
      const item = document.createElement("li");
      item.textContent = name+" · "+score+" points";
      $("rankLocal").append(item);
    }
    $("standings").hidden = false;
    $("compare").hidden = true;
    $("fileData").hidden = stage!==6;
    $("csvLocal").textContent = csv || "";
    $("standings").scrollIntoView({block:"nearest"});
  });

  async function once(action) {
    if (busy) return;
    busy = true;
    const buttons = document.querySelectorAll("main button, main input");
    for (const button of buttons) button.disabled = true;
    try {
      await action();
    } catch (e) {
      signal(e instanceof TypeError ? "Connexion indisponible. Vérifiez que le serveur est toujours ouvert." : e.message, "warn");
    } finally {
      busy = false;
      for (const button of buttons) button.disabled = false;
    }
  }

  function begin(value, message) {
    game = value; path = ""; stops = [game?.position ?? 22];
    $("saved").replaceChildren();
    $("rank").hidden = true;
    draw();
    signal(message);
    if (game) play([392,523]);
  }

  function restart() {
    once(async () => {
      if (live) {
        begin(null, mode==="memoire"
          ? "Choisissez un pseudo fictif. La partie reste en mémoire jusqu’à l’arrêt du serveur."
          : "Reprenez une partie avec le même pseudo ou commencez-en une autre.");
        $("pseudo").focus();
      } else {
        begin(java ? await local("") : initial(),"À vous. Essayez l’ouest ou l’est pour longer la côte.");
      }
    });
  }

  async function move(cap) {
    if (!game || game.finie || busy) return;
    await once(async () => {
      let next;
      try {
        next = demo ? preview(cap) : java ? await local(path + cap)
          : await rest("parties/"+game.id, "PATCH", {cap,energie:game.energie});
      } catch (error) {
        if (error.status !== 409) throw error;
        begin(await rest("parties/"+game.id), "Partie actualisée depuis le serveur. Vérifiez votre position.");
        return;
      }
      if (next.position === game.position) {
        signal("Mouvement bloqué par le bord ou un récif. L’énergie est intacte.","warn");
        play([196]); return;
      }
      const lit = next.phares.length > game.phares.length;
      path += cap; stops.push(next.position); game = next;
      draw();
      if (game.finie) {
        signal(game.gagnee ? "Arrivée au port. Il reste " + compte(game.energie,"unité") + "." : "La réserve est vide.",
          game.gagnee?"good":"warn");
        play(game.gagnee?[392,494,587,784]:[330,262,196]);
      } else if (lit) {
        signal("Phare " + game.phares.at(-1) + " allumé. " + (game.phares.length === 3
          ? "Rentrez au port." : (3-game.phares.length)+" à rejoindre."),"good");
        play([523,659,784]);
      } else {
        signal("Case " + game.position + " · " + compte(game.energie,"unité") + " · " + compte(game.phares.length,"phare") + " sur 3.");
        play([280]);
      }
    });
  }

  function pseudo() {
    const name = $("pseudo").value.trim();
    if (name.length > 16 || !/^[\p{L}0-9][\p{L}0-9_-]{1,15}$/u.test(name)) throw new Error("Choisissez de 2 à 16 lettres ou chiffres. Les tirets sont permis après le premier caractère.");
    return name;
  }

  $("players").onsubmit = event => {
    event.preventDefault();
    once(async () => begin(await rest("parties","POST",{pseudo:pseudo()}),"Votre bateau est au port. Choisissez un premier cap."));
  };
  $("resume").onclick = () => once(async () => {
    $("saved").replaceChildren();
    const matches = await rest("parties?pseudo=" + encodeURIComponent(pseudo()));
    signal(matches.length ? "Choisissez votre départ à reprendre." : "Aucune partie en cours pour ce pseudo.");
    for (const match of matches) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.textContent = "Partie " + match.id + " · case " + match.position + " · énergie " + match.energie;
      btn.onclick = () => once(async () => begin(await rest("parties/"+match.id),"Traversée reprise sur la case enregistrée."));
      $("saved").append(btn);
    }
  });
  $("pseudo").oninput = () => $("saved").replaceChildren();
  $("refresh").onclick = () => once(async () => {
    if (!game) return;
    const actual = await rest("parties/"+game.id);
    if (actual.energie!==game.energie || actual.position!==game.position) {
      begin(actual,"La partie avait changé. Votre bateau est à jour.");
    } else {
      signal("État confirmé par le serveur · case "+actual.position+" · énergie "+actual.energie+".","good");
    }
  });
  $("showRank").onclick = () => once(async () => {
    if (!$("rank").hidden) { $("rank").hidden = true; return; }
    const scores = await rest("classement");
    $("rank").replaceChildren();
    for (const entry of scores) {
      const item = document.createElement("li");
      item.textContent = entry.pseudo + " · " + entry.points + " points";
      $("rank").append(item);
    }
    if (!scores.length) $("rank").textContent = "La première victoire ouvrira le classement.";
    $("rank").hidden = false;
  });
  $("sound").onclick = async () => {
    try {
      sound ||= new AudioContext();
      await sound.resume();
      enabled = !enabled;
      $("sound").textContent = enabled ? "Son actif" : "Son coupé";
      $("sound").setAttribute("aria-pressed",String(enabled));
      if (enabled) play([440,660]);
    } catch { signal("Le son est indisponible dans ce navigateur."); }
  };
  for (const btn of document.querySelectorAll("[data-dir]")) btn.onclick = () => move(btn.dataset.dir);
  window.addEventListener("keydown", e => {
    if (e.target.tagName === "INPUT" || $("manual").open || $("exchange").open ||
        !game || game.finie || e.altKey || e.ctrlKey || e.metaKey) return;
    if (Object.hasOwn(arrows,e.key)) {
      e.preventDefault();
      if (!e.repeat) move(arrows[e.key]);
    }
  });
  $("rules").onclick = () => $("manual").showModal();
  $("retry").onclick = $("again").onclick = restart;
  $("mode").textContent = demo ? "Découverte" : java ? "Votre Java" : "Serveur Spring Boot";
  $("manualMode").textContent = demo ? "Mode découverte. Vous pouvez jouer sans écrire de code. Votre prochaine mission sera de créer votre version en Java."
    : java && stage<4 ? ["","Votre Java fournit le nom du bateau et sa réserve. Le plateau simule la navigation.",
      "Votre Java décide aussi des déplacements. Le plateau gère les phares et la fin de partie.",
      "Votre Java décide des déplacements et des phares à rallumer. Le plateau gère la réserve et la fin de partie."][stage]
    : java ? "Chaque déplacement est recalculé par votre projet Java compilé. Pour appliquer un changement, relancez les tests depuis la fiche."
    : "Le serveur reçoit vos coups et calcule le score. Les parties de la huitième mission restent en mémoire. La neuvième mission utilise un fichier local.";
  $("live").hidden = !live;
  $("resumeRow").hidden = mode === "memoire";
  $("retry").textContent = live ? "Changer de partie" : "Repartir du port";
  buildMap();
  draw();
  restart();
})();
