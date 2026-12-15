package fr.piscine.taches;

import java.util.Scanner;

public class Durees {
    public static void main(String[] args) {
        Scanner clavier = new Scanner(System.in);
        System.out.println("Durée en minutes ?");
        int minutes = lireDuree(clavier);
        System.out.println(categorie(minutes));
    }

    static int lireDuree(Scanner clavier) {
        int minutes = clavier.nextInt();
        // TODO Demandez un autre nombre tant que la valeur est nulle ou négative.
        return minutes;
    }

    static String categorie(int minutes) {
        // TODO La tâche reste courte jusqu’à 15 minutes incluses.
        return "courte";
    }
}
