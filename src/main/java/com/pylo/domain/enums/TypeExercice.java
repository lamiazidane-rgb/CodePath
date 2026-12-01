package com.pylo.domain.enums;

public enum TypeExercice {
    QCM("QCM");

    private final String libelle;

    TypeExercice(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
