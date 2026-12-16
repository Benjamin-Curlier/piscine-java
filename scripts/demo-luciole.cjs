/* Démonstration autonome. Le client de cours reste inchangé dans le projet Spring. */
const fs = require("node:fs");
const path = require("node:path");
const root = path.join(__dirname, "../ateliers/luciole/src/main/resources/static");
const load = name => fs.readFileSync(path.join(root,name),"utf8").replace(/\r\n/g,"\n");
const file = process.argv[2];
if (!file) throw new Error("Indiquez le fichier HTML à créer.");
const code = load("mer.js").replace(/<\/script/gi,"<\\/script");
// Chaque repère doit exister : sinon la page garderait un lien vers mer.css ou mer.js, absents du kit.
const replacements = [
  ['<link rel="stylesheet" href="mer.css">', () => "<style>\n"+load("mer.css")+"</style>"],
  ['<script defer src="mer.js"></script>', () => ""],
  ["<body>", () => "<body data-demo>"],
  ["</body>", () => "<script>\n"+code+"</script>\n</body>"],
];
let page = load("index.html");
for (const [marker,value] of replacements) {
  if (!page.includes(marker)) throw new Error("Repère absent " + marker);
  page = page.replace(marker, value);
}
fs.mkdirSync(path.dirname(path.resolve(file)),{recursive:true});
fs.writeFileSync(file,page,{encoding:"utf8",flag:"wx"});
console.log("Démonstration autonome créée dans",file);
