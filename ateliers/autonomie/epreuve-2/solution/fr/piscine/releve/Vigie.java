package fr.piscine.releve;

public class Vigie {
    public int trajets(int reserve) {
        int passages = 0;
        while (reserve >= 4) {
            reserve = reserve - 3;
            passages++;
        }
        return passages;
    }
}
