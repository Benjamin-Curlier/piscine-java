package fr.piscine.taches;

public class Titres {
    static boolean titreValide(String titre) {
        // TODO Pourquoi un titre composé de trois espaces est-il accepté ?
        return !titre.isEmpty();
    }
}
