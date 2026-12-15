package fr.piscine.luciole;

public record Resultat(String pseudo, int points) {
    public static boolean pseudoValide(String texte) {
        return texte != null && texte.matches("[\\p{L}0-9][\\p{L}0-9_-]{1,15}");
    }
}
