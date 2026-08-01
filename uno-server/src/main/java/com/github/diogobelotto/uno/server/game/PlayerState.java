package com.github.diogobelotto.uno.server.game;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.protocol.PlayerView;

import java.util.ArrayList;
import java.util.List;

final class PlayerState {
    private final int id;
    private final String name;
    private final List<Card> hand = new ArrayList<>();
    private boolean ready;
    private boolean connected = true;
    private boolean declaredUno;

    PlayerState(int id, String name) {
        this.id = id;
        this.name = name;
    }

    int id() {
        return id;
    }

    String name() {
        return name;
    }

    List<Card> hand() {
        return hand;
    }

    boolean ready() {
        return ready;
    }

    void ready(boolean ready) {
        this.ready = ready;
    }

    boolean connected() {
        return connected;
    }

    void connected(boolean connected) {
        this.connected = connected;
    }

    boolean declaredUno() {
        return declaredUno;
    }

    void declaredUno(boolean declaredUno) {
        this.declaredUno = declaredUno;
    }

    PlayerView toView() {
        return new PlayerView(id, name, hand.size(), ready, connected, declaredUno);
    }
}
