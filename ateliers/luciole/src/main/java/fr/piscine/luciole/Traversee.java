package fr.piscine.luciole;

public record Traversee(int position, int energie, String phares) {
    public static Traversee depart() {
        return new Traversee(22, Depart.RESERVE, "");
    }

    public boolean gagnee() {
        return position == 22 && phares.length() == 3;
    }

    public boolean finie() {
        return gagnee() || energie == 0;
    }

    public int points() {
        return gagnee() ? 100 + 5 * energie : 0;
    }

    public Traversee avancer(String cap) {
        int cible = Navigation.destination(position, cap);
        // TODO Conservez les états terminés et les coups bloqués.
        // TODO Sinon, construisez une nouvelle traversée avec une unité en moins.
        return this;
    }
}
