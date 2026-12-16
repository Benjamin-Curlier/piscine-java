package fr.piscine.escale;

import org.hamcrest.Matcher;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import static org.junit.jupiter.api.Assertions.*;

class MessagesTest {
    // L’adresse peut être relative ou complète, par exemple http://localhost/messages/1.
    private static Matcher<String> adresse(int numero) {
        return matchesPattern("(https?://[^/]+)?/messages/" + numero);
    }

    @Test
    void publierPuisRelire() throws Exception {
        var client = MockMvcBuilders.standaloneSetup(new Messages()).build();
        client.perform(post("/messages").contentType("text/plain").content("  Brise  "))
            .andExpect(status().isCreated()).andExpect(header().string("Location", adresse(1)))
            .andExpect(content().string("Brise"));
        client.perform(get("/messages/1")).andExpect(status().isOk()).andExpect(content().string("Brise"));
        client.perform(post("/messages").contentType("text/plain").content("Vent"))
            .andExpect(header().string("Location", adresse(2)));
    }

    @Test
    void lesRefusNeConsommentAucunNumero() throws Exception {
        var client = MockMvcBuilders.standaloneSetup(new Messages()).build();
        for (String texte : new String[] {"  ", "x".repeat(41)}) {
            client.perform(post("/messages").contentType("text/plain").content(texte))
                .andExpect(status().isBadRequest());
        }
        client.perform(post("/messages").contentType("text/plain").content("x".repeat(40)))
            .andExpect(status().isCreated()).andExpect(header().string("Location", adresse(1)));
    }
}
