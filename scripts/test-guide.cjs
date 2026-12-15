/* Vérifie le support du formateur sans connexion ni données réelles. */
const {chromium} = require("playwright-core");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const {pathToFileURL} = require("node:url");

async function scenario(browser, file) {
  const page = await browser.newPage({viewport:{width:1366,height:850},offline:true,acceptDownloads:true});
  page.setDefaultTimeout(8000);
  const errors = [];
  page.on("pageerror", e => errors.push(e.message));
  page.on("request", r => { if (/^https?:/.test(r.url())) errors.push(r.url()); });
  await page.goto(pathToFileURL(path.resolve(file)).href);
  assert.equal(await page.locator("article section").count(),8);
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
  await page.setViewportSize({width:360,height:800});
  for (const id of ["#openGuide","#openGrid"]) {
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
