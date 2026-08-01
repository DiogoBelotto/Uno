package com.github.diogobelotto.uno.server.network;

import com.github.diogobelotto.uno.server.game.UnoGame;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

public final class UnoServer implements AutoCloseable {
    private final ServerSocket serverSocket;
    private final GameCoordinator coordinator;
    private final AtomicInteger nextClientId = new AtomicInteger(1);

    public UnoServer(int port) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.coordinator = new GameCoordinator(new UnoGame());
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    public void run() throws IOException {
        ServerConsole.started(port());
        while (!serverSocket.isClosed()) {
            Socket socket = serverSocket.accept();
            socket.setTcpNoDelay(true);
            int clientId = nextClientId.getAndIncrement();
            ServerConsole.connected(clientId, socket.getRemoteSocketAddress().toString());
            try {
                ClientSession session = new ClientSession(clientId, socket, coordinator);
                coordinator.register(session);
                Thread.ofVirtual().name("uno-client-" + clientId).start(session);
            } catch (IOException exception) {
                socket.close();
                throw exception;
            }
        }
    }

    @Override
    public void close() {
        coordinator.close();
        try {
            serverSocket.close();
        } catch (IOException ignored) {
            // The server socket is already closed.
        }
        ServerConsole.stopped();
    }
}
