/* Scénario du paquet installé. Profil temporaire isolé par test-image.py. */
const {chromium} = require("playwright-core");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const os = require("node:os");
const cards = require("../ateliers/revisions.json");
const hints = require("../ateliers/indices.json");

async function signals(page, turn) {
  const code = await page.locator(".quiz-code").textContent();
  const [a,b] = code.match(/\d+/g).map(Number);
  const message = [String(a+b), String(a)+b, "a"+b, "a"+(a+b)][turn];
  await page.locator(`[data-beam="${message}"]`).click();
  assert.equal(await page.locator(".lantern.on").getAttribute("data-beam"),message);
}

async function cargo(page) {
  const code = await page.locator(".quiz-code").textContent();
  const box = [];
  let answer;
  for (const match of code.matchAll(/file\.(addFirst|addLast|pollFirst|pollLast)\((?:"([\w]+)")?\)/g)) {
    const [,op,value] = match;
    if (op === "addFirst") box.unshift(value);
    if (op === "addLast") box.push(value);
    if (op === "pollFirst") answer = box.shift();
    if (op === "pollLast") answer = box.pop();
  }
  assert.ok(answer);
  await page.locator(`[data-crate="${answer}"]`).click();
  assert.equal(await page.locator(".dock-story div:last-child span").textContent(),box.join(" → "));
}

async function radio(page) {
  const question = await page.locator(".radio-screen strong").textContent();
  const cases = [
    [/Consulter/, "GET",200], [/inconnu\./,"GET",404], [/Créer/,"POST",201],
    [/pseudo vide/,"POST",400], [/bonne énergie/,"PATCH",200],
    [/dépassée/,"PATCH",409], [/direction inconnue/,"PATCH",400], [/récif/,"PATCH",422]
  ];
  const [,verb,status] = cases.find(([re])=>re.test(question));
  assert.ok(await page.locator("#transmit").isDisabled());
  await page.locator(`[data-verb="${verb}"]`).click();
  assert.ok(await page.locator("#transmit").isDisabled());
  await page.locator(`[data-status="${status}"]`).click();
  await page.locator("#transmit").click();
}

// Calcul du chemin à partir des cases visibles, y compris si le plateau est inversé.
function findPath(map) {
  const start = map.findIndex(c=>c.boat);
  const seen = new Set([start]);
  const queue = [[start,""]];
  for (const [pos,route] of queue) {
    if (map[pos].goal) return route;
    for (const [key,step] of Object.entries({N:-4,S:4,E:1,O:-1})) {
      if ((key==="E" && pos%4===3) || (key==="O" && pos%4===0)) continue;
      const to = pos + step;
      if (!map[to] || map[to].reef || seen.has(to)) continue;
      seen.add(to);
      queue.push([to,route+key]);
    }
  }
  throw new Error("Le bateau ne peut pas atteindre le phare.");
}

async function pilot(page, turn) {
  const map = await page.locator(".water .tile").evaluateAll(tiles=>tiles.map(el=>({
    boat:!!el.querySelector(".token"), goal:el.classList.contains("goal"), reef:el.classList.contains("reef")
  })));
  const course = findPath(map);
  const cap = key=>page.locator(`[data-cap="${key}"]`).click();
  if (turn===0) {
    await cap("S"); await page.locator("#sail").click();
    await page.locator("#route-help").getByText(/bord/).waitFor();
    await page.locator("#undo").click();
    assert.ok(await page.locator("#sail").isDisabled());
  }
  for(const segment of course.match(/(.)\1*/g)) {
    assert.ok(segment.length<=3);
    await page.locator("#repeat").selectOption(String(segment.length));
    await cap(segment[0]);
  }
  await page.locator("#sail").click();
  await page.locator(".goal .token").waitFor();
}

async function play(page, id, callback) {
  await page.locator(`.game-box[href="#jeux/${id}"]`).click();
  for(let turn=0;turn<4;turn++) {
    await page.locator("#table-jeu").waitFor();
    await callback(page,turn);
    await page.locator("#response .good").waitFor();
    assert.equal(await page.locator("#mini-points").textContent(), (turn+(id==="route"?0:1))+" / 4");
    await page.locator("#another").click();
  }
  await page.locator(".finished-set").waitFor();
  assert.match(await page.locator(".finished-set h1").textContent(), id==="route"?/^3 sur 4/:/^4 sur 4/);
  await page.locator('.finished-set a[href="#jeux"]').click();
}

