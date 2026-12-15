package fr.piscine.escale;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FilActualite {
    private final TableAvis table;

    public FilActualite(TableAvis table) {
        this.table = table;
    }

    @Transactional(readOnly = true)
    public List<Long> numeros(String port) {
        List<Long> ids = new ArrayList<>();
        // TODO Demandez au dépôt les avis publiés de ce port, les plus récents en premier.
        return ids;
    }
}
