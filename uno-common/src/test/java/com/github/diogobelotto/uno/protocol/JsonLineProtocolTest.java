package com.github.diogobelotto.uno.protocol;

import com.github.diogobelotto.uno.model.CardColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JsonLineProtocolTest {
    @Test
    void roundTripsAPlayCommand() throws Exception {
        ClientMessage original = ClientMessage.play(3, CardColor.BLUE, true);

        String json = JsonLineProtocol.encode(original);
        ClientMessage decoded = JsonLineProtocol.decode(json, ClientMessage.class);

        assertEquals(original, decoded);
    }
}
