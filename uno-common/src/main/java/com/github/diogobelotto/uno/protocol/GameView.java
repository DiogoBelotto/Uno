package com.github.diogobelotto.uno.protocol;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.model.CardColor;

import java.util.List;

public record GameView(
        GameStatus status,
        int viewerId,
        Integer currentPlayerId,
        Card topCard,
        CardColor activeColor,
        List<Card> hand,
        List<PlayerView> players,
        Integer vulnerableUnoPlayerId,
        Integer winnerId
) {
    public GameView {
        hand = hand == null ? List.of() : List.copyOf(hand);
        players = players == null ? List.of() : List.copyOf(players);
    }
}
