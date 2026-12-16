/* Utilisé sur un profil temporaire par scripts/test-image.py --interface. */
const {chromium} = require("playwright-core");
const assert = require("node:assert/strict");
const path = require("node:path");

async function scenario(browser, address, workspace) {
  // L’adresse porte la clé de session : la page la range, les appels directs l’envoient en en-tête.
  const url = address.slice(0, address.indexOf("?"));
  const headers = {"X-Piscine-Cle": new URL(address).searchParams.get("cle")};
  const page = await browser.newPage({viewport:{width:1366,height:840}});
  page.setDefaultTimeout(45000);
  const errors = [];
  page.on("pageerror", e => errors.push(e.message));
  page.on("console", m => { if (m.type() === "error") errors.push(m.text()); });
  const state = await (await page.request.get(url + "api/state", {headers})).json();
  assert.equal(path.resolve(state.repoRoot), path.resolve(workspace));
  await page.goto(address);
  assert.equal(new URL(page.url()).search, "", "La clé reste dans la barre d’adresse");
  const click = selector => page.locator(selector).first().click();
  const ready = async expected => {
    await page.waitForFunction(value => document.querySelector("#feedback-text")?.textContent.includes(value)
      && !document.querySelector("[data-run]")?.disabled, expected);
  };
  await click(".banner .primary");
  await page.locator("#source").waitFor();
  assert.match(await page.locator("#source").inputValue(),/MesTaches/);
  await click('[data-tab="solution"]');
  assert.match(await page.locator("#doc").innerText(),/premier essai/);
  if (state.coursesUrl) {
    await click('[data-tab="course"]');
    const [chapter] = await Promise.all([
      page.waitForEvent("popup"), click("#doc .readings a")
    ]);
    await chapter.locator("article h1").waitFor();
    assert.match(chapter.url(), /^http:\/\/127\.0\.0\.1:\d+\/docs\//);
    await chapter.close();
  }
  await click('[data-tab="subject"]');
  await click(".savebar .primary");
  await ready("Tâche du jour");
  const source = page.locator("#source");
  const clean = await source.inputValue();
  await source.fill(clean.replace("= 15;", "= 15"));
  await click(".savebar .primary");
  await ready("MesTaches.java:4");
  assert.match(await page.locator("#feedback-text").innerText(), /\^/);
  await source.fill(clean.replace("= 15;", "= 20;").replace("Lire le premier chapitre", "Écrire mon code"));
  await page.keyboard.press("Control+s");
  await page.locator("#dirty").getByText("Enregistré").waitFor();
  await click(".savebar .primary");
  await ready("Écrire mon code");
  assert.match(await page.locator("#feedback-text").innerText(),/20/);
  await click('[data-tab="solution"]');
  await click("#reveal");
  await page.locator("#doc").getByText("Ce qui change à l’écran").waitFor();
  await click("#next-move a");
  await page.waitForFunction(() => document.querySelector("#source")?.value.includes("HelloWorld"));
  await click('[data-tab="tests"]');
  assert.match(await page.locator("#doc").innerText(),/HelloWorldTest.java/);
  await source.fill((await source.inputValue()).replace(/\/\/ TODO[^\n]+/, 'System.out.println("Hello, world!");'));
  await click(".trial summary");
  await click('[data-run="trial"]');
  await ready("Hello, world!");
  assert.match(await page.locator("#score").innerText(),/0 sur 40/);
  await click(".savebar .primary");
  await ready("✓ OK");
  assert.match(await page.locator("#score").innerText(),/1 sur 40/);
  await click('a[data-page="rapports"]');
  await page.locator("#report h1").waitFor();
  assert.match(await page.locator("#report").innerText(),/À FAIRE/);
  await click('a[data-page="catalogue"]');
  await page.locator("#search").fill("calculatrice");
  assert.equal(await page.locator("#matches .row").count(), 1);
  if (state.coursesUrl) {
    await page.goto(url + "#fiche/2.4.1");
    await click('[data-tab="course"]');
    assert.match(await page.locator("#doc").innerText(), /Récursivité/);
  }
  await page.goto(url + "#fiche/atelier-2");
  await click(".trial summary");
  await page.locator("#trial-input").fill("abc");
  await click('[data-run="trial"]');
  await ready("type de la saisie");
  await page.locator("#trial-input").fill("15");
  await page.locator("#trial-input").press("Control+Enter");
  await ready("courte");
  await page.goto(url + "#parcours/6");
  await click('a[href="#fiche/projet-2"]');
  await page.waitForFunction(() => document.querySelector("#source")?.value.includes("class Main"));
  await click('[data-tab="brief"]');
  assert.match(await page.locator("#doc").innerText(), /Variante individuelle/);
  const scenario = page.locator("#file option", {hasText:"scenario.txt"});
  await page.locator("#file").selectOption(await scenario.getAttribute("value"));
  await source.fill("ajouter\nÉcrire mon idée\nlister\nquitter\n");
  await click(".savebar .primary");
  await ready("Titre reçu : Écrire mon idée");
  await page.goto(url + "#fiche/atelier-7");
  await page.locator("#doc").getByText("schema.sql", {exact:true}).last().waitFor();
  await page.setViewportSize({width:360,height:800});
  await click("#menu");
  await click('#steps a[href="#parcours/9"]');
  await click(".banner .primary");
  await page.waitForFunction(() => document.querySelector("#source")?.value.includes("class DepotJpa"));
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  await click("#menu");
  await click('a[data-page="terminal"]');
  await page.locator("#terminal .xterm").waitFor();
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  assert.deepEqual(errors, []);
  console.log("Interface vérifiée sur ordinateur et mobile.");
}

async function client(browser) {
  const page = await browser.newPage({viewport:{width:1080,height:840}});
  await page.goto("http://127.0.0.1:8080/");
  const send = async (index, status) => {
    await page.locator("#exemple").selectOption({index});
    const [response] = await Promise.all([
      page.waitForResponse(r => r.url().startsWith("http://127.0.0.1:8080/taches")),
      page.locator("#formulaire button").click(),
    ]);
    assert.equal(response.status(), status);
    await page.locator("#formulaire button:enabled").waitFor();
    assert.match(await page.locator("#statut").innerText(), new RegExp("HTTP " + status));
    return page.locator("#resultat").innerText();
  };
  assert.match(await send(1,201), /Lire le chapitre/);
  assert.match(await page.locator("#entetes").innerText(), /Location: \/taches\/\d+/);
  // Les tests des ateliers acceptent aussi une adresse absolue : la page n’en reprend que le chemin.
  await page.route("**/taches", async route => {
    const response = await route.fetch();
    const absolute = new URL(response.headers().location, "http://127.0.0.1:8080/").href;
    await route.fulfill({response, headers:{...response.headers(), location:absolute}});
  }, {times:1});
  const created = JSON.parse(await send(1,201));
  assert.match(await page.locator("#entetes").innerText(), /Location: http:\/\/127\.0\.0\.1:8080\/taches\/\d+/);
  await page.locator("#exemple").selectOption({index:2});
  assert.equal(await page.locator("#chemin").inputValue(), "/taches/" + created.id);
  assert.match(await send(2,200), /A_FAIRE/);
  assert.match(await send(3,200), /FAITE/);
  assert.match(await send(6,200), /Lire le chapitre/);
  await send(4,400);
  await send(5,404);
  await send(7,400);
  console.log("Client HTTP vérifié depuis le navigateur.");
}

(async () => {
  const [, , url, workspace] = process.argv;
  assert.match(url, /^http:\/\/127\.0\.0\.1:\d+\/\?cle=[\w-]{32,128}$/);
  assert.match(path.basename(path.dirname(workspace)), /^pj test /);
  const browser = await chromium.launch({headless:true,channel:process.env.PISCINE_BROWSER || undefined});
  try { if (process.argv[4] === "--client") await client(browser); else await scenario(browser, url, workspace); }
  finally { await browser.close(); }
})().catch(error => { console.error(error); process.exitCode = 1; });
