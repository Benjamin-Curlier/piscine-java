# Retrouver sa traversée

Un pilote revient le lendemain. Les parties sont maintenant enregistrées par Java Persistence API (JPA) dans un fichier H2 local.

## Votre mission

Dans `Archives.java`, dans `enCours`, utilisez le dépôt `TableParties` pour ce pseudo exact, du plus récent au plus ancien. Transformez les parties encore jouables en vues. Écartez victoires et pannes.

## Exemple à reproduire

Deux départs sous Nova et un sous Sol donnent deux reprises pour Nova avant toute arrivée. Le plus récent apparaît en premier.

## Repères

Le dépôt fournit `findByPseudoOrderByIdDesc`. La transaction de lecture est en place. Lancez le serveur de la mission 9, jouez deux coups, arrêtez-le, redémarrez puis cherchez le même pseudo. Une partie de la mission 8 reste en mémoire uniquement pendant sa session.

## Comment le vérifier

Commencez par les tests de la mission 9. Les missions précédentes sont vérifiées avec elle. Les fichiers des neuf missions composent un seul projet.

## À essayer ensuite

Terminez deux parties avec le même pseudo, puis comparez les reprises, le classement et le fichier CSV.
