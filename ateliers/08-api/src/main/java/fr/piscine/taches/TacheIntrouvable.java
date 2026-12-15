package fr.piscine.taches;

public class TacheIntrouvable extends RuntimeException {
    public TacheIntrouvable(long id) {
        super("Aucune tâche ne porte le numéro " + id);
    }
}
