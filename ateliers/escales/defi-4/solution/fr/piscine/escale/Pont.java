package fr.piscine.escale;

public record Pont(int capacite, int presents) {
    public Pont accueillir(int groupe) {
        if (groupe <= 0 || groupe > capacite - presents) {
            return this;
        }
        return new Pont(capacite, presents + groupe);
    }
}
