package fr.piscine.releve;

public class Balise {
    private final String nom;
    private boolean allumee;

    public Balise(String nom) {
        this.nom = nom;
    }

    public String nom() {
        return nom;
    }

    public boolean allumer() {
        // TODO Signaler uniquement le passage de l’état éteint à l’état allumé.
        return false;
    }

    public boolean estAllumee() {
        return allumee;
    }
}
