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
        String message = texte.strip();
        if (message.isEmpty() || message.length() > 40) {
            return ResponseEntity.badRequest().build();
        }
        int numero = textes.size() + 1;
        textes.put(numero, message);
        return ResponseEntity.created(URI.create("/messages/" + numero)).body(message);
    }

    @GetMapping("/{id}")
    public ResponseEntity<String> lire(@PathVariable("id") int id) {
        if (!textes.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(textes.get(id));
    }
}
