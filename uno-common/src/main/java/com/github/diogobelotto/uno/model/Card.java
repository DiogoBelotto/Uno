package com.github.diogobelotto.uno.model;

import java.util.Objects;

public record Card(CardColor color, CardValue value) {
    public Card {
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(value, "value");
        if (value.isWild() != (color == CardColor.WILD)) {
            throw new IllegalArgumentException("Cartas curingas devem usar a cor WILD");
        }
    }

    public boolean canPlayOn(Card topCard, CardColor activeColor) {
        Objects.requireNonNull(topCard, "topCard");
        Objects.requireNonNull(activeColor, "activeColor");
        return value.isWild() || color == activeColor || value == topCard.value;
    }

    public String displayName() {
        if (value.isWild()) {
            return value.displayName();
        }
        return color.displayName() + " " + value.displayName();
    }
}
