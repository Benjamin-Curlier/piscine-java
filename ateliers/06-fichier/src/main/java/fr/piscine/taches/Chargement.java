package fr.piscine.taches;

import java.util.List;

public record Chargement(List<Tache> taches, List<Integer> lignesIgnorees, long prochainId) {
}
