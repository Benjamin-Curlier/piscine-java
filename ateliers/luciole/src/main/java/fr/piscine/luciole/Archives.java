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
        // TODO Chargez les parties de ce pseudo, de la plus récente à la plus ancienne.
        // TODO Conservez uniquement les vues des traversées qui peuvent encore continuer.
        return reprises;
    }
}
