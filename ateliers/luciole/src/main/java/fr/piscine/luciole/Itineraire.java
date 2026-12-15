package fr.piscine.luciole;

/** Protocole local du plateau. Les contrôles et les déplacements restent dans Traversee. */
public class Itineraire {
    public static void main(String[] args) {
        Traversee jeu = Traversee.depart();
        for (char cap : args[0].toCharArray()) {
            jeu = jeu.avancer(String.valueOf(cap));
        }
        System.out.println(jeu.position() + "|" + jeu.energie() + "|" + jeu.phares() + "|"
            + jeu.gagnee() + "|" + jeu.finie() + "|" + jeu.points());
        System.out.println(Depart.NOM);
    }
}
