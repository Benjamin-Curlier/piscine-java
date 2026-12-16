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
        for (Avis avis : table.findByPortAndPublieTrueOrderByIdDesc(port)) {
            ids.add(avis.getId());
        }
        return ids;
    }
}
