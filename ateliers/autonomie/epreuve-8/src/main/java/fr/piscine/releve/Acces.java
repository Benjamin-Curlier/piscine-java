package fr.piscine.releve;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class Acces {
    @GetMapping("/passage")
    public ResponseEntity<String> passage(@RequestParam("energie") int energie) {
        // TODO Indiquer si le bateau peut partir.
        return ResponseEntity.ok("attente");
    }
}
