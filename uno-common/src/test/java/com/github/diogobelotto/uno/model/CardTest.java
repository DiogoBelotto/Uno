package com.github.diogobelotto.uno.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardTest {
    @Test
    void matchesActiveColorOrValue() {
        Card top = new Card(CardColor.RED, CardValue.FIVE);

        assertTrue(new Card(CardColor.RED, CardValue.NINE).canPlayOn(top, CardColor.RED));
        assertTrue(new Card(CardColor.BLUE, CardValue.FIVE).canPlayOn(top, CardColor.RED));
        assertTrue(new Card(CardColor.WILD, CardValue.WILD).canPlayOn(top, CardColor.RED));
        assertFalse(new Card(CardColor.BLUE, CardValue.NINE).canPlayOn(top, CardColor.RED));
    }

    @Test
    void rejectsInvalidWildColorCombinations() {
        assertThrows(IllegalArgumentException.class,
                () -> new Card(CardColor.RED, CardValue.WILD));
        assertThrows(IllegalArgumentException.class,
                () -> new Card(CardColor.WILD, CardValue.THREE));
    }
}
