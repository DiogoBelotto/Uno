package com.github.diogobelotto.uno.server.game;

public record GameResult(boolean accepted, String code, String message) {
    public static GameResult accepted(String message) {
        return new GameResult(true, null, message);
    }

    public static GameResult rejected(String code, String message) {
        return new GameResult(false, code, message);
    }
}
