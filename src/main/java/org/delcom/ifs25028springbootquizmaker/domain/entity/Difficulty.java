package org.delcom.ifs25028springbootquizmaker.domain.entity;

public enum Difficulty {
    MUDAH("Mudah"), SEDANG("Sedang"), SULIT("Sulit");

    private final String label;

    Difficulty(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}