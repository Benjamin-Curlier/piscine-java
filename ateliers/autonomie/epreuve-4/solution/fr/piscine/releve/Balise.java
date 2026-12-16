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
        if (allumee) {
            return false;
        }
        allumee = true;
        return true;
    }

    public boolean estAllumee() {
        return allumee;
    }
}
