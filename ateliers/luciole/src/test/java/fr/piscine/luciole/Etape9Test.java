package fr.piscine.luciole;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:escale9;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class Etape9Test {
    @Autowired MockMvc api;
    @Autowired TableParties table;
    @Autowired ServiceJeu jeu;

    @Test
    void reprendreLesBonnesPartiesAvecLaBonneEnergie() throws Exception {
        var premiere = jeu.creer("Noa");
        jeu.avancer(premiere.id(), "N", 20);
        var derniere = jeu.creer("Noa");
        jeu.creer("Noah");
        api.perform(get("/api/parties").param("pseudo", "Noa"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].id").value((int) derniere.id()))
            .andExpect(jsonPath("$[1].energie").value(19))
            .andExpect(jsonPath("$[1].position").value(17));
    }

    @Test
    void aucuneVictoireNiPanneDansLesReprises() throws Exception {
        var victoire = new Partie("Élie");
        victoire.appliquer(new Traversee(22, 4, "BAC"));
        table.save(victoire);
        var panne = new Partie("Élie");
        panne.appliquer(new Traversee(12, 0, "B"));
        table.save(panne);
        var enCours = jeu.creer("Élie");
        api.perform(get("/api/parties").param("pseudo", "Élie"))
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value((int) enCours.id()));
        api.perform(get("/api/parties").param("pseudo", "Personne"))
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void leClassementEtLeFichierUtilisentLesMemesVictoires() throws Exception {
        var premiere = jeu.creer("Sol");
        int energie = 20;
        for (String cap : "OONNNNEEEESSSSOO".split("")) {
            jeu.avancer(premiere.id(), cap, energie--);
        }
        api.perform(get("/api/classement"))
            .andExpect(jsonPath("$[?(@.pseudo == 'Sol')].points").value(org.hamcrest.Matchers.hasItem(120)));
        api.perform(get("/api/classement.csv"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Sol,120\n")));
    }
}
