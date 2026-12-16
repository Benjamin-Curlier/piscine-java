package fr.piscine.escale;

public class Billet {
    static String destination = "Brume";
    static int places = 12;
    static int visiteurs = 5;

    public static void main(String[] args) {
        System.out.println(destination);
        System.out.println(places - visiteurs);
    }
}
