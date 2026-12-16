package fr.piscine.escale;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(classes = PublicationTest.Application.class,
    properties = "spring.datasource.url=jdbc:h2:mem:enquete9;DB_CLOSE_DELAY=-1")
class PublicationTest {
    @SpringBootApplication
    static class Application {}

    @Autowired Publication service;
    @Autowired TableAvis table;

    @Test
    void uneAutreLectureRetrouveLaPublication() {
        var a = table.save(new Avis("Brume"));
        var b = table.save(new Avis("Baie"));
        assertTrue(service.publier(a.getId()));
        assertTrue(table.findById(a.getId()).orElseThrow().isPublie());
        assertFalse(table.findById(b.getId()).orElseThrow().isPublie());
    }

    @Test
    void unNumeroInconnuNeCreeRien() {
        long avant = table.count();
        assertFalse(service.publier(999999L));
        assertEquals(avant, table.count());
    }
}
