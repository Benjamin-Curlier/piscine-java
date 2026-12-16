/* node scripts/test-plateau.cjs adresse-ou-fichier essai|java|memoire|persistant [reprise] */
const {chromium} = require("playwright-core");
const {pathToFileURL} = require("node:url");
const assert = require("node:assert/strict");
const [source, mode, reprise] = process.argv.slice(2);
const url = /^https?:/.test(source) ? source : pathToFileURL(source).href;
const trajet = "OONNNNEEEESSSSOO";

async function test(page) {
  const errors = [];
  page.on("pageerror", e => errors.push(e.message));
  page.on("request", r => {
    if (r.url().startsWith("http") && !r.url().startsWith("http://127.0.0.1:")) errors.push(r.url());
  });
  page.setDefaultTimeout(7500);
  await page.goto(url);
  const title = () => page.locator("#title").textContent();
  const power = () => page.locator("#power").textContent();
  const click = q => page.locator(q).click();
  async function move(cap, keyboard=false) {
    await page.locator("[data-dir=N]:enabled").waitFor();
    if (keyboard) await page.keyboard.press("Arrow"+({N:"Up",S:"Down",E:"Right",O:"Left"})[cap]);
    else await click("[data-dir="+cap+"]");
    await page.waitForFunction(() => !document.querySelector("#rules").disabled &&
      !document.querySelector("[data-dir=N]").disabled);
  }
  async function play(caps) {
    for (const [i,cap] of [...caps].entries()) await move(cap,i%2===0);
  }
  async function journal() {
    const press = async status => {
      await page.locator("#log button").first().click();
      await page.locator("#exchange").waitFor();
      assert.equal(await page.locator("#status").textContent(),"Réponse de Spring Boot · "+status);
    };
    const close = async () => {
      await page.keyboard.press("Escape");
      await page.locator("#exchange").waitFor({state:"hidden"});
    };
    const sent = () => page.waitForRequest(r=>r.method()==="PATCH");
    const received = async () => JSON.parse(await page.locator("#received").textContent());
    await page.fill("#pseudo","Opale");
    await click('#players [type="submit"]');
    await page.locator("#helm").waitFor();
    await click("#journal summary");
    await press(201);
    assert.match(await page.locator("#received").textContent(),/Location: \/api\/parties\/\d+/);
    await close();
    const [first] = await Promise.all([sent(),move("N")]);
    await press(200);
    assert.deepEqual(JSON.parse(await page.locator("#sent").textContent()),{cap:"N",energie:20});
    const after = await received();
    assert.equal(after.position,17);
    assert.equal(after.energie,19);
    await page.keyboard.press("ArrowRight");
    assert.equal(await power(),"19 / 20");
    const [second] = await Promise.all([sent(),click("#duplicate")]);
    assert.equal(second.url(),first.url());
    assert.equal(second.postData(),first.postData());
    await page.locator("#status").getByText(/409/).waitFor();
    assert.ok(await page.locator("#duplicate").isHidden());
    await close();
    await click("#refresh");
    await page.locator("#signal").getByText(/confirmé/).waitFor();
    await press(200);
    assert.match(await page.locator("#exchangeTitle").innerText(),/^GET /);
    assert.deepEqual(await received(),after);
    await close();
    await move("N");
    await move("E");
    assert.equal(await power(),"18 / 20");
    await press(422);
    await page.setViewportSize({width:360,height:800});
    assert.ok(await page.locator("#exchange").evaluate(d=>d.scrollWidth<=d.clientWidth));
    await close();
    await page.setViewportSize({width:1366,height:768});
    await click("#journal summary");
    await click("#retry");
    await page.locator("#pseudo").waitFor();
    console.log("Journal HTTP vérifié. Création, déplacement, doublon 409, relecture et récif 422.");
  }
  const spring = ["memoire","persistant"].includes(mode);
  const stage = Number(new URL(url).searchParams.get("mission"));
  if (spring) {
    if (!reprise) await journal();
    await page.fill("#pseudo","Nacre");
    if (reprise) {
      await click("#resume");
      await click("#saved button");
      await page.locator("#helm").waitFor();
      assert.equal(await power(),"16 / 20");
      assert.equal(await page.locator(".tower.on").count(),1);
    } else await click('#players [type="submit"]');
  }
  await page.locator("#helm").waitFor();
  if (stage) {
    assert.equal(await page.locator("#boatName").innerText(),"Éclair");
    assert.match(await page.locator("#chapter").textContent(),new RegExp("Mission "+stage+" "));
  }
  await click("#rules");
  await page.keyboard.press("ArrowUp");
  assert.equal(await power(),reprise?"16 / 20":"20 / 20");
  await page.keyboard.press("Escape");
  if (!reprise) {
    await move("S");
    assert.equal(await power(),"20 / 20");
    assert.match(await page.locator("#signal").textContent(),/bloqué/);
  }
  if (mode==="persistant" && !reprise) {
    await play(trajet.slice(0,4));
    assert.equal(await power(),"16 / 20");
    assert.equal(await page.locator(".tower.on").count(),1);
  } else {
    await play(reprise ? trajet.slice(4) : trajet);
    assert.equal(await title(),"Mission accomplie");
    assert.match(await page.locator("#result").textContent(),/120 points/);
    assert.equal(await page.locator(".tower.on").count(),3);
    assert.equal(await page.locator("#orders .perfect").count(),1);
    assert.equal(await page.locator("#caps").textContent(),reprise ? trajet.slice(4) : "luciole trajet "+trajet);
    if(reprise) assert.match(await page.locator("#replayHelp").textContent(),/reprise/);
    if (spring) {
      await click("#showRank");
      assert.equal(await page.locator("#log button").count(),8);
      await page.getByText("Nacre · 120 points",{exact:true}).waitFor();
      assert.match(await page.locator("#log").textContent(),/PATCH .+ → 200/);
    } else if (mode==="java" && stage>=5) {
      await click("#compare");
      await page.locator("#standings").waitFor();
      const results = await page.locator("#rankLocal li").allTextContents();
      assert.deepEqual(results,["Nova · 120 points","Lise · 110 points","Noa · 100 points"]);
      if(stage===6) {
        assert.match(await page.locator("#csvLocal").textContent(),/pseudo,points\nNova,120/);
        await page.reload();
        await page.locator("#helm").waitFor();
        await click("#compare");
        await page.locator("#standings").waitFor();
        assert.deepEqual(await page.locator("#rankLocal li").allTextContents(),results);
      }
      if(stage===7) assert.match(await page.locator("#summary").innerText(),/5 victoires retenues sur 7 lignes/);
    } else if (mode==="essai") {
      await page.setViewportSize({width:360,height:800});
      await click("#again");
      assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth));
      await play("NS".repeat(10));
      assert.equal(await title(),"En panne en mer");
      await click("#again");
      await play("NSNS"+trajet);
      assert.equal(await title(),"Mission accomplie");
      assert.equal(await power(),"0 / 20");
      assert.match(await page.locator("#result").textContent(),/100 points/);
      assert.equal(await page.locator("#orders .perfect").count(),1,"Le record de la première route est conservé");
      for (const route of ["OONEEEEOONNNSSSS","NNNNOOSSSEEEEOOS","NNNNEESSSOOOOEES",
                           "NEEOOOONNNEESSSS","NEEOONNNOOSSSEES"]) {
        await click("#again");
        assert.ok(await page.locator("#notebook").isHidden());
        for (const c of route) await move(c,true);
        assert.match(await page.locator("#result").textContent(),/120 points/);
      }
      assert.equal(await page.locator("#orders .perfect").count(),6);
      assert.match(await page.locator("#nextOrder").textContent(),/Six routes à 120 points/);
      assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth));
    }
  }
  assert.deepEqual(errors,[]);
  console.log("Plateau vérifié",mode,stage||"",reprise?"avec reprise":"");
}

(async () => {
  const browser = await chromium.launch({headless:true,channel:process.env.PISCINE_BROWSER || undefined});
  try {
    const page = await browser.newPage({offline:url.startsWith("file:"),reducedMotion:"reduce",viewport:{width:1366,height:768}});
    await test(page);
  } finally {await browser.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
