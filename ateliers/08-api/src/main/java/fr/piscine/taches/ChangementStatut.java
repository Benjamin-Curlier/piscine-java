package fr.piscine.taches;

import jakarta.validation.constraints.NotNull;

public record ChangementStatut(@NotNull Statut statut) {
}
