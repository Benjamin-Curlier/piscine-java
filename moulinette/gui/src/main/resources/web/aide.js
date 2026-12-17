/* Diagnostic partagé par Lumi et les exercices de dépannage. Aucune saisie ni sortie de programme n’est enregistrée ici. */
"use strict";
const Rescue = (() => {
  // La première règle reconnue donne le conseil de Lumi et, si elle en a un, l’essai de dépannage.
  // Un message concret prime sur le thème du chapitre. javac écrit en anglais (le JDK ne fournit
  // aucune traduction française) ; les autres motifs reprennent les messages de la moulinette et des tests.
  const rules = [
    // Note de la moulinette (ReferenceTests.updateNote) placée avant les erreurs de javac aux enquête 1, défi 1
    // et épreuve 1 : la première erreur est dans le test fourni, mais la correction se fait dans le fichier du stagiaire.
    {pattern:/lit et modifie lui-même/i,
      advice:"Le test fourni lit et modifie lui-même ces variables : ne le modifiez pas. Dans votre fichier, déclarez-les en haut de la classe, au-dessus de main, avec static, sans final ni private, comme l’indique le message, puis supprimez la déclaration restée dans main."},
    {pattern:/';' expected/i,
      advice:"Il manque probablement un point-virgule. Regardez la fin de la ligne signalée et celle juste avant.",
      quiz:["Quelle ligne compile ?", ["int eau = 6", "int eau = 6;", "int eau = 6:"], 1,
        "L’affectation se termine par un point-virgule. Revenez à votre ligne et comparez le dernier caractère."]},
    {pattern:/unclosed string/i,
      advice:"Retrouvez le guillemet qui commence le texte et vérifiez que le deuxième est sur la même ligne.",
      quiz:["Quelle écriture ferme le texte et l’instruction ?", ['String cap = "Est";','String cap = "Est;', 'String cap = Est";'], 0,
        "Deux guillemets encadrent Est. Le point-virgule vient après le deuxième."]},
    {pattern:/reached end of file|illegal start/i,
      advice:"Associez chaque accolade ouvrante à sa fermeture. Vérifiez aussi l’instruction précédente.",
      quiz:["Une classe contient une méthode. Combien d’accolades fermantes après sa dernière instruction, sans autre bloc ouvert ?",
        ["Une", "Trois", "Deux"], 2, "Fermez d’abord la méthode, puis la classe. L’indentation permet de repérer les deux blocs."]},
    {pattern:/cannot find symbol/i,
      advice:"Comparez le nom signalé et sa déclaration, y compris les majuscules. Vérifiez ensuite où la variable existe.",
      quiz:["Vous avez déclaré int niveauEau = 9; Quelle expression utilise cette variable ?",
        ["NiveauEau + 1", "niveauEau + 1", "niveau_eau + 1"], 1,
        "Java distingue les majuscules. Recopiez le nom exact, puis vérifiez que la déclaration est visible à cet endroit."]},
    {pattern:/incompatible types|cannot be converted/i,
      advice:"Identifiez le type attendu à gauche ou après return. Quel est le type réel de la valeur fournie ?",
      quiz:["Quelle ligne range un nombre dans une variable entière ?", ['int jour = "3";', "int jour = 3;", "int jour = 3.5;"], 1,
        "3 est un entier. Les guillemets formeraient un texte et le point donnerait ici un nombre de type double."]},
    // Les ateliers nomment l’exception (« a échoué : NoSuchElementException — … »). Seul Scanner écrit
    // « No line found » ; celle d’un Optional vide (« No value present ») ne vient pas d’une saisie.
    {pattern:/InputMismatch|type de la saisie|manque une saisie|NoSuchElementException(?::| —) No line found/i,
      advice:"Écrivez les réponses dans l’ordre des lectures. Une lecture d’entier attend des chiffres. Ajoutez une ligne par réponse.",
      quiz:["Le programme lit d’abord un prénom, puis un entier. Que faut-il saisir ?", ["17 puis Ana","Ana uniquement","Ana puis 17"], 2,
        "Saisissez Ana sur une ligne puis 17 sur la suivante. Vérifiez le nombre et l’ordre des lectures."]},
    // Sans message, l’exception vient d’un Scanner arrivé au bout de la saisie (nextInt, next) ou d’une liste vide
    // (getFirst, getLast, next d’un itérateur), comme à l’atelier 3 : le conseil couvre les deux.
    {pattern:/NoSuchElementException(?!(?::| —) )/,
      advice:"Si votre code lit au clavier, il manque une réponse : écrivez une ligne par lecture, dans l’ordre des lectures. Sinon, votre code lit une liste vide : vérifiez isEmpty() avant getFirst() ou getLast(), et hasNext() avant next()."},
    // Arrêt de Java pendant les tests (FailureText.stopped, avec ou sans Maven). La ligne « OutOfMemoryError: … »
    // qui le précise contient « Error: » : sans cette règle, le conseil de compilation serait donné.
    {pattern:/arrêtés avant leur verdict/i,
      advice:"Votre code a arrêté Java avant la fin des tests. Cherchez System.exit dans vos fichiers : une méthode testée renvoie son résultat avec return, sans arrêter le programme. Si le message cite OutOfMemoryError, cherchez une boucle qui ajoute des éléments sans jamais s’arrêter."},
    {pattern:/délai.*dépassé|ne s’est pas arrêté|timed out/i,
      advice:"Notez deux tours de boucle. La variable de la condition doit évoluer vers la sortie. Vérifiez aussi si une lecture attend encore une ligne.",
      quiz:["Avec i = 0 et while (i < 3), quelle instruction rapproche de la sortie ?", ["i++;", "i--;", "i = 0;"], 0,
        "La valeur doit atteindre 3. Suivez deux passages en notant la nouvelle valeur de i après chacun."]},
    // La moulinette écrit « une espace » seulement si le premier caractère différent est une espace.
    {pattern:/une espace/i,
      advice:"Remplacez mentalement chaque espace par un point. Comparez les caractères un à un jusqu’à la colonne indiquée.",
      quiz:["On attend « A  B » et on obtient « A B ». Quelle correction faut-il faire ?", ["Retirer un espace", "Ajouter un espace", "Ajouter une ligne"], 1,
        "Le premier texte contient deux espaces et le second un seul. Comptez à partir du premier caractère différent."]},
    // Serveur d’entraînement (PracticeServer). Ces motifs restent précis : la note « Le serveur resté ouvert… a été
    // arrêté. » précède parfois une erreur de compilation, qui doit garder son propre conseil.
    // La Piscine arrête son propre serveur avant de signaler le port : un autre programme le tient.
    {pattern:/port \d+ est déjà utilisé/i,
      advice:"Le serveur de cette Piscine n’est pas en cause. Un autre programme utilise ce port, par exemple une application lancée depuis un autre éditeur ou une deuxième Piscine Java. Fermez ce programme, ou redémarrez l’ordinateur si vous ne le trouvez pas. Relancez ensuite le serveur."},
    // Un serveur que la Piscine suit encore tourne : son arrêt suffit.
    {pattern:/Arrêtez d[’']abord/i,
      advice:"Arrêtez le serveur lancé depuis la Piscine avec son bouton ou la commande atelier arreter. Relancez ensuite une seule vérification."},
    // Windows 10 ouvre parfois le Gestionnaire des tâches sans onglets ; Windows 11 range Détails dans le menu de gauche.
    {pattern:/serveur précédent ne s[’']arrête pas/i,
      advice:"Le serveur d’une session précédente refuse de s’arrêter. Terminez le processus dont le numéro (PID) figure dans le message. Sous Windows, ouvrez le Gestionnaire des tâches avec Ctrl+Maj+Échap. Cliquez sur Plus de détails s’il apparaît, puis ouvrez Détails. Si vous n’y arrivez pas, redémarrez l’ordinateur, puis relancez le serveur."},
    {pattern:/outils Maven absents|offline mode|could not resolve|introuvable.*dossier|accès impossible au dossier/i,
      advice:"Vérifiez que le ZIP complet est extrait, que les dossiers app et runtime sont présents et que vous pouvez écrire dans Mes fichiers. Sauvegardez le dossier de travail avant de réinstaller."},
    {pattern:/test[s]? réussi[s]?.*précédent|ordre du groupe/i,
      advice:"Ouvrez le premier exercice non validé du groupe. Les rendus se valident dans l’ordre."},
    // Spring ne démarre pas (WorkshopReport) : une méthode de recherche nomme une propriété que l’entité n’a pas.
    {pattern:/No property .* found for type/,
      advice:"Le nom de votre méthode de recherche cite une propriété absente de l’entité. Comparez chaque morceau du nom avec les champs de l’entité : « Did you mean » indique le champ le plus proche."},
    {pattern:/SQLSyntaxError|JdbcSQL|SQLException/i,
      advice:"Vérifiez les noms de colonnes dans le schéma et l’ordre des paramètres. Les positions JDBC commencent à 1.",
      quiz:["Le SQL contient WHERE quai = ? AND niveau = ?. Quels sont les indices JDBC des deux valeurs ?", ["1 et 2","0 et 1","1 et 1"], 0,
        "L’ordre est celui des points d’interrogation, en commençant à 1. Contrôlez séparément les noms des colonnes."]},
    // Message du test de LivraisonTest (projet final), et non son nom : chaque échec commence par le nom du test,
    // y compris celui du bilan, qui a son propre conseil.
    {pattern:/Statut après redémarrage/i,
      advice:"Relisez DepotJpa.enregistrer dans l’atelier 9. Quel objet suivi par JPA est réellement modifié avant la fin de la transaction ?",
      quiz:["Quel contrôle prouve qu’une tâche terminée a été enregistrée ?", ["Le PATCH répond 200","Le GET après redémarrage renvoie FAITE","La console affiche un message"], 1,
        "Une réponse peut être calculée sans écriture. Modifiez l’entité suivie dans la transaction puis relisez-la avec une nouvelle requête."]},
    {pattern:/Nombre à faire|Nombre terminé|Nombre total|Bilan du port|Entier attendu pour/i,
      advice:"Tracez les identifiants sur papier. Un deuxième PATCH change le statut sans créer de tâche. Recomptez à partir de la liste relue.",
      quiz:["On crée deux tâches et termine deux fois la seconde. Quel bilan est correct ?", ["0 à faire, 2 faites","2 à faire, 1 faite","1 à faire, 1 faite"], 2,
        "Le même identifiant reste terminé. Comptez les statuts actuels de la liste relue, indépendamment du nombre de commandes."]},
    {pattern:/ligne 2 illisible|lignes.*ignor|prochain.*numéro|Boussole|scénarios réussis/i,
      advice:"Repérez le premier scénario manquant à la fin du message. Rejouez ses commandes dans scenario.txt, puis relisez le CSV.",
      quiz:["Le fichier contient les numéros 3 puis 10. Quel numéro choisir avec la règle maximum + 1 ?", ["2","4","11"], 2,
        "Le maximum lu vaut 10, même si deux tâches seulement sont présentes. Relisez le compteur du service après le chargement."]},
    {pattern:/Status expected|statut HTTP|GET \/taches|POST \/taches|PATCH \/taches/i,
      advice:"Comparez le code HTTP attendu et le code obtenu. Vérifiez le chemin de la requête, puis la réponse prévue quand la tâche est absente.",
      quiz:["Un GET cible une tâche absente. Quelle réponse est prévue par le contrat de l’atelier ?", ["404","201","400"], 0,
        "Le numéro est valide mais ne désigne aucune tâche. Vérifiez le chemin de la requête puis la traduction de l’exception en réponse HTTP."]},
    // Les tests du stagiaire réussissent, mais pas leur version fournie (WorkshopReport et EarlyCheck). Placée après
    // les règles précises : l’échec du test fourni qui suit garde son propre conseil.
    {pattern:/mais (?:un test fourni échoue|des tests fournis échouent)|Le test fourni reste exigé|Les tests fournis restent exigés/,
      advice:"Votre version du test réussit, mais celle fournie échoue : c’est votre méthode qu’il faut corriger. Relisez l’exemple du test fourni et comparez-le au résultat de votre méthode."},
    {pattern:/compilation|error:/i,
      advice:"Commencez par le premier fichier et la première ligne signalés. Une seule erreur peut provoquer tous les messages suivants."}
  ];

  const match = output => rules.find(rule => rule.pattern.test(output || ""));

  /** Conseil de Lumi pour cette sortie, ou une chaîne vide si aucune règle ne la reconnaît. */
  function advice(output) {
    return match(output)?.advice || "";
  }

  function offer(panel, output) {
    const found = match(output)?.quiz;
    if (!found) return;
    const [prompt,choices,answer,why] = found;
    const task = document.createElement("section");
    task.className = "rescue";
    task.innerHTML = `<h3>Un essai sans toucher à votre code</h3><p>${html(prompt)}</p>
      <div class="rescue-options">${choices.map((item,i)=>`<button type="button" data-choice="${i}">${html(item)}</button>`).join("")}</div>
      <p class="rescue-result" role="status"></p>`;
    const feedback = task.querySelector(".rescue-result");
    for (const button of task.querySelectorAll("button")) {
      button.onclick = () => {
        if (Number(button.dataset.choice) !== answer) {
          feedback.textContent = "Reprenez cet exemple. "+why+" Essayez une autre réponse.";
          button.disabled=true;
        } else {
          feedback.textContent = "Bien vu. "+why;
          button.classList.add("solved");
          for (const option of task.querySelectorAll("button")) option.disabled=true;
        }
      };
    }
    panel.insertBefore(task,panel.querySelector(".help-links"));
  }
  return {advice,offer};
})();
