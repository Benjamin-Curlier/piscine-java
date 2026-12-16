package fr.piscine.releve;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class Acces {
    @GetMapping("/passage")
    public ResponseEntity<String> passage(@RequestParam("energie") int energie) {
        if (energie < 0 || energie > 20) {
            return ResponseEntity.badRequest().body("réserve invalide");
        }
        return ResponseEntity.ok(energie >= 4 ? "départ" : "attente");
    }
}
