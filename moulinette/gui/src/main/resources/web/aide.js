/* Exercices de dépannage. Aucune saisie ni sortie de programme n’est enregistrée ici. */
"use strict";
const Rescue = (() => {
  // Un message concret prime sur le thème du chapitre.
  const cases = [
    [/';' expected|';' attendu|point-virgule/i,
      "Quelle ligne compile ?", ["int eau = 6", "int eau = 6;", "int eau = 6:"], 1,
      "L’affectation se termine par un point-virgule. Revenez à votre ligne et comparez le dernier caractère."],
    [/unclosed string|chaîne.*non fermée|chaîne.*non terminée/i,
      "Quelle écriture ferme le texte et l’instruction ?", ['String cap = "Est";','String cap = "Est;', 'String cap = Est";'], 0,
      "Deux guillemets encadrent Est. Le point-virgule vient après le deuxième."],
    [/reached end of file|fin du fichier|illegal start|début non conforme/i,
      "Une classe contient une méthode. Combien d’accolades fermantes après sa dernière instruction, sans autre bloc ouvert ?",
      ["Une", "Trois", "Deux"], 2, "Fermez d’abord la méthode, puis la classe. L’indentation permet de repérer les deux blocs."],
    [/cannot find symbol|symbole introuvable|symbole non trouvé/i,
      "Vous avez déclaré int niveauEau = 9; Quelle expression utilise cette variable ?",
      ["NiveauEau + 1", "niveauEau + 1", "niveau_eau + 1"], 1,
      "Java distingue les majuscules. Recopiez le nom exact, puis vérifiez que la déclaration est visible à cet endroit."],
    [/incompatible types|types incompatibles|cannot be converted/i,
      "Quelle ligne range un nombre dans une variable entière ?", ['int jour = "3";', "int jour = 3;", "int jour = 3.5;"], 1,
      "3 est un entier. Les guillemets formeraient un texte et le point donnerait ici un nombre de type double."],
    [/InputMismatch|type de la saisie|manque une saisie|NoSuchElementException/i,
      "Le programme lit d’abord un prénom, puis un entier. Que faut-il saisir ?", ["17 puis Ana","Ana uniquement","Ana puis 17"], 2,
      "Saisissez Ana sur une ligne puis 17 sur la suivante. Vérifiez le nombre et l’ordre des lectures."],
    [/délai.*dépassé|ne s’est pas arrêté|timed out/i,
      "Avec i = 0 et while (i < 3), quelle instruction rapproche de la sortie ?", ["i++;", "i--;", "i = 0;"], 0,
      "La valeur doit atteindre 3. Suivez deux passages en notant la nouvelle valeur de i après chacun."],
    [/une espace|espaces? (?:en trop|manquant)|colonne \d+/i,
      "On attend « A  B » et on obtient « A B ». Quelle correction faut-il faire ?", ["Retirer un espace", "Ajouter un espace", "Ajouter une ligne"], 1,
      "Le premier texte contient deux espaces et le second un seul. Comptez à partir du premier caractère différent."],
    [/ligne 2 illisible|lignes.*ignor|prochain.*numéro|Boussole|scénarios réussis/i,
      "Le fichier contient les numéros 3 puis 10. Quel numéro choisir avec la règle maximum + 1 ?", ["2","4","11"], 2,
      "Le maximum lu vaut 10, même si deux tâches seulement sont présentes. Relisez le compteur du service après le chargement."],
    [/SQLSyntaxError|JdbcSQL|SQLException/i,
      "Le SQL contient WHERE quai = ? AND niveau = ?. Quels sont les indices JDBC des deux valeurs ?", ["1 et 2","0 et 1","1 et 1"], 0,
      "L’ordre est celui des points d’interrogation, en commençant à 1. Contrôlez séparément les noms des colonnes."],
    [/Statut après redémarrage|retrouverLaReleveApresRedemarrage|distinguerDeuxNumerosEtConserverLesFiltres/i,
      "Quel contrôle prouve qu’une tâche terminée a été enregistrée ?", ["Le PATCH répond 200","Le GET après redémarrage renvoie FAITE","La console affiche un message"], 1,
      "Une réponse peut être calculée sans écriture. Modifiez l’entité suivie dans la transaction puis relisez-la avec une nouvelle requête."],
    [/Nombre à faire|Nombre terminé|Nombre total|Bilan du port|Entier attendu pour/i,
      "On crée deux tâches et termine deux fois la seconde. Quel bilan est correct ?", ["0 à faire, 2 faites","2 à faire, 1 faite","1 à faire, 1 faite"], 2,
      "Le même identifiant reste terminé. Comptez les statuts actuels de la liste relue, indépendamment du nombre de commandes."],
    [/Status expected|statut HTTP|GET \/taches|POST \/taches|PATCH \/taches/i,
      "Un GET cible une tâche absente. Quelle réponse est prévue par le contrat de l’atelier ?", ["404","201","400"], 0,
      "Le numéro est valide mais ne désigne aucune tâche. Vérifiez le chemin de la requête puis la traduction de l’exception en réponse HTTP."]
  ];

  function offer(panel, output) {
    const found = cases.find(([pattern]) => pattern.test(output));
    if (!found) return;
    const [,prompt,choices,answer,why] = found;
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
  return {offer};
})();
