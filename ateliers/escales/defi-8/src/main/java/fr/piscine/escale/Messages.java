package fr.piscine.escale;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/messages")
public class Messages {
    private final Map<Integer, String> textes = new HashMap<>();

    @PostMapping
    public ResponseEntity<String> publier(@RequestBody String texte) {
        // TODO Contrôlez, enregistrez puis indiquez où lire le message.
        return ResponseEntity.badRequest().build();
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> lire(@PathVariable("id") int id) {
        if (!textes.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(textes.get(id));
    }
}