async function series(page) {
  await page.locator('[data-page="revisions"]').click();
  await page.locator('a[href="#revisions/1"]').click();
  let wrong;
  const seen = new Set();
  for(let i=0;i<4;i++) {
    const prompt = await page.locator(".quiz h1").innerText();
    const card = cards.find(c=>c.prompt===prompt);
    assert.equal(card.step,1);
    seen.add(card.id);
    const choice = i===0 ? (card.answer+1)%3 : card.answer;
    if(!i) wrong = card;
    await page.locator(`[data-choice="${choice}"]`).click();
    await page.locator("#next-card").waitFor();
    assert.equal(await page.locator(".right-choice").getAttribute("data-choice"),String(card.answer));
    assert.equal(await page.locator(".mistake").count(),i?0:1);
    assert.ok((await page.locator("#quiz-explain p").textContent()).includes(card.why));
    await page.locator("#next-card").click();
  }
  assert.equal(seen.size,4);
  assert.match(await page.locator(".finished-set h1").textContent(),/^3 bonnes réponses sur 4/);
  assert.equal(await page.locator("#due-badge").innerText(),"1");
  await page.locator('.finished-set a[href="#revisions"]').click();
  await page.locator('a[href="#revisions/rappel"]').click();
  assert.equal(await page.locator(".quiz h1").textContent(),wrong.prompt);
  await page.locator(`[data-choice="${wrong.answer}"]`).click();
  await page.locator("#quiz-explain .good").waitFor();
  assert.ok(await page.locator("#due-badge").isHidden());
}

