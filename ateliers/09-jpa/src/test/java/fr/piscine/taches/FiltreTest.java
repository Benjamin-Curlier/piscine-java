package fr.piscine.taches;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:atelier9;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class FiltreTest {
    @Autowired MockMvc api;
    @Autowired TableTaches table;
    @Autowired JdbcTemplate sql;

    @BeforeEach
    void viderLesDonneesDeTest() {
        table.deleteAll();
        // Avec cet index, H2 rend les lignes dans l’ordre des titres si la requête ne demande aucun tri.
        sql.execute("CREATE INDEX IF NOT EXISTS tache_statut_titre ON tache (statut, titre)");
    }

    @Test
    void leFiltreConserveLeBonStatutEtLOrdreDeCreation() throws Exception {
        EntiteTache premiere = new EntiteTache("Zéro");
        premiere.changerStatut(Statut.FAITE);
        table.save(premiere);
        table.save(new EntiteTache("En attente"));
        EntiteTache derniere = new EntiteTache("Alpha");
        derniere.changerStatut(Statut.FAITE);
        table.save(derniere);

        api.perform(get("/taches?statut=FAITE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(2)))
            .andExpect(jsonPath("$[0].titre").value("Zéro"))
            .andExpect(jsonPath("$[1].titre").value("Alpha"));
        api.perform(get("/taches?statut=A_FAIRE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].titre").value("En attente"));
        api.perform(get("/taches")).andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void unFiltreInconnuDonneUneReponse400() throws Exception {
        api.perform(get("/taches?statut=INCONNU"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").exists());
    }

    // À vous d’ajouter la vérification d’un filtre valide sans résultat.
}
