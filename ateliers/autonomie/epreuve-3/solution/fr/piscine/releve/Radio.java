package fr.piscine.releve;

public class Radio {
    public String premierSignal(String[] messages) {
        for (String message : messages) {
            if (!message.isBlank()) {
                return message.strip();
            }
        }
        return "Silence";
    }
}
