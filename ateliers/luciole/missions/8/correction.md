# Le raisonnement

La création fabrique une adresse avec le numéro réel. Le client peut ensuite réutiliser cette adresse. Le service compare l’énergie fournie à l’état enregistré pour empêcher la répétition du même mouvement.

## Vérification personnelle

Depuis le port, le premier `PATCH` envoie `{"cap":"N","energie":20}`. La réponse
`200` indique la case 17 et 19 unités. Le même envoi présente encore 20 unités.
Le serveur renvoie `409` et ne déplace pas le bateau. **Relire ma partie** envoie
un `GET` qui confirme la case 17 et les 19 unités.

Un nouvel appui sur la flèche nord envoie cette fois 19 unités. Le bateau
avance en case 12, avec 18 unités. Essayez l’est. La case 13 est un récif.
Le serveur comprend la direction mais renvoie `422`. La réserve reste à 18.
