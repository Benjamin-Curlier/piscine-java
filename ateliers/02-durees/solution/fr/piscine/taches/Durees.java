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
        while (minutes <= 0) {
            System.out.println("Saisissez un nombre positif.");
            minutes = clavier.nextInt();
        }
        return minutes;
    }

    static String categorie(int minutes) {
        if (minutes > 15) {
            return "longue";
        }
        return "courte";
    }
}
