/* Contrôle l’accueil du kit sur disque, réseau coupé, avec les fichiers à distribuer. */
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const {fileURLToPath, pathToFileURL} = require("node:url");
const {chromium} = require("playwright-core");

async function visit(browser, file) {
  const page = await browser.newPage({offline:true});
  const errors = [];
  page.on("pageerror", e => errors.push(e.message));
  page.on("requestfailed", r => errors.push(r.url()));
  await page.goto(pathToFileURL(path.resolve(file)).href);
  assert.doesNotMatch(await page.innerText("body"), /@@\w+@@/);
  const links = await page.locator("a[href]:not([href^='#'])").evaluateAll(items => items.map(a => a.href));
  for (const link of links) assert.ok(fs.statSync(fileURLToPath(link)).isFile(), link);
  const count = await page.locator("#jump option").count();
  assert.equal(count, 18);
  const seen = new Set();
  for (let i = 0; i < count; i++) {
    await page.locator("#photo").evaluate(img => img.decode());
    const src = await page.locator("#photo").getAttribute("src");
    assert.equal(await page.locator("#zoom").getAttribute("href"), src);
    assert.equal(await page.inputValue("#jump"), String(i));
    assert.match(await page.innerText("#ask"), /\?/);
    seen.add(src);
    await page.click("#after");
  }
  assert.equal(seen.size, count);
  assert.equal(await page.inputValue("#jump"), "0");
  await page.keyboard.press("ArrowLeft");
  assert.equal(await page.inputValue("#jump"), String(count - 1));
  await page.setViewportSize({width:360,height:800});
  await page.selectOption("#jump","0");
  assert.equal(await page.locator("#photo").getAttribute("src"), "Apercu/01-Parcours.png");
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth));
  assert.deepEqual(errors, []);
  console.log("Kit vérifié hors connexion. Liens, 18 vues, questions, clavier et largeur mobile.");
}

(async () => {
  const browser = await chromium.launch({channel:process.env.PISCINE_BROWSER || undefined});
  try { await visit(browser, process.argv[2]); }
  finally { await browser.close(); }
})().catch(err => {console.error(err); process.exitCode = 1;});
