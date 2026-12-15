package fr.piscine.taches;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreationTache(@NotBlank @Size(max = 120) String titre) {
}
