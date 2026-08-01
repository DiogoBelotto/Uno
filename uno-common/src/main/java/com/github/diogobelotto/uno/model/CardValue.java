package com.github.diogobelotto.uno.model;

public enum CardValue {
    ZERO("0"),
    ONE("1"),
    TWO("2"),
    THREE("3"),
    FOUR("4"),
    FIVE("5"),
    SIX("6"),
    SEVEN("7"),
    EIGHT("8"),
    NINE("9"),
    SKIP("Pular"),
    REVERSE("Inverter"),
    DRAW_TWO("+2"),
    WILD("Curinga"),
    WILD_DRAW_FOUR("+4");

    private final String displayName;

    CardValue(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public boolean isWild() {
        return this == WILD || this == WILD_DRAW_FOUR;
    }

    public boolean isNumber() {
        return ordinal() <= NINE.ordinal();
    }
}
