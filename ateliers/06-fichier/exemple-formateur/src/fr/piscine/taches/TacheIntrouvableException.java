package fr.piscine.taches;

public class TacheIntrouvableException extends RuntimeException {
    public TacheIntrouvableException(long id) {
        super("Tâche introuvable pour le numéro " + id + ".");
    }
}
