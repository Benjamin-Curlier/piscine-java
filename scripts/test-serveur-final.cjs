/* Démonstration du projet sur un espace de test neuf créé par test-image.py. */
const {chromium} = require("playwright-core");
const assert = require("node:assert/strict");
const path = require("node:path");

async function scenario(browser, address, workspace) {
  assert.match(address,/^http:\/\/127\.0\.0\.1:\d+\/\?cle=[\w-]{32,128}$/);
  const url = address.slice(0, address.indexOf("?"));
  const headers = {"X-Piscine-Cle": new URL(address).searchParams.get("cle")};
  const page = await browser.newPage({viewport:{width:1366,height:840}});
  const errors = [];
  const state = async () => (await page.request.get(url + "api/state", {headers})).json();
  const before = await state();
  assert.equal(path.resolve(before.repoRoot),path.resolve(workspace));
  assert.equal(before.serverRunning,false);
  page.on("pageerror", e => errors.push(e.message));
  await page.goto(address + "#fiche/projet-final");
  const start = page.locator('[data-run="atelier final demarrer"]');
  const stop = page.locator('[data-run="atelier arreter"]');
  const link = page.locator("#server-tools a");
  await start.waitFor();
  const expected = {aFaire:0,faites:1,total:1};
  for (const restart of [false,true]) {
    await start.click();
    try {
      await page.waitForFunction(()=>document.querySelector("#server-tools a") ||
        document.querySelector("#feedback.error"),null,{timeout:150000});
      assert.equal((await state()).activeLesson,"projet-final",await page.innerText("#feedback-text"));
      assert.equal(await link.getAttribute("href"),"http://127.0.0.1:8080/?projet=final");
      const [client] = await Promise.all([page.waitForEvent("popup"),link.click()]);
      client.on("pageerror", e => errors.push(e.message));
      await client.waitForSelector("#exemple");
      assert.equal(await client.inputValue("#chemin"),"/taches/bilan");
      const send = async (choice, code) => {
        if(choice) await client.selectOption("#exemple",{label:choice});
        const [response] = await Promise.all([
          client.waitForResponse(r=>new URL(r.url()).pathname.startsWith("/taches")),
          client.click('button[type="submit"]')
        ]);
        assert.equal(response.status(),code);
        await client.waitForFunction(()=>!document.querySelector('button[type="submit"]').disabled);
        assert.match(await client.innerText("#statut"),new RegExp("HTTP "+code));
        return JSON.parse(await client.innerText("#resultat"));
      };
      assert.deepEqual(await send(null,200),restart?expected:{aFaire:0,faites:0,total:0});
      if(!restart) {
        const task=await send("Création",201);
        assert.equal(task.statut,"A_FAIRE");
        assert.deepEqual(await send("Bilan du port · projet final",200),{aFaire:1,faites:0,total:1});
        const changed=await send("Changement de statut",200);
        assert.equal(changed.id,task.id);
        assert.equal(changed.statut,"FAITE");
        assert.deepEqual(await send("Bilan du port · projet final",200),expected);
      }
      await client.close();
    } finally {
      if((await state()).activeLesson==="projet-final") {
        await stop.click();
        await start.waitFor();
      }
    }
  }
  assert.equal((await state()).serverRunning,false);
  assert.deepEqual(errors,[]);
  console.log("Serveur du projet final vérifié. Création, modification, bilan et reprise dans le client HTTP.");
}

(async()=>{
  const browser=await chromium.launch({channel:process.env.PISCINE_BROWSER || undefined});
  try { await scenario(browser,process.argv[2],process.argv[3]); }
  finally {await browser.close();}
})().catch(err=>{console.error(err);process.exitCode=1;});
