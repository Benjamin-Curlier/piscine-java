/* Consultation locale. Les recherches ne sont ni stockées ni envoyées au serveur. */
"use strict";
const Lexique = (() => {
  // Étape, intitulé, mots de recherche, explication, exemple à lire.
  const entries = [
    [1,"Variable","affecter valeur déclaration nom","Un nom permet de retrouver une valeur. Après ces deux lignes, duree vaut 20. Que liriez-vous si la deuxième ligne disparaissait ?","int duree = 15;\nduree = 20;"],
    [1,"Nombre entier · int","type numérique integer","Le type précise les valeurs possibles. Un int contient un entier. Sans guillemets, + additionne ces deux nombres.","int places = 2 + 3;  // 5"],
    [1,"Texte · String","chaîne caractères guillemets concaténation","Les guillemets délimitent du texte. Avec une chaîne, + assemble les morceaux dans leur ordre d’apparition.",'String code = "A" + 3;  // A3'],
    [1,"Afficher · println","imprimer console sortie System out","Chaque println affiche sa valeur puis passe à la ligne. Comparez les deux lignes, avec et sans guillemets.",'int eau = 6;\nSystem.out.println("eau");\nSystem.out.println(eau);'],
    [1,"Entrée · Scanner","clavier lecture saisir stdin input","Le programme attend une saisie. Dans Essai libre, écrivez une valeur par ligne dans l’ordre des lectures.","String nom = clavier.nextLine();"],
    [1,"Compiler","compilation compilateur javac erreur","Java vérifie le code avant de l’exécuter. Le premier message cite souvent un fichier et un numéro de ligne. Regardez aussi la ligne précédente.","Balise.java:6  →  ouvrez Balise.java à la ligne 6."],
    [1,"Programme · main","début lancer exécuter démarrer","Java commence ici dans les premiers programmes. Cherchez la première instruction entre les accolades.","public static void main(String[] args) {\n    System.out.println(1);\n}"],
    [1,"Commentaire · TODO","consigne remplacer","Java ignore tout ce qui suit // sur la ligne. TODO signale un travail à faire. Écrivez le code sur une ligne à part.","// TODO Afficher la réserve\nSystem.out.println(reserve);"],
    [2,"Condition · if","sinon else booleen boolean vrai faux true false","Le bloc entre accolades s’exécute si la condition est vraie. Essayez mentalement 3 puis 4 pour la réserve.","if (reserve > 3) {\n    avancer();\n}"],
    [2,"Boucle · while","répétition tant que sortie infinie","La condition est relue avant chaque tour. Avec 2 au départ, on entre deux fois puis i vaut 0.","int i = 2;\nwhile (i > 0) {\n    i--;\n}"],
    [2,"Boucle · for","itération compteur incrémentation","Lisez dans cet ordre le départ, la condition, le corps et la mise à jour. Ici la sortie contient 0, 1 puis 2.","for (int i = 0; i < 3; i++) {\n    System.out.println(i);\n}"],
    [2,"Comparer · == et equals","égalité test affectation","Pour deux entiers, == vérifie l’égalité. Un seul = affecte la valeur. Pour comparer le contenu de deux textes, utilisez equals.",'boolean vide = places == 0;\nboolean port = "Port".equals(nom);'],
    [3,"Méthode · return","fonction paramètre argument résultat renvoyer void","Une méthode rassemble des instructions sous un nom. L’argument 4 donne sa valeur au paramètre n. return renvoie 8 à l’appelant.","int doubleDe(int n) { return 2 * n; }\n// doubleDe(4) donne 8"],
    [3,"Test · JUnit","assertion expected actual obtenu attendu échec","Un test compare un exemple à une attente. Dans assertEquals, l’attendu vient avant le résultat calculé. Cherchez la première différence.","assertEquals(8, doubleDe(4));"],
    [3,"Cas limite","borne vide zéro frontière","Prenez la valeur exacte où la règle change puis ses voisines. Un seul symbole peut déplacer cette frontière.","durée < 15  →  essayez 14, 15, 16"],
    [3,"null","nullpointerexception absence référence","Une variable d’objet peut ne désigner aucun objet. Un appel comme titre.length() échoue alors. Testez aussi le texte vide séparément.",'String titre = null;\nString vide = "";'],
    [4,"Classe et objet","instance constructeur new champ attribut","La classe décrit un type. new crée une instance avec ses propres valeurs. Deux objets peuvent porter le même titre.",'Livre premier = new Livre("Mer");\nLivre second = new Livre("Mer");'],
    [4,"Données · record","accesseur immuable","Un record décrit un ensemble de données. Java fournit un constructeur et des méthodes qui portent le nom des composants.",'record Quai(int numero) {}\n// new Quai(7).numero() vaut 7'],
    [4,"Énumération · enum","état statut","Une énumération limite les choix à des valeurs nommées. Le compilateur signale une valeur inconnue.","enum Etat { LIBRE, OCCUPE }\n// Etat.LIBRE est un des deux choix."],
    [4,"Interface","contrat implements implémentation","Une interface décrit les opérations attendues. Plusieurs classes peuvent les réaliser de manières différentes.","interface Registre {\n    int taille();\n}"],
    [5,"Liste · List","collection tableau ArrayList ajouter add","Une liste conserve l’ordre et peut contenir plusieurs fois une valeur. Une ArrayList permet d’ajouter des éléments.",'List<String> ports = new ArrayList<>();\nports.add("Nord");'],
    [5,"Indice et identifiant","index position numéro id get","L’indice est une position qui démarre à zéro. L’identifiant d’une tâche reste le même quand sa position change.","List.of(7, 2).get(0)  →  7"],
    [5,"Dictionnaire · Map","clé valeur HashMap put","Une clé permet de retrouver une valeur. Avec la même clé, put remplace la valeur précédente.",'Map<Integer, String> noms = new HashMap<>();\nnoms.put(7, "Est");'],
    [5,"Ensemble · Set","doublon HashSet unique","Un ensemble garde chaque valeur une seule fois. Sur un ensemble vide, le premier ajout de 7 réussit, le second renvoie false.","Set<Integer> vus = new HashSet<>();\nvus.add(7);\nvus.add(7);"],
    [6,"Fichier CSV","ligne virgule séparateur colonne UTF8","Dans cet atelier, une ligne représente une tâche. Une virgule sépare deux champs. Lisez le numéro, le titre puis le statut.","7,Embarquer,A_FAIRE"],
    [6,"Exception","try catch throw erreur IOException","Une opération peut échouer. Le bloc catch prend en charge le cas prévu. Une lecture impossible doit être signalée avant de tenter une sauvegarde.",'try {\n    lireFichier();\n} catch (IOException erreur) {\n    System.out.println("Lecture impossible");\n}'],
    [6,"Chemin · Path","dossier données relatif répertoire","Un chemin relatif part du dossier où le programme s’exécute. Dans le menu, donnees est dans le dossier du projet.",'Path.of("donnees", "taches.csv")'],
    [6,"Rendu · Git","historique commit diff submit version","Un rendu de groupe enregistre une version locale. Dans le terminal de la Piscine, vérifiez les fichiers modifiés et consultez les versions passées.","git status\ngit log"],
    [7,"Requête · SQL","table base SELECT WHERE ORDER BY","Une table contient des lignes et des colonnes. SELECT choisit les colonnes, WHERE filtre les lignes et ORDER BY règle l’ordre.","SELECT titre FROM taches\nWHERE id > 3 ORDER BY id"],
    [7,"Paramètre · JDBC","java preparedstatement point interrogation setInt injection","JDBC relie le code Java à la base. Dans une requête préparée, chaque ? reçoit une valeur. La numérotation commence à 1.","// WHERE id = ?\nrequete.setInt(1, 7);"],
    [7,"Résultat · ResultSet","curseur next executeQuery executeUpdate","Après une lecture SQL, next avance sur une ligne et indique si elle existe. Une modification avec executeUpdate renvoie un nombre de lignes.",'while (lignes.next()) {\n    System.out.println(lignes.getString("titre"));\n}'],
    [7,"Clé primaire","primary key unicité doublons","Elle permet d’identifier une seule ligne dans la table. Deux tâches peuvent partager un titre et garder des numéros distincts.","id BIGINT PRIMARY KEY"],
    [8,"API et requête HTTP","client serveur ressource route adresse url endpoint","Le client adresse une demande à un serveur. Le contrat de l’API indique quelles demandes sont possibles et quelles réponses attendre.","GET /taches/7  →  lire la tâche 7"],
    [8,"Verbe · GET, POST, PATCH","méthode HTTP modifier créer lire","Dans cette API, GET lit, POST crée et PATCH modifie une partie d’une tâche. Le chemin indique la ressource concernée.","GET /taches\nPOST /taches\nPATCH /taches/7"],
    [8,"Statuts 200, 201, 400, 404","HTTP erreur succès réponse absent introuvable","200 signale une réussite. 201 confirme une création. Dans cette API, 400 signale une saisie invalide et 404 une ressource absente.","GET /taches/999  →  404 si le numéro manque"],
    [8,"Objet JSON","corps body format texte clé valeur","Le navigateur et le serveur échangent des données sous forme de texte. Dans un objet JSON, les noms sont entre guillemets.",'{"titre":"Lire","id":7}'],
    [8,"Spring Boot et contrôleur","annotation mapping REST RestController GetMapping service framework","Spring Boot lance ici l’application web. Le contrôleur reçoit la demande et appelle le service qui applique la règle métier.",'@GetMapping("/bonjour")\nString saluer() { return "Bonjour"; }'],
    [8,"Test web · MockMvc","requête simulée mvc perform","MockMvc permet de tester une requête et sa réponse dans Spring sans ouvrir un port. Le projet final ouvre, lui, un serveur local.",'mvc.perform(get("/taches"))\n   .andExpect(status().isOk());'],
    [9,"Persistance · H2","redémarrage conserver disque sauvegarde mémoire","Une base H2 peut vivre en mémoire ou sur disque. L’atelier 9 utilise le disque. Vérifiez la persistance en fermant puis en relançant le serveur.","Créer → arrêter → relancer → relire le même numéro"],
    [9,"Entité · JPA","hibernate entity identifiant base table mapping","Une entité Java représente ici une ligne en base. JPA associe ses champs aux colonnes. L’identifiant indique quelle ligne relire.","@Id\nprivate Long id;"],
    [9,"Dépôt · Repository","requête dérivée spring data filtre","Le dépôt regroupe les opérations de lecture et d’écriture. Spring Data peut construire une requête à partir du nom de la méthode.","findByNomOrderByPrixDesc  →  filtrer par nom puis trier par prix décroissant"],
    [9,"Transaction","transactional enregistrer commit annuler rollback","Une transaction réunit des changements à valider ensemble. Relisez dans une nouvelle requête pour vérifier que la modification a été enregistrée.","Terminer la tâche 7 → relire la tâche 7"],
    [9,"Idempotence","idempotent doublon répétition même effet","Rejouer une opération idempotente conserve le même effet sur les données. Un deuxième appel pour terminer une tâche déjà faite ne crée rien.","FAITE → terminer → FAITE"]
  ];
  const words = text => text.toLowerCase().normalize("NFD").replace(/\p{M}/gu,"").match(/[a-z0-9]+|==/g) || [];
  const indexed = entries.map(([,title,aliases])=>words(title+" "+aliases));

  function render(panel, step) {
    panel.innerHTML = `<div class="glossary"><label>Rechercher un mot
      <input type="search" maxlength="60" placeholder="Variable, boucle, 404…" autocomplete="off" spellcheck="false"></label>
      <p class="terms-count" role="status"></p><div class="terms"></div></div>`;
    const search=panel.querySelector("input"), list=panel.querySelector(".terms");
    const count=panel.querySelector(".terms-count");
    const update=()=>{
      const query=words(search.value);
      const results=entries.filter(([n],i)=>query.length
        ? query.every(part=>indexed[i].some(word=>word.startsWith(part))) : n===step);
      count.textContent=!results.length ? "Aucun mot trouvé. Essayez un seul terme ou effacez la recherche." :
        !query.length ? "Étape "+step+" · "+entries.length+" notions disponibles dans la recherche" :
        results.length+" résultat"+(results.length>1?"s":"");
      list.innerHTML=results.map(([,title,,description,example])=>`<details class="term">
        <summary>${html(title)}</summary><p>${html(description)}</p><pre><code>${html(example)}</code></pre>
        </details>`).join("");
      if(results.length===1) list.firstElementChild.open=true;
    };
    search.oninput=update;
    update();
    search.focus({preventScroll:true});
  }
  return {render};
})();
