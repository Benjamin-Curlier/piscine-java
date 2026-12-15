package fr.piscine.taches;

public record Tache(long id, String titre, Statut statut) {
    public Tache terminer() {
        return new Tache(id, titre, Statut.FAITE);
    }
}
