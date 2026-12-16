package fr.piscine.escale;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class Meteo {
    @GetMapping("/stations/{id}")
    public ResponseEntity<String> lire(@PathVariable("id") int numero) {
        if (numero == 7) {
            return ResponseEntity.ok("Calme");
        }
        return ResponseEntity.notFound().build();
    }
}
