package com.github.diogobelotto.uno.server.network;

import com.github.diogobelotto.uno.protocol.ClientMessage;
import com.github.diogobelotto.uno.protocol.ServerMessage;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

final class ServerConsole {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final boolean USE_COLOR = System.console() != null && System.getenv("NO_COLOR") == null;
    private static final String RESET = "\u001B[0m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String CYAN = "\u001B[36m";
    private static final String RED = "\u001B[31m";

    private ServerConsole() {
    }

    static void started(int port) {
        log("SERVIDOR", GREEN, "Escutando na porta " + port + ".");
    }

    static void stopped() {
        log("SERVIDOR", YELLOW, "Servidor encerrado.");
    }

    static void connected(int clientId, String remoteAddress) {
        log("CONEXAO", GREEN, "Cliente #" + clientId + " conectado de " + safe(remoteAddress) + ".");
    }

    static void disconnected(int clientId, String message) {
        log("CONEXAO", YELLOW, "Cliente #" + clientId + ": " + safe(message));
    }

    static void incoming(int clientId, ClientMessage message) {
        log("ENTRADA", CYAN, "Cliente #" + clientId + " -> " + describe(message));
    }

    static void accepted(int clientId, String message) {
        log("JOGO", BLUE, "Cliente #" + clientId + ": " + safe(message));
    }

    static void rejected(int clientId, String code, String message) {
        log("REJEITADA", YELLOW,
                "Cliente #" + clientId + " [" + safe(code) + "]: " + safe(message));
    }

    static void outgoing(int clientId, ServerMessage message) {
        log("SAIDA", MAGENTA, "Cliente #" + clientId + " <- " + describe(message));
    }

    static void connectionError(int clientId, String message) {
        log("ERRO", RED, "Cliente #" + clientId + ": " + safe(message));
    }

    private static String describe(ClientMessage message) {
        if (message == null || message.action() == null) {
            return "acao ausente";
        }
        return switch (message.action()) {
            case JOIN -> "JOIN nome=\"" + safe(message.name()) + "\"";
            case READY -> "READY";
            case PLAY_CARD -> "PLAY_CARD carta=" + message.cardIndex()
                    + " cor=" + message.chosenColor()
                    + " uno=" + Boolean.TRUE.equals(message.declaredUno());
            case DRAW_CARD -> "DRAW_CARD";
            case DECLARE_UNO -> "DECLARE_UNO";
            case CATCH_UNO -> "CATCH_UNO alvo=#" + message.targetPlayerId();
            case QUIT -> "QUIT";
        };
    }

    private static String describe(ServerMessage message) {
        String details = message.type() + (message.code() == null ? "" : " [" + safe(message.code()) + "]");
        if (message.message() != null) {
            details += " " + safe(message.message());
        }
        if (message.game() != null) {
            details += " | estado=" + message.game().status()
                    + " vez=" + message.game().currentPlayerId()
                    + " unoPendente=" + message.game().vulnerableUnoPlayerId()
                    + " vencedor=" + message.game().winnerId();
        }
        return details;
    }

    private static synchronized void log(String category, String color, String message) {
        String line = "[" + LocalTime.now().format(TIME_FORMAT) + "] [" + category + "] " + message;
        if (USE_COLOR) {
            System.out.println(color + line + RESET);
        } else {
            System.out.println(line);
        }
    }

    private static String safe(String value) {
        if (value == null) {
            return "null";
        }
        StringBuilder sanitized = new StringBuilder(Math.min(value.length(), 120));
        for (int i = 0; i < value.length() && sanitized.length() < 120; i++) {
            char character = value.charAt(i);
            sanitized.append(Character.isISOControl(character) ? '?' : character);
        }
        return sanitized.toString();
    }
}
