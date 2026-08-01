package com.github.diogobelotto.uno.server;

import com.github.diogobelotto.uno.server.network.UnoServer;

public final class ServerMain {
    private static final int DEFAULT_PORT = 6789;

    private ServerMain() {
    }

    public static void main(String[] args) {
        int port = parsePort(args);
        try (UnoServer server = new UnoServer(port)) {
            server.run();
        } catch (Exception exception) {
            System.err.println("Falha ao executar o servidor: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static int parsePort(String[] args) {
        String configuredPort = args.length > 0 ? args[0] : System.getenv("UNO_PORT");
        if (configuredPort == null || configuredPort.isBlank()) {
            return DEFAULT_PORT;
        }
        try {
            int port = Integer.parseInt(configuredPort);
            if (port < 1 || port > 65_535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Porta invalida: " + configuredPort);
        }
    }
}
