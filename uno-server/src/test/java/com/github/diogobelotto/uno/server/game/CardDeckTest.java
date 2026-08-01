package com.github.diogobelotto.uno.server.game;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.model.CardColor;
import com.github.diogobelotto.uno.model.CardValue;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CardDeckTest {
    @Test
    void createsTheStandard108CardDeck() {
        CardDeck deck = CardDeck.standard(new Random(7));
        Map<CardValue, Integer> counts = new EnumMap<>(CardValue.class);

        for (int i = 0; i < 108; i++) {
            counts.merge(deck.draw().value(), 1, Integer::sum);
        }

        assertEquals(108, counts.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(4, counts.get(CardValue.ZERO));
        assertEquals(8, counts.get(CardValue.ONE));
        assertEquals(8, counts.get(CardValue.SKIP));
        assertEquals(4, counts.get(CardValue.WILD));
        assertEquals(4, counts.get(CardValue.WILD_DRAW_FOUR));
    }

    @Test
    void recyclesDiscardedCardsButKeepsTheTopCard() {
        Card first = card(CardColor.RED, CardValue.ONE);
        Card second = card(CardColor.BLUE, CardValue.TWO);
        Card third = card(CardColor.GREEN, CardValue.THREE);
        CardDeck deck = CardDeck.ordered(java.util.List.of(first, second, third));

        assertEquals(first, deck.revealInitialNumberCard());
        deck.discard(deck.draw());
        deck.discard(deck.draw());

        assertEquals(second, deck.draw());
        assertEquals(third, deck.topCard());
        assertEquals(1, deck.discardPileSize());
    }

    private Card card(CardColor color, CardValue value) {
        return new Card(color, value);
    }
}
