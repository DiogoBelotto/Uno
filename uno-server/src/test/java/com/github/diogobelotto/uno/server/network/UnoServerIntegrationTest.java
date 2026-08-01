package com.github.diogobelotto.uno.server.network;

import com.github.diogobelotto.uno.protocol.ClientMessage;
import com.github.diogobelotto.uno.protocol.JsonLineProtocol;
import com.github.diogobelotto.uno.protocol.MessageType;
import com.github.diogobelotto.uno.protocol.ServerMessage;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class UnoServerIntegrationTest {
    @Test
    void acceptsJsonCommandsAndRejectsMalformedMessages() throws Exception {
        UnoServer server = new UnoServer(0);
        Thread serverThread = Thread.ofVirtual().start(() -> {
            try {
                server.run();
            } catch (Exception ignored) {
                // Closing the test server interrupts accept().
            }
        });
        try {
            try (Socket socket = new Socket("localhost", server.port());
                 BufferedReader reader = new BufferedReader(new InputStreamReader(
                         socket.getInputStream(), StandardCharsets.UTF_8));
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                         socket.getOutputStream(), StandardCharsets.UTF_8))) {
                socket.setSoTimeout(2_000);

                ServerMessage connected = decode(reader.readLine());
                assertEquals(MessageType.CONNECTED, connected.type());

                write(writer, "{invalid-json");
                ServerMessage error = decode(reader.readLine());
                assertEquals(MessageType.ERROR, error.type());
                assertEquals("invalid_message", error.code());

                write(writer, JsonLineProtocol.encode(ClientMessage.join("Integration")));
                ServerMessage state = decode(reader.readLine());
                assertEquals(MessageType.STATE, state.type());
                assertNotNull(state.game());
                assertEquals("Integration", state.game().players().getFirst().name());
            }
        } finally {
            server.close();
            serverThread.join(2_000);
        }
    }

    private void write(BufferedWriter writer, String line) throws Exception {
        writer.write(line);
        writer.newLine();
        writer.flush();
    }

    private ServerMessage decode(String line) throws Exception {
        return JsonLineProtocol.decode(line, ServerMessage.class);
    }
}
