/* Vérifie le support du formateur sans connexion ni données réelles. */
const {chromium} = require("playwright-core");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const {pathToFileURL} = require("node:url");

async function dashboard(page, currentFile, earlierFile) {
  await page.click("#openDashboard");
  await page.click("#demoBalance");
  const date = page.locator("#balanceDates");
  const metrics = page.locator("#balance .digits");
  assert.match(await date.textContent(),/Exemple fictif/);
  assert.equal(await page.locator(".stage-details").count(),9);
  assert.deepEqual(await metrics.allTextContents(),["5 / 40","2 / 9","1 / 9","1 / 9"]);
  await page.locator(".stage-details summary").nth(1).click();
  assert.match(await page.locator(".stage-info").nth(1).innerText(),/3 essais/);
  await page.locator(".coaching .to-notes").click();
  assert.ok(await page.locator(".notes").nth(1).evaluate(element=>element===document.activeElement));
  assert.equal(await page.locator("#student").inputValue(),"Test");
  await page.click("#openDashboard");
  const example = {
    format:"piscine-java-bilan",version:1,date:"2027-01-21",exercices:{"1.1.1":"ok"},
    ateliers:["ok",...Array(8).fill("vide")],activites:{"luciole-1":{essais:1,reussi:true,acquis:true,date:"2027-01-21"}},
    indices:{"luciole-1":1},revisions:{},jeux:{}
  };
  const upload = (target,record)=>page.setInputFiles(target,{
    name:"Bilan-Piscine.json",mimeType:"application/json",buffer:Buffer.from(JSON.stringify(record))
  });
  const message = page.locator("#balanceMessage");
  const current = currentFile ? JSON.parse(fs.readFileSync(currentFile)) : example;
  const previous = earlierFile ? JSON.parse(fs.readFileSync(earlierFile)) : {...example,date:"2027-01-19",activites:{}};
  await upload("#currentFile",current);
  await message.getByText("Bilan chargé.",{exact:true}).waitFor();
  assert.doesNotMatch(await date.textContent(),/Exemple fictif/);
  const currentMetrics = await metrics.allTextContents();
  if(currentFile) assert.deepEqual(currentMetrics.slice(2),["9 / 9","9 / 9"]);
  else assert.deepEqual(currentMetrics,["1 / 40","1 / 9","1 / 9","0 / 9"]);
  await upload("#earlierFile",{...previous,date:"9999-12-31"});
  await message.getByText(/plus récent/).waitFor();
  assert.equal(await page.locator(".delta").count(),0);
  await upload("#earlierFile",previous);
  await message.getByText(/Comparaison chargée/).waitFor();
  assert.match(await page.locator(".delta").nth(2).innerText(),currentFile?/^\+9 /:/^\+1 /);
  await page.click("#forgetEarlier");
  assert.equal(await page.locator(".delta").count(),0);
  for (const bad of [{version:2},{date:"2026-02-29"},{ateliers:[]},{nom:"intrus"},
    {exercices:{"<b>inconnu</b>":"ok"}},{indices:{"luciole-1":4}},{indices:{constructor:1}},
    {jeux:{signaux:{essais:1,record:4,dernier:5,date:"2027-01-11"}}},
    {activites:{"luciole-1":{essais:2,reussi:true,acquis:false,date:"2027-01-11"}}}]) {
    await page.evaluate(()=>document.querySelector("#balanceMessage").textContent="");
    await upload("#currentFile",{...current,...bad});
    await message.getByText(/Fichier incompatible/).waitFor();
    assert.deepEqual(await metrics.allTextContents(),currentMetrics);
  }
  await page.setViewportSize({width:360,height:800});
  await page.locator(".stage-details summary").first().click();
  assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
  await page.emulateMedia({media:"print"});
  assert.ok(await date.isVisible());
  assert.ok(await page.locator("#readCurrent").isHidden());
  assert.ok(await page.locator(".map-head").isVisible());
  await page.emulateMedia({media:"screen"});
  await page.click("#forgetAll");
  assert.ok(await page.locator("#balance").isHidden());
  assert.equal(await metrics.count(),0);
  await page.click("#openGrid");
  assert.equal(await page.locator(".notes").last().inputValue(),"GET /taches?statut=FAITE");
  console.log("Bilan, comparaison, rejet des fichiers invalides et conservation des notes vérifiés.");
}

async function scenario(browser, file) {
  const page = await browser.newPage({viewport:{width:1366,height:850},offline:true,acceptDownloads:true});
  page.setDefaultTimeout(8000);
  const errors = [];
  page.on("pageerror", e => errors.push(e.message));
  page.on("request", r => { if (/^https?:/.test(r.url())) errors.push(r.url()); });
  await page.goto(pathToFileURL(path.resolve(file)).href);
  assert.equal(await page.locator("article section").count(),9);
  assert.match(await page.innerText("article"),/Laisser le stagiaire avancer seul/);
  assert.match(await page.innerText("article"),/Mon guide → Mes compétences/);
  assert.equal(await page.locator("article a").count(),0);
  await page.click("#openGrid");
  assert.equal(await page.locator(".step").count(),9);
  await page.fill("#student","Test");
  await page.fill("#goal","Prévoir le résultat avant l’essai");
  await page.locator(".level").first().selectOption({label:"Avec aide"});
  await page.locator(".date").first().fill("2026-01-21");
  await page.locator(".notes").first().fill("Ligne 4 retrouvée sans indice, point-virgule avec aide.");
  await page.locator(".notes").last().fill("GET /taches?statut=FAITE");
  const [download] = await Promise.all([page.waitForEvent("download"),page.click("#save")]);
  const data = fs.readFileSync(await download.path());
  assert.equal(JSON.parse(data).entries[0].level,"Avec aide");
  await page.reload();
  await page.click("#openGrid");
  await page.setInputFiles("#file",{name:"suivi.json",mimeType:"application/json",buffer:data});
  await page.getByText("Suivi chargé.",{exact:false}).waitFor();
  assert.equal(await page.locator("#student").inputValue(),"Test");
  assert.equal(await page.locator(".date").first().inputValue(),"2026-01-21");
  assert.equal(await page.locator(".notes").last().inputValue(),"GET /taches?statut=FAITE");
  await page.setInputFiles("#file",{name:"invalide.json",mimeType:"application/json",buffer:Buffer.from("{}")});
  await page.getByText("Fichier incompatible.",{exact:false}).waitFor();
  assert.equal(await page.locator("#student").inputValue(),"Test");
  await dashboard(page,process.argv[3],process.argv[4]);
  await page.setViewportSize({width:360,height:800});
  for (const id of ["#openGuide","#openDashboard","#openGrid"]) {
    await page.click(id);
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth));
  }
  await page.emulateMedia({media:"print"});
  assert.match(await page.locator(".step .print-note").first().innerText(),/21\/01\/2026.*Avec aide/);
  assert.deepEqual(errors,[]);
  console.log("Guide vérifié hors connexion. Export, import, erreur, largeur mobile et impression.");
}

(async () => {
  const browser = await chromium.launch({headless:true,channel:process.env.PISCINE_BROWSER || undefined});
  try { await scenario(browser, process.argv[2]); }
  finally { await browser.close(); }
})().catch(err => {console.error(err);process.exitCode = 1;});
