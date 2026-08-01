package com.github.diogobelotto.uno.server.game;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.model.CardColor;
import com.github.diogobelotto.uno.model.CardValue;
import com.github.diogobelotto.uno.protocol.GameStatus;
import com.github.diogobelotto.uno.protocol.GameView;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnoGameTest {
    @Test
    void catchesTheExactPlayerWhoFailedToDeclareUno() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.BLUE, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        assertTrue(game.playCard(1, 1, null, false).accepted());
        assertEquals(1, game.viewFor(2).vulnerableUnoPlayerId());

        GameResult caught = game.catchUno(2, 1);

        assertTrue(caught.accepted());
        assertEquals(3, game.viewFor(1).hand().size());
        assertNull(game.viewFor(2).vulnerableUnoPlayerId());
        assertEquals(2, game.viewFor(2).currentPlayerId());
    }

    @Test
    void bundlesUnoDeclarationWithTheCardPlay() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.BLUE, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        assertTrue(game.playCard(1, 1, null, true).accepted());

        assertNull(game.viewFor(2).vulnerableUnoPlayerId());
        assertTrue(game.viewFor(2).players().getFirst().declaredUno());
        assertFalse(game.catchUno(2, 1).accepted());
        assertEquals(1, game.viewFor(1).hand().size());
    }

    @Test
    void allowsLateDeclarationOnlyBeforeTheNextTurnAction() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.BLUE, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        game.playCard(1, 1, null, false);
        assertTrue(game.declareUno(1).accepted());
        assertFalse(game.catchUno(2, 1).accepted());
    }

    @Test
    void closesTheUnoWindowWhenTheNextPlayerActs() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.BLUE, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        game.playCard(1, 1, null, false);
        assertTrue(game.drawCard(2).accepted());

        assertFalse(game.catchUno(2, 1).accepted());
        assertEquals(1, game.viewFor(1).hand().size());
    }

    @Test
    void rejectsOutOfTurnAndIncompatibleCardsWithoutChangingTheHand() {
        UnoGame game = twoPlayerGame(
                card(CardColor.BLUE, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.GREEN, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        assertEquals("not_your_turn", game.playCard(2, 1, null, false).code());
        assertEquals("card_not_playable", game.playCard(1, 1, null, false).code());
        assertEquals(2, game.viewFor(1).hand().size());
        assertEquals(1, game.viewFor(1).currentPlayerId());
    }

    @Test
    void enforcesWildDrawFourRestriction() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.WILD, CardValue.WILD_DRAW_FOUR), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        GameResult result = game.playCard(1, 2, CardColor.BLUE, false);

        assertFalse(result.accepted());
        assertEquals("wild_draw_four_not_allowed", result.code());
    }

    @Test
    void drawTwoPenalizesAndSkipsTheNextPlayer() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.DRAW_TWO), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.BLUE, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        assertTrue(game.playCard(1, 1, null, true).accepted());

        assertEquals(4, game.viewFor(2).players().get(1).cardCount());
        assertEquals(1, game.viewFor(1).currentPlayerId());
    }

    @Test
    void finishesWhenAPlayerUsesTheLastCard() {
        UnoGame game = twoPlayerGame(
                card(CardColor.RED, CardValue.FIVE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.RED, CardValue.SEVEN), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.RED, CardValue.NINE));

        game.playCard(1, 1, null, true);
        game.drawCard(2);
        GameResult win = game.playCard(1, 1, null, false);

        assertTrue(win.accepted());
        assertEquals(GameStatus.FINISHED, game.status());
        assertEquals(1, game.viewFor(1).winnerId());
        assertNull(game.viewFor(1).currentPlayerId());
    }

    @Test
    void movesToTheCorrectPlayerWhenTheCurrentPlayerDisconnects() {
        UnoGame game = threePlayerGame();
        game.drawCard(1);
        game.drawCard(2);
        assertEquals(3, game.viewFor(1).currentPlayerId());

        game.disconnect(3);

        assertEquals(1, game.viewFor(1).currentPlayerId());
    }

    @Test
    void startsWhenTheOnlyUnreadyLobbyPlayerDisconnects() {
        List<Card> cards = new ArrayList<>(List.of(
                card(CardColor.RED, CardValue.ONE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.RED, CardValue.TWO), card(CardColor.YELLOW, CardValue.TWO),
                card(CardColor.BLUE, CardValue.NINE)));
        addPenaltyCards(cards);
        UnoGame game = new UnoGame(CardDeck.ordered(cards), 2);
        game.join(1, "Player 1");
        game.join(2, "Player 2");
        game.join(3, "Player 3");
        game.ready(1);
        game.ready(2);

        game.disconnect(3);

        assertEquals(GameStatus.IN_PROGRESS, game.status());
        assertEquals(1, game.viewFor(1).currentPlayerId());
    }

    private UnoGame twoPlayerGame(Card playerOneFirst, Card playerTwoFirst,
                                  Card playerOneSecond, Card playerTwoSecond, Card topCard) {
        List<Card> cards = new ArrayList<>(List.of(
                playerOneFirst, playerTwoFirst, playerOneSecond, playerTwoSecond, topCard));
        addPenaltyCards(cards);
        UnoGame game = new UnoGame(CardDeck.ordered(cards), 2);
        joinAndReady(game, 2);
        return game;
    }

    private UnoGame threePlayerGame() {
        List<Card> cards = new ArrayList<>(List.of(
                card(CardColor.RED, CardValue.ONE), card(CardColor.YELLOW, CardValue.ONE),
                card(CardColor.GREEN, CardValue.ONE), card(CardColor.RED, CardValue.TWO),
                card(CardColor.YELLOW, CardValue.TWO), card(CardColor.GREEN, CardValue.TWO),
                card(CardColor.BLUE, CardValue.NINE)));
        addPenaltyCards(cards);
        UnoGame game = new UnoGame(CardDeck.ordered(cards), 2);
        joinAndReady(game, 3);
        return game;
    }

    private void joinAndReady(UnoGame game, int playerCount) {
        for (int id = 1; id <= playerCount; id++) {
            assertTrue(game.join(id, "Player " + id).accepted());
        }
        for (int id = 1; id <= playerCount; id++) {
            assertTrue(game.ready(id).accepted());
        }
        assertEquals(GameStatus.IN_PROGRESS, game.status());
    }

    private void addPenaltyCards(List<Card> cards) {
        cards.add(card(CardColor.BLUE, CardValue.ONE));
        cards.add(card(CardColor.BLUE, CardValue.TWO));
        cards.add(card(CardColor.BLUE, CardValue.THREE));
        cards.add(card(CardColor.BLUE, CardValue.FOUR));
        cards.add(card(CardColor.GREEN, CardValue.FIVE));
        cards.add(card(CardColor.GREEN, CardValue.SIX));
    }

    private Card card(CardColor color, CardValue value) {
        return new Card(color, value);
    }
}
