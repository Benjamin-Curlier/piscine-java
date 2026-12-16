package fr.piscine.luciole;

public record Resultat(String pseudo, int points) {
    public static boolean pseudoValide(String texte) {
        // La colonne pseudo compte 16 caractères Java. Certaines lettres en occupent deux.
        return texte != null && texte.length() <= 16 && texte.matches("[\\p{L}0-9][\\p{L}0-9_-]{1,15}");
    }
}
