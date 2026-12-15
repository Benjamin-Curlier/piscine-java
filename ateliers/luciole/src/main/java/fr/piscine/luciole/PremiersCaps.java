package fr.piscine.luciole;

/** Le navigateur complète provisoirement les règles que le pilote n’a pas encore écrites. */
public class PremiersCaps {
    public static void main(String[] args) {
        int mission = Integer.parseInt(args[0]);
        int position = 22;
        String phares = "";
        if (mission >= 2) {
            for (char cap : args[1].toCharArray()) {
                position = Navigation.destination(position, String.valueOf(cap));
                if (mission == 3) {
                    phares = Eclairage.apres(phares, position);
                }
            }
        }
        System.out.println(position + "|" + Depart.RESERVE + "|" + phares);
        System.out.println(Depart.NOM);
    }
}
