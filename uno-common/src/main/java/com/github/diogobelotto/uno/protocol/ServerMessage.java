package com.github.diogobelotto.uno.protocol;

public record ServerMessage(
        MessageType type,
        boolean success,
        String code,
        String message,
        GameView game
) {
    public static ServerMessage connected(int playerId) {
        return new ServerMessage(MessageType.CONNECTED, true, null,
                "Conectado como jogador " + playerId + ".", null);
    }

    public static ServerMessage state(String message, GameView game) {
        return new ServerMessage(MessageType.STATE, true, null, message, game);
    }

    public static ServerMessage info(String message) {
        return new ServerMessage(MessageType.INFO, true, null, message, null);
    }

    public static ServerMessage error(String code, String message) {
        return new ServerMessage(MessageType.ERROR, false, code, message, null);
    }
}
