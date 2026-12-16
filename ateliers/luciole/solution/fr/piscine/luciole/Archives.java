package fr.piscine.luciole;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Archives {
    private final TableParties table;

    public Archives(TableParties table) {
        this.table = table;
    }

    @Transactional(readOnly = true)
    public List<Partie.Vue> enCours(String pseudo) {
        List<Partie.Vue> reprises = new ArrayList<>();
        for (Partie partie : table.findByPseudoOrderByIdDesc(pseudo)) {
            if (!partie.etat().finie()) {
                reprises.add(partie.vue());
            }
        }
        return reprises;
    }
}
