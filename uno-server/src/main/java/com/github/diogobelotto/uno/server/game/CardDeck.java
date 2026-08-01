package com.github.diogobelotto.uno.server.game;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.model.CardColor;
import com.github.diogobelotto.uno.model.CardValue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;

final class CardDeck {
    private final Deque<Card> drawPile;
    private final Deque<Card> discardPile = new ArrayDeque<>();
    private final Random random;

    private CardDeck(List<Card> cards, Random random) {
        this.drawPile = new ArrayDeque<>(cards);
        this.random = random;
    }

    static CardDeck standard(Random random) {
        List<Card> cards = new ArrayList<>(108);
        for (CardColor color : List.of(CardColor.RED, CardColor.YELLOW, CardColor.GREEN, CardColor.BLUE)) {
            cards.add(new Card(color, CardValue.ZERO));
            for (CardValue value : List.of(
                    CardValue.ONE, CardValue.TWO, CardValue.THREE, CardValue.FOUR, CardValue.FIVE,
                    CardValue.SIX, CardValue.SEVEN, CardValue.EIGHT, CardValue.NINE,
                    CardValue.SKIP, CardValue.REVERSE, CardValue.DRAW_TWO)) {
                cards.add(new Card(color, value));
                cards.add(new Card(color, value));
            }
        }
        for (int i = 0; i < 4; i++) {
            cards.add(new Card(CardColor.WILD, CardValue.WILD));
            cards.add(new Card(CardColor.WILD, CardValue.WILD_DRAW_FOUR));
        }
        Collections.shuffle(cards, random);
        return new CardDeck(cards, random);
    }

    static CardDeck ordered(List<Card> cards) {
        return new CardDeck(List.copyOf(cards), new Random(0));
    }

    Card draw() {
        if (drawPile.isEmpty()) {
            recycleDiscardPile();
        }
        Card card = drawPile.pollFirst();
        if (card == null) {
            throw new IllegalStateException("Nao ha cartas disponiveis para compra");
        }
        return card;
    }

    Card revealInitialNumberCard() {
        List<Card> deferred = new ArrayList<>();
        Card card;
        do {
            card = draw();
            if (!card.value().isNumber()) {
                deferred.add(card);
            }
        } while (!card.value().isNumber());

        discardPile.addFirst(card);
        Collections.shuffle(deferred, random);
        deferred.forEach(drawPile::addLast);
        return card;
    }

    void discard(Card card) {
        discardPile.addFirst(card);
    }

    Card topCard() {
        return discardPile.peekFirst();
    }

    int drawPileSize() {
        return drawPile.size();
    }

    int discardPileSize() {
        return discardPile.size();
    }

    private void recycleDiscardPile() {
        if (discardPile.size() <= 1) {
            return;
        }
        Card topCard = discardPile.removeFirst();
        List<Card> recycled = new ArrayList<>(discardPile);
        discardPile.clear();
        discardPile.addFirst(topCard);
        Collections.shuffle(recycled, random);
        drawPile.addAll(recycled);
    }
}
