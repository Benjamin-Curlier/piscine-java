package fr.piscine.taches;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:atelier9;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ApiTachesTest {
    @Autowired MockMvc api;

    @Test
    void listeAccessibleEnJson() throws Exception {
        api.perform(get("/taches"))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$").isArray());
    }

    @Test
    void creationLectureEtModificationConserventLaMemeAdresse() throws Exception {
        String adresse = api.perform(post("/taches").contentType(MediaType.APPLICATION_JSON)
                .content("{\"titre\":\"  Lire l'article  \"}"))
            .andExpect(status().isCreated())
            // L’adresse peut être relative ou complète, avec l’hôte du client de test.
            .andExpect(header().string("Location",
                anyOf(startsWith("/taches/"), startsWith("http://localhost/taches/"))))
            .andExpect(jsonPath("$.id").isNumber())
            .andExpect(jsonPath("$.statut").value("A_FAIRE"))
            .andExpect(jsonPath("$.titre").value("Lire l'article"))
            .andReturn().getResponse().getHeader("Location");

        api.perform(get(adresse))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.titre").value("Lire l'article"));
        for (int i = 0; i < 2; i++) {
            api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON)
                    .content("{\"statut\":\"FAITE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("FAITE"));
        }
        api.perform(get(adresse))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statut").value("FAITE"));
        // Le statut enregistré est celui de la requête : une tâche terminée peut redevenir à faire.
        api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"A_FAIRE\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statut").value("A_FAIRE"));
        api.perform(get(adresse))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statut").value("A_FAIRE"));
    }

    @Test
    void unTitreBlancEstRefuseAvecUneExplication() throws Exception {
        api.perform(post("/taches").contentType(MediaType.APPLICATION_JSON).content("{\"titre\":\"   \"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value(containsString("titre")));
    }

    @Test
    void unTitreAbsentOuTropLongEstRefuse() throws Exception {
        api.perform(post("/taches").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        api.perform(post("/taches").contentType(MediaType.APPLICATION_JSON)
                .content("{\"titre\":\"" + "a".repeat(121) + "\"}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void numeroInconnuDonneUneReponse404() throws Exception {
        api.perform(get("/taches/999999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value(containsString("999999")));
        api.perform(patch("/taches/999999").contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"FAITE\"}"))
            .andExpect(status().isNotFound());
    }

    @Test
    void statutAbsentOuInconnuDonneUneReponse400() throws Exception {
        api.perform(patch("/taches/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        api.perform(patch("/taches/1").contentType(MediaType.APPLICATION_JSON)
                .content("{\"statut\":\"INCONNU\"}"))
            .andExpect(status().isBadRequest());
    }
}
