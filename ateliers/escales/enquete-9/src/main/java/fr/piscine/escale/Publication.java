package fr.piscine.escale;

import org.springframework.stereotype.Service;

@Service
public class Publication {
    private final TableAvis table;

    public Publication(TableAvis table) {
        this.table = table;
    }

    public boolean publier(long numero) {
        var resultat = table.findById(numero);
        if (resultat.isEmpty()) {
            return false;
        }
        resultat.get().publier();
        return true;
    }
}
