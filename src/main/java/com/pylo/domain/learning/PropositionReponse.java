package com.pylo.domain.learning;

public record PropositionReponse(int id, String texte, boolean bonneReponse) {

    public PropositionReponse {
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le texte d'une proposition est obligatoire.");
        }
    }
}
