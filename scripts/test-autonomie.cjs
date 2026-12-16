/* Test sur un profil jetable du paquet installé. Ne jamais viser un espace réel. */
const {chromium} = require("playwright-core");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");

async function scenario(browser, address, workspace, phase) {
  assert.match(address,/^http:\/\/127\.0\.0\.1:\d+\/\?cle=[\w-]{32,128}$/);
  const url = address.slice(0, address.indexOf("?"));
  const headers = {"X-Piscine-Cle": new URL(address).searchParams.get("cle")};
  let first = true;
  const page = await browser.newPage({viewport:{width:1366,height:840}});
  page.setDefaultTimeout(45000);
  const errors = [];
  page.on("pageerror", e => errors.push(e.message));
  page.on("request", r => {
    if (r.url().startsWith("http") && new URL(r.url()).hostname!=="127.0.0.1") errors.push("Requête externe");
  });
  const call = async endpoint => (await page.request.get(url + "api/" + endpoint, {headers})).json();
  assert.equal(path.resolve((await call("state")).repoRoot), path.resolve(workspace));
  const go = async (hash,selector) => {
    // La première ouverture transmet la clé. Les suivantes changent seulement l’ancre.
    await page.goto((first ? address : url)+"#"+hash);
    first = false;
    await page.locator(selector).first().waitFor();
    await page.waitForFunction(()=>document.querySelector("#page")?.getAttribute("aria-busy")==="false");
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth <= window.innerWidth));
  };
  const submit = async (answer,expected) => {
    await page.fill("#guess",answer);
    await page.press("#guess","Enter");
    await page.waitForSelector("#another-drill");
    assert.equal(await page.locator("#solo-reply").getAttribute("class"),expected?"right-answer":"new-idea");
  };
  const run = async expected => {
    await page.click(".savebar .primary");
    await page.waitForFunction(text=>document.querySelector("#feedback-text").textContent.includes(text)
      && !document.querySelector(".savebar .primary").disabled,expected);
  };

  if (phase==="debut") {
    await go("autonomie/1","#solo-mode");
    assert.equal(await page.locator(".solo-path a").count(),9);
    assert.equal(await page.inputValue("#solo-mode"),"solo");
    await page.click("#step-words summary");
    await page.waitForSelector("#step-words input");
    assert.equal(await page.locator("#step-words .term").count(),8);
    await page.fill("#step-words input","entite");
    assert.match(await page.innerText("#step-words .term"),/JPA/);
    await page.click("#step-words summary");
    await page.selectOption("#solo-mode","accompagne");
    await page.locator("#toast").filter({hasText:"accompagné"}).waitFor();
    await page.reload();
    await page.waitForSelector("#solo-mode");
    assert.equal(await page.inputValue("#solo-mode"),"accompagne");
    await go("parcours/1",".banner");
    assert.equal(await page.locator(".solo-ribbon").count(),0);
    await go("autonomie/1","#solo-mode");
    await page.selectOption("#solo-mode","solo");
    await page.locator("#toast").filter({hasText:"autonomie"}).waitFor();
    await go("fiche/epreuve-1","#source");
    const source = page.locator("#source");
    const start = await source.inputValue();
    assert.match(start,/reserve = 10;/);
    await page.click('[data-tab="solution"]');
    assert.match(await page.innerText("#doc"), /premier essai/);
    await source.fill(start.replace("10;","10"));
    await run("Compilation interrompue");
    assert.doesNotMatch(await page.innerText("#feedback-text"),/pj-examen-|[A-Z]:\\Users\\/);
    await page.click("#solo-feedback button");
    await page.waitForSelector("#locate-error");
    assert.match(await page.innerText("#advice"), /point-virgule/);
    await page.click('[data-choice="0"]');
    assert.match(await page.innerText(".rescue-result"),/Essayez une autre/);
    await page.click('[data-choice="1"]');
    assert.match(await page.innerText(".rescue-result"),/Bien vu/);
    await page.click("#locate-error");
    assert.match(await source.evaluate(el=>el.value.slice(el.selectionStart,el.selectionEnd)),/int reserve = 10/);
    await source.fill(start);
    await run("0/2");
    assert.match(await page.innerText("#solo-feedback"),/autrement/);
    await page.click('[data-tab="solution"]');
    await page.click("#reveal");
    await page.locator("#doc").getByText("Distinguer une valeur et un calcul").waitFor();
    const draft=start.replace('"Port"','"Aube"').replace("= 10;","= 20;").replace("println(reserve)","println(reserve - 3)");
    await source.fill(draft);
    await page.click('[data-tab="coach"]');
    await page.click('[data-help="words"]');
    await page.fill(".glossary input","404");
    assert.match(await page.innerText(".term[open]"),/ressource absente/);
    await page.fill(".glossary input","termeinexistant");
    assert.match(await page.innerText(".terms-count"),/Aucun mot/);
    assert.equal(await source.inputValue(),draft);
    await page.click('[data-help="retry"]');
    await submit("8",false);
    assert.match(await page.innerText("#solo-reply"),/12 moins 3/);
    await page.click("#another-drill");
    await submit("nom",true);
    await page.click("#another-drill");
    await submit("20",true);
    await page.click("#return-code");
    assert.equal(await source.inputValue(),draft);
    await run("2/2");
    await page.waitForSelector(".grade-ribbon.is-ok");
    await source.fill(draft+"\n// Nouvelle variante");
    await page.click("#save");
    await page.locator("#grade-status").filter({hasText:"à revérifier"}).waitFor();
    await source.fill(draft);
    await page.click("#save");
    await page.waitForSelector(".grade-ribbon.is-ok");
    const after=await call("autonomie");
    assert.equal(after.stages[0].practice.best,2);
    assert.equal(after.grades["epreuve-1"].changed,false);
    assert.equal(after.grades["epreuve-1"].failures,0);
    assert.equal(after.grades["epreuve-1"].attempts,3);
    console.log("Guide vérifié. Modes, erreur de compilation, dépannage, entraînement et brouillon conservé.");
  } else {
    await go("autonomie/bilan","#solo-print");
    assert.equal(await page.locator(".grade-line[href]").count(),9);
    assert.equal(await page.locator(".solo-projects .is-ok").count(),2);
    const [download]=await Promise.all([page.waitForEvent("download"),page.click("#solo-text")]);
    const file=fs.readFileSync(await download.path(),"utf8");
    assert.match(file,/Projet Spring Boot · Réussi/);
    const progress = await call("progress");
    const complete = progress.ateliers.every(lab => lab.done) && progress.modules.every(module =>
      module.sousGroupes.every(group => group.exos.every(ex => ex.status === "done")));
    if (complete) {
      assert.match(file, /Parcours terminé · 9\/9 étapes/);
      assert.equal(await page.locator("a.grade-line.is-ok").count(), 9);
    } else {
      assert.match(file, /Parcours en cours/);
    }
    assert.doesNotMatch(file,/Users\\|\.java:|class [A-Z]|\/home\/|piscine\/autonomie/);
    await page.emulateMedia({media:"print"});
    assert.equal(await page.isVisible("#rail"),false);
    await page.emulateMedia({media:"screen"});
    await page.setViewportSize({width:360,height:800});
    await go("autonomie/9",".solo-hero");
    await page.click("#step-words summary");
    await page.fill("#step-words input","transaction");
    await page.waitForSelector("#step-words .term[open]");
    assert.ok(await page.evaluate(()=>document.documentElement.scrollWidth <= window.innerWidth));
    await go("entrainement/7","#guess");
    await go("fiche/projet-final",'[data-run="atelier final"]');
    await go("autonomie/bilan","a.grade-line");
    await go("rapports",".solo-results");
    console.log("Bilan, projets, téléchargement, impression et largeur mobile vérifiés.");
  }
  assert.deepEqual(errors,[]);
}

(async()=>{
  const browser=await chromium.launch({channel:process.env.PISCINE_BROWSER || undefined});
  try { await scenario(browser,process.argv[2],process.argv[3],process.argv[4]); }
  finally {await browser.close();}
})().catch(err=>{console.error(err);process.exitCode=1;});
