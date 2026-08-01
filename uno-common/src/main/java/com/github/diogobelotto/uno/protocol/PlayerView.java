package com.github.diogobelotto.uno.protocol;

public record PlayerView(
        int id,
        String name,
        int cardCount,
        boolean ready,
        boolean connected,
        boolean declaredUno
) {
}
