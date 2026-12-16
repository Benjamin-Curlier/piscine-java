package fr.piscine.escale;

public record Balise(int numero, boolean allumee) {
    public Balise allumer() {
        return new Balise(numero, true);
    }
}
