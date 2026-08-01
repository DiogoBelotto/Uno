package com.github.diogobelotto.uno.server.network;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.diogobelotto.uno.protocol.ClientMessage;
import com.github.diogobelotto.uno.protocol.JsonLineProtocol;
import com.github.diogobelotto.uno.protocol.ServerMessage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

final class ClientSession implements Runnable, AutoCloseable {
    private static final int MAX_MESSAGE_LENGTH = 16_384;

    private final int id;
    private final Socket socket;
    private final GameCoordinator coordinator;
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final AtomicBoolean closed = new AtomicBoolean();

    ClientSession(int id, Socket socket, GameCoordinator coordinator) throws IOException {
        this.id = id;
        this.socket = socket;
        this.coordinator = coordinator;
        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    int id() {
        return id;
    }

    @Override
    public void run() {
        try {
            send(ServerMessage.connected(id));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                if (line.length() > MAX_MESSAGE_LENGTH) {
                    ServerConsole.rejected(id, "message_too_large", "A mensagem excede o limite permitido.");
                    send(ServerMessage.error("message_too_large", "A mensagem excede o limite permitido."));
                    continue;
                }
                try {
                    coordinator.handle(this, JsonLineProtocol.decode(line, ClientMessage.class));
                } catch (JsonProcessingException exception) {
                    ServerConsole.rejected(id, "invalid_message", "Mensagem JSON invalida.");
                    send(ServerMessage.error("invalid_message", "Mensagem JSON invalida."));
                }
            }
        } catch (IOException exception) {
            if (!closed.get()) {
                ServerConsole.connectionError(id, exception.getMessage());
            }
        } finally {
            coordinator.disconnect(this);
            close();
        }
    }

    synchronized void send(ServerMessage message) {
        if (closed.get()) {
            return;
        }
        try {
            writer.write(JsonLineProtocol.encode(message));
            writer.newLine();
            writer.flush();
            ServerConsole.outgoing(id, message);
        } catch (IOException exception) {
            ServerConsole.connectionError(id, exception.getMessage());
            close();
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // The connection is already being closed.
        }
    }
}
