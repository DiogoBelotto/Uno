package com.github.diogobelotto.uno.client;

public final class ClientMain {
    private static final String DEFAULT_HOST = "localhost";
    private static final int DEFAULT_PORT = 6789;

    private ClientMain() {
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1 ? parsePort(args[1]) : DEFAULT_PORT;
        try (UnoClient client = new UnoClient(host, port)) {
            client.run();
        } catch (Exception exception) {
            System.err.println("Falha ao executar o cliente: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65_535) {
                throw new NumberFormatException();
            }
            return port;
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Porta invalida: " + value);
        }
    }
}