async function weekly(page) {
  await page.locator('[data-page="revisions"]').click();
  await page.locator('a[href="#revisions/semaine"]').click();
  const stages = new Set(), ids = new Set();
  for(let turn=0;turn<4;turn++) {
    const prompt = await page.locator(".quiz h1").textContent();
    const card = cards.find(c=>c.prompt===prompt);
    stages.add(card.step);
    ids.add(card.id);
    await page.locator(`[data-choice="${card.answer}"]`).click();
    await page.locator("#next-card").click();
  }
  assert.equal(ids.size,4);
  assert.ok(stages.has(9) && stages.size>=2);
  assert.match(await page.locator(".finished-set h1").innerText(),/4 bonnes réponses/);
  const direct = page.locator(".finished-set .weekly-task a");
  assert.match(await direct.getAttribute("href"),/^#fiche\/(atelier|luciole)-9$/);
  await direct.click();
  await page.locator("#source").waitFor();
}

async function clues(page) {
  await page.locator('.sea-strip .sea-name').first().click();
  await page.locator('.challenge-row[href="#fiche/luciole-1"]').click();
  await page.locator('[data-tab="solution"]').click();
  assert.match(await page.locator("#doc").innerText(),/premier essai/);
  await page.locator('[data-tab="hints"]').click();
  const rows = page.locator(".clue p");
  for(let i=0;i<3;i++) {
    assert.equal(await rows.count(),i);
    await page.locator("#more-hints").click();
    assert.equal(await rows.nth(i).textContent(),hints["luciole-1"][i]);
  }
  assert.equal(await page.locator("#more-hints").count(),0);
  await page.reload();
  await page.locator('[data-tab="hints"]').click();
  assert.equal(await rows.count(),3);
  await page.locator('[data-tab="solution"]').click();
  assert.equal(await page.locator("#reveal").count(),0);
}

async function download(page, workspace, end) {
  await page.locator('[data-page="rapports"]').click();
  await page.locator("#export-progress").waitFor();
  assert.equal(await page.locator(".cap-review .won").count(),end?9:0);
  const [file] = await Promise.all([page.waitForEvent("download"),page.locator("#export-progress").click()]);
  assert.match(file.suggestedFilename(),/^Bilan-Piscine-\d{4}-\d\d-\d\d\.json$/);
  const text = fs.readFileSync(await file.path(),"utf8");
  const parsed = JSON.parse(text);
  assert.deepEqual(Object.keys(parsed).sort(),
    ["activites","ateliers","date","exercices","format","indices","jeux","revisions","version"]);
  assert.equal(parsed.format,"piscine-java-bilan");
  assert.equal(parsed.version,1);
  assert.equal(parsed.ateliers.length,9);
  assert.deepEqual(parsed.indices,{"luciole-1":3});
  assert.equal(Object.keys(parsed.revisions).length,4);
  assert.equal(Object.keys(parsed.jeux).length,4);
  assert.equal(parsed.jeux.route.record,3);
  assert.equal(Object.keys(parsed.activites).length,end?27:0);
  if(end) assert.equal(parsed.activites["luciole-9"].essais,2);
  assert.doesNotMatch(text,/workspace|\.java|\.csv|pseudo|^import |[\\\/]/m);
  const target = path.join(path.dirname(workspace),end?"bilan-fin.json":"bilan-debut.json");
  fs.writeFileSync(target,text,{flag:"wx"});
  console.log("Bilan exporté et contrôlé.",end?"9 fanions.":"Premier essai.");
}

async function scenario(browser, address, workspace, end) {
  const url = address.slice(0, address.indexOf("?"));
  const headers = {"X-Piscine-Cle": new URL(address).searchParams.get("cle")};
  const page = await browser.newPage({viewport:{width:1366,height:768},reducedMotion:"reduce"});
  page.setDefaultTimeout(12000);
  const errors = [];
  page.on("pageerror",error=>errors.push(error.message));
  page.on("console",m=>{if(m.type()==="error") errors.push(m.text());});
  const get = async name=> (await page.request.get(url+"api/"+name,{headers})).json();
  assert.equal(fs.realpathSync.native((await get("state")).repoRoot),fs.realpathSync.native(workspace));
  const book = await get("aventure");
  assert.equal(book.cards.length,36);
  assert.equal(book.missions.length,27);
  assert.equal(Object.keys(book.hints).length,103);
  assert.ok(book.cards.every(c=>!("answer" in c) && !("why" in c)));
  await page.goto(address+"#parcours/1");
  if(!end) {
    assert.ok(Object.values(book.hints).every(v=>!v.length));
    await clues(page);
    await page.locator('[data-page="jeux"]').click();
    for(const [id,callback] of Object.entries({signaux:signals,route:pilot,cale:cargo,radio})) {
      await play(page,id,callback);
    }
    await series(page);
    await page.reload();
    await page.locator(".quiz").waitFor();
    console.log("Indices, quatre mini-jeux, séries et rappels validés.");
  } else {
    await page.locator('[data-page="escales"]').click();
    await page.locator(".voyage-steps").waitFor();
    assert.equal(await page.locator(".voyage-steps .won").count(),9);
    await page.locator('.challenge-row[href="#fiche/luciole-9"]').click();
    await page.locator('[data-run="luciole 9 demarrer"]').waitFor();
    await page.locator('[data-tab="solution"]').click();
    await page.locator("#reveal").click();
    await page.locator("#doc details summary").first().click();
    await page.locator("#doc pre").first().waitFor();
    await page.locator('[data-page="escales"]').click();
    await page.locator('.voyage-steps a[href="#escales/4"]').click();
    await page.locator('.challenge-row[href="#fiche/luciole-4"]').click();
    await page.locator('#luciole-tools a[href*="mode=java"]').waitFor();
  }
  await download(page,workspace,end);
  if(end) await weekly(page);
  await page.setViewportSize({width:360,height:720});
  for(const [view,marker] of [["escales",".sea-cover"],["jeux",".game-shelf"],["revisions",".review-list"],["rapports","#export-progress"]]) {
    await page.locator("#menu").click();
    await page.locator(`[data-page="${view}"]`).click();
    await page.locator(marker).waitFor();
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth),"Débordement sur "+view);
  }
  assert.deepEqual(errors,[]);
}

(async()=>{
  const [url,workspace,mode] = process.argv.slice(2);
  assert.match(url,/^http:\/\/127\.0\.0\.1:\d+\/\?cle=[\w-]{32,128}$/);
  // TEMP peut utiliser un nom court Windows, alors que Python transmet le chemin long.
  const relative = path.relative(fs.realpathSync.native(os.tmpdir()),fs.realpathSync.native(workspace));
  assert.ok(!path.isAbsolute(relative) && !relative.startsWith("..") && path.basename(relative)==="workspace");
  const browser = await chromium.launch({headless:true,channel:process.env.PISCINE_BROWSER || undefined});
  try { await scenario(browser,url,workspace,mode==="--fin"); }
  finally { await browser.close(); }
})().catch(err=>{console.error(err);process.exitCode=1;});
