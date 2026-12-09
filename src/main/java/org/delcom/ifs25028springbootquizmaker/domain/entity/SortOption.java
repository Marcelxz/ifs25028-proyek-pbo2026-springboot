package org.delcom.ifs25028springbootquizmaker.domain.entity;

import java.util.Comparator;

public enum SortOption {
    TITLE_ASC("Judul A-Z",
            Comparator.comparing(Quiz::getTitle, String.CASE_INSENSITIVE_ORDER)),
    TITLE_DESC("Judul Z-A",
            Comparator.comparing(Quiz::getTitle, String.CASE_INSENSITIVE_ORDER).reversed()),
    NEWEST("Terbaru",
            Comparator.comparing(Quiz::getCreatedAt).reversed()),
    OLDEST("Terlama",
            Comparator.comparing(Quiz::getCreatedAt)),
    DIFFICULTY_ASC("Kesulitan: mudah dulu",
            Comparator.comparing(Quiz::getDifficulty)),
    DIFFICULTY_DESC("Kesulitan: sulit dulu",
            Comparator.comparing(Quiz::getDifficulty).reversed());

    private final String label;
    private final Comparator<Quiz> comparator;

    SortOption(String label, Comparator<Quiz> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() { return label; }
    public Comparator<Quiz> getComparator() { return comparator; }
}