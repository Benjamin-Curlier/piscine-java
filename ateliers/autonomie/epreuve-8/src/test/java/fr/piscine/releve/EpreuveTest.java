package fr.piscine.releve;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.junit.jupiter.api.Assertions.*;

class EpreuveTest {
    private final MockMvc api = MockMvcBuilders.standaloneSetup(new Acces()).build();

    @Test void limiteDeDepart() throws Exception {
        for (int n : new int[]{0, 3, 4, 20}) {
            api.perform(get("/passage").param("energie", String.valueOf(n)))
                .andExpect(status().isOk())
                .andExpect(content().string(n < 4 ? "attente" : "départ"));
        }
    }
    @Test void limitesInvalides() throws Exception {
        for (String n : new String[]{"-1", "21"}) {
            api.perform(get("/passage").param("energie", n))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("réserve invalide"));
        }
    }
    @Test void valeurObligatoireEtNumerique() throws Exception {
        api.perform(get("/passage")).andExpect(status().isBadRequest());
        api.perform(get("/passage").param("energie","bleu")).andExpect(status().isBadRequest());
    }
}
