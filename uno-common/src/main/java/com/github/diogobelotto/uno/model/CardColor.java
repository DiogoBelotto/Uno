package com.github.diogobelotto.uno.model;

public enum CardColor {
    RED("vermelho"),
    YELLOW("amarelo"),
    GREEN("verde"),
    BLUE("azul"),
    WILD("sem cor");

    private final String displayName;

    CardColor(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static CardColor fromInput(String value) {
        if (value == null) {
            return null;
        }
        return switch (value.strip().toLowerCase()) {
            case "vermelho", "red" -> RED;
            case "amarelo", "yellow" -> YELLOW;
            case "verde", "green" -> GREEN;
            case "azul", "blue" -> BLUE;
            default -> null;
        };
    }
}
