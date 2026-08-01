package com.github.diogobelotto.uno.protocol;

import com.github.diogobelotto.uno.model.CardColor;

public record ClientMessage(
        ClientAction action,
        String name,
        Integer cardIndex,
        CardColor chosenColor,
        Boolean declaredUno,
        Integer targetPlayerId
) {
    public static ClientMessage join(String name) {
        return new ClientMessage(ClientAction.JOIN, name, null, null, null, null);
    }

    public static ClientMessage ready() {
        return new ClientMessage(ClientAction.READY, null, null, null, null, null);
    }

    public static ClientMessage play(int cardIndex, CardColor chosenColor, boolean declaredUno) {
        return new ClientMessage(ClientAction.PLAY_CARD, null, cardIndex, chosenColor, declaredUno, null);
    }

    public static ClientMessage draw() {
        return new ClientMessage(ClientAction.DRAW_CARD, null, null, null, null, null);
    }

    public static ClientMessage declareUno() {
        return new ClientMessage(ClientAction.DECLARE_UNO, null, null, null, null, null);
    }

    public static ClientMessage catchUno(int targetPlayerId) {
        return new ClientMessage(ClientAction.CATCH_UNO, null, null, null, null, targetPlayerId);
    }

    public static ClientMessage quit() {
        return new ClientMessage(ClientAction.QUIT, null, null, null, null, null);
    }
}
