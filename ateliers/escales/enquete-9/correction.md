# Cause et réparation

La lecture par le dépôt s’achevait avant la modification de l’entité. La transaction sur la méthode de service maintient l’entité gérée jusqu’à la fin de la modification. L’annotation `@Transactional` s’importe depuis `org.springframework.transaction.annotation`. Une autre solution consisterait à enregistrer explicitement l’avis avec le dépôt.

## À vérifier sans le corrigé

Expliquez pourquoi vérifier uniquement la valeur de retour ne suffit pas. Relisez une deuxième fois le même enregistrement.
