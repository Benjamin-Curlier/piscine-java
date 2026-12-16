package fr.piscine.taches;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class LivraisonTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private static class Port implements AutoCloseable {
        private final ConfigurableApplicationContext app;
        private final HttpClient client = HttpClient.newHttpClient();
        private final URI racine;

        Port(String base) {
            app = SpringApplication.run(Application.class, "--server.address=127.0.0.1", "--server.port=0",
                "--spring.datasource.url=jdbc:h2:file:./target/" + base + ";WRITE_DELAY=0",
                "--spring.jpa.hibernate.ddl-auto=update", "--spring.jpa.open-in-view=false",
                "--spring.main.banner-mode=off", "--logging.level.root=WARN");
            racine = URI.create("http://127.0.0.1:" + app.getEnvironment().getRequiredProperty("local.server.port"));
        }

        public void close() {
            try { client.close(); } finally { app.close(); }
        }

        JsonNode envoyer(String methode, String chemin, String donnees, int code) throws Exception {
            var requete = HttpRequest.newBuilder(racine.resolve(chemin))
                .timeout(Duration.ofSeconds(6)).header("Content-Type", "application/json")
                .method(methode, donnees == null ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(donnees)).build();
            var reponse = client.send(requete, HttpResponse.BodyHandlers.ofString());
            assertEquals(code, reponse.statusCode(), methode + " " + chemin);
            if (code >= 400) return null;
            var corps = JSON.readTree(reponse.body());
            if (code == 201) {
                assertTrue(corps.path("id").isIntegralNumber(), "La création doit renvoyer un numéro.");
                // L’adresse peut être relative ou complète, par exemple http://127.0.0.1:8080/taches/1.
                String attendue = "/taches/" + corps.path("id").asLong();
                String adresse = reponse.headers().firstValue("Location").orElse("");
                assertTrue(adresse.matches("(https?://[^/]+)?" + attendue),
                    "Location doit désigner la tâche créée, " + attendue + ". Reçu : « " + adresse + " ».");
            }
            return corps;
        }

        long ajouter(String titre) throws Exception {
            var tache = envoyer("POST", "/taches", JSON.writeValueAsString(java.util.Map.of("titre", titre)), 201);
            assertEquals(titre.strip(), tache.path("titre").asString(""));
            assertEquals("A_FAIRE", tache.path("statut").asString(""));
            return tache.path("id").asLong();
        }

        void changer(long id, String statut) throws Exception {
            var tache = envoyer("PATCH", "/taches/" + id, "{\"statut\":\"" + statut + "\"}", 200);
            assertEquals(statut, tache.path("statut").asString(""));
        }

        void bilan(int aFaire, int faites) throws Exception {
            var bilan = envoyer("GET", "/taches/bilan", null, 200);
            for (String nom : java.util.List.of("aFaire", "faites", "total")) {
                assertTrue(bilan.path(nom).isIntegralNumber(), "Entier attendu pour " + nom);
            }
            assertAll("Bilan du port",
                () -> assertEquals(aFaire, bilan.path("aFaire").asLong(), "Nombre à faire"),
                () -> assertEquals(faites, bilan.path("faites").asLong(), "Nombre terminé"),
                () -> assertEquals(aFaire + faites, bilan.path("total").asLong(), "Nombre total"));
        }
    }

    @Test void refuserLesErreursSansCreerDeTache() throws Exception {
        try (Port api = new Port("saisie")) {
            api.envoyer("POST", "/taches", "{\"titre\":\"   \"}", 400);
            api.envoyer("GET", "/taches/999999", null, 404);
            api.envoyer("GET", "/taches?statut=ABSENT", null, 400);
            api.bilan(0, 0);
        }
    }

    @Test void distinguerDeuxNumerosEtConserverLesFiltres() throws Exception {
        try (Port api = new Port("filtres")) {
            long a = api.ajouter(" Relire le carnet ");
            long b = api.ajouter("Relire le carnet");
            assertNotEquals(a, b, "Deux tâches de même titre ont deux numéros.");
            var vide = api.envoyer("GET", "/taches?statut=FAITE", null, 200);
            assertTrue(vide.isArray() && vide.isEmpty(), "Le filtre sans résultat renvoie un tableau vide.");
            api.changer(b, "FAITE");
            api.changer(b, "FAITE");
            var faites = api.envoyer("GET", "/taches?statut=FAITE", null, 200);
            assertEquals(1, faites.size(), "Une seule tâche terminée");
            assertEquals(b, faites.path(0).path("id").asLong(-1));
            assertEquals(2, api.envoyer("GET", "/taches", null, 200).size());
            api.bilan(1, 1);
            api.changer(b, "A_FAIRE");
            api.bilan(2, 0);
        }
    }

    @Test void retrouverLaReleveApresRedemarrage() throws Exception {
        long id;
        try (Port api = new Port("releve")) {
            id = api.ajouter("Vérifier l'éclairage");
            api.ajouter("Préparer la barque");
            api.ajouter("Prévenir le quai");
            api.changer(id, "FAITE");
        }
        assertTrue(Files.isRegularFile(Path.of("target/releve.mv.db")), "La base H2 doit exister sur disque.");
        try (Port reprise = new Port("releve")) {
            var tache = reprise.envoyer("GET", "/taches/" + id, null, 200);
            assertEquals("Vérifier l'éclairage", tache.path("titre").asString(""));
            assertEquals("FAITE", tache.path("statut").asString(""), "Statut après redémarrage");
            reprise.bilan(2, 1);
            reprise.changer(id, "A_FAIRE");
            reprise.bilan(3, 0);
        }
    }
}
