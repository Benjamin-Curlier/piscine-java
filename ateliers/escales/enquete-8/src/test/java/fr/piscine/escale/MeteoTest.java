package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.junit.jupiter.api.Assertions.*;

class MeteoTest {
    @Test
    void aucuneStationDeCeNumero() throws Exception {
        var client = MockMvcBuilders.standaloneSetup(new Meteo()).build();
        client.perform(get("/stations/71")).andExpect(status().isNotFound())
            .andExpect(content().string(""));
    }

    @Test
    void stationConnueEtSaisieIncorrecte() throws Exception {
        var client = MockMvcBuilders.standaloneSetup(new Meteo()).build();
        client.perform(get("/stations/7")).andExpect(status().isOk())
            .andExpect(content().string("Calme"));
        client.perform(get("/stations/abc")).andExpect(status().isBadRequest());
    }
}
