package fr.piscine.escale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Publication {
    private final TableAvis table;

    public Publication(TableAvis table) {
        this.table = table;
    }

    @Transactional
    public boolean publier(long numero) {
        var resultat = table.findById(numero);
        if (resultat.isEmpty()) {
            return false;
        }
        resultat.get().publier();
        return true;
    }
}
