# La relève du phare

L’entité `Garde` possède les propriétés `phare` et `terminee`.
Dans `TableGardes`, déclarez une méthode Spring Data qui compte les gardes d’un phare dont `terminee` vaut `false`.
Appelez-la dans `ouvertes` sans charger la table entière.

Pour un phare avec deux gardes en cours et une garde terminée, la réponse est 2.
Respectez les majuscules. Rendez 0 si le phare n’existe pas.
Les tests démarrent une base temporaire et terminent une garde pour vérifier que le compteur évolue.
