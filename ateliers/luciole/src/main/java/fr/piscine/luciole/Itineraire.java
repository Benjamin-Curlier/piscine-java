package fr.piscine.luciole;

/** Protocole local du plateau. Les contrôles et les déplacements restent dans Traversee. */
public class Itineraire {
    public static Traversee rejouer(String caps) {
        Traversee jeu = Traversee.depart();
        for (char cap : caps.toCharArray()) {
            jeu = jeu.avancer(String.valueOf(cap));
        }
        return jeu;
    }

    public static void main(String[] args) {
        Traversee jeu = rejouer(args[0]);
        System.out.println(jeu.position() + "|" + jeu.energie() + "|" + jeu.phares() + "|"
            + jeu.gagnee() + "|" + jeu.finie() + "|" + jeu.points());
        System.out.println(Depart.NOM);
    }
}
