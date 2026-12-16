package fr.piscine.taches;

public record Tache(long id, String titre, Statut statut) {
    public Tache terminer() {
        return this; // TODO Produisez la version terminée.
    }
}
