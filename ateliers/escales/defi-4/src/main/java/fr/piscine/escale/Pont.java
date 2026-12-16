package fr.piscine.escale;

public record Pont(int capacite, int presents) {
    public Pont accueillir(int groupe) {
        // TODO Acceptez uniquement les groupes qui tiennent en entier.
        return this;
    }
}
