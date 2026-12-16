package fr.piscine.luciole;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:escale8;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class Etape8Test {
    @Autowired MockMvc api;

    private String ouvrir() throws Exception {
        return api.perform(post("/api/parties").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pseudo\":\"Nova\"}"))
            .andExpect(status().isCreated())
            // L’adresse peut être relative ou complète, par exemple http://localhost/api/parties/1.
            .andExpect(header().string("Location", matchesPattern("(https?://[^/]+)?/api/parties/\\d+")))
            .andExpect(jsonPath("$.position").value(22))
            .andExpect(jsonPath("$.energie").value(20))
            .andReturn().getResponse().getHeader("Location");
    }

    @Test
    void nouveauDepartPuisLecture() throws Exception {
        api.perform(get(ouvrir())).andExpect(status().isOk()).andExpect(jsonPath("$.pseudo").value("Nova"));
    }

    @Test
    void unSeulMouvementParEtatConnu() throws Exception {
        String adresse = ouvrir();
        String corps = "{\"cap\":\"N\",\"energie\":20}";
        api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON).content(corps))
            .andExpect(status().isOk()).andExpect(jsonPath("$.position").value(17))
            .andExpect(jsonPath("$.energie").value(19));
        api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON).content(corps))
            .andExpect(status().isConflict());
        api.perform(get(adresse)).andExpect(jsonPath("$.energie").value(19));
    }

    @Test
    void aucunDeplacementSiLeCapEstInvalideOuBloque() throws Exception {
        String adresse = ouvrir();
        api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON)
                .content("{\"cap\":\"X\",\"energie\":20}")).andExpect(status().isBadRequest());
        api.perform(patch(adresse).contentType(MediaType.APPLICATION_JSON)
                .content("{\"cap\":\"S\",\"energie\":20}")).andExpect(status().is(422));
        api.perform(get(adresse)).andExpect(jsonPath("$.energie").value(20));
    }

    @Test
    void refusDuPseudoEtNumeroInconnu() throws Exception {
        api.perform(post("/api/parties").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pseudo\":\" \"}")).andExpect(status().isBadRequest());
        api.perform(get("/api/parties/999999")).andExpect(status().isNotFound());
    }

    @Test
    void unPseudoAccepteTientDansLaBase() throws Exception {
        // Cette lettre occupe deux caractères Java. La colonne pseudo en garde 16.
        String lettre = "\uD835\uDC00";
        api.perform(post("/api/parties").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pseudo\":\"" + lettre.repeat(9) + "\"}")).andExpect(status().isBadRequest());
        api.perform(post("/api/parties").contentType(MediaType.APPLICATION_JSON)
                .content("{\"pseudo\":\"" + lettre.repeat(8) + "\"}")).andExpect(status().isCreated());
    }
}
