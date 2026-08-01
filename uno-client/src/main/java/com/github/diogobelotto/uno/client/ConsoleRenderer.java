package com.github.diogobelotto.uno.client;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.protocol.GameStatus;
import com.github.diogobelotto.uno.protocol.GameView;
import com.github.diogobelotto.uno.protocol.PlayerView;
import com.github.diogobelotto.uno.protocol.ServerMessage;

final class ConsoleRenderer {
    void render(ServerMessage message) {
        if (!message.success()) {
            System.out.println("[ERRO " + message.code() + "] " + message.message());
            return;
        }
        if (message.message() != null && !message.message().isBlank()) {
            System.out.println("\n" + message.message());
        }
        if (message.game() != null) {
            renderGame(message.game());
        }
    }

    private void renderGame(GameView game) {
        System.out.println("----------------------------------------");
        System.out.println("Estado: " + statusName(game.status()));
        for (PlayerView player : game.players()) {
            String marker = player.id() == game.viewerId() ? " (voce)" : "";
            String turn = Integer.valueOf(player.id()).equals(game.currentPlayerId()) ? " <- vez" : "";
            String uno = player.declaredUno() ? " [UNO]" : "";
            System.out.printf("#%d %s%s - %d cartas%s%s%n",
                    player.id(), player.name(), marker, player.cardCount(), uno, turn);
        }

        if (game.status() == GameStatus.LOBBY) {
            System.out.println("Comando: ready");
            return;
        }
        if (game.topCard() != null) {
            System.out.println("Mesa: " + game.topCard().displayName()
                    + " | cor ativa: " + game.activeColor().displayName());
        }
        if (!game.hand().isEmpty()) {
            System.out.println("Sua mao:");
            for (int i = 0; i < game.hand().size(); i++) {
                Card card = game.hand().get(i);
                System.out.printf("  %d. %s%n", i + 1, card.displayName());
            }
        }
        if (game.vulnerableUnoPlayerId() != null) {
            if (game.vulnerableUnoPlayerId() == game.viewerId()) {
                System.out.println("Voce esqueceu o UNO: use 'uno' antes que outro jogador denuncie.");
            } else {
                System.out.println("UNO pendente: use 'catch " + game.vulnerableUnoPlayerId() + "'.");
            }
        }
        if (game.status() == GameStatus.IN_PROGRESS) {
            System.out.println("Comandos: play <carta> [cor] [uno] | draw | uno | catch <id> | quit");
        }
    }

    private String statusName(GameStatus status) {
        return switch (status) {
            case LOBBY -> "aguardando jogadores";
            case IN_PROGRESS -> "em andamento";
            case FINISHED -> "finalizada";
        };
    }
}
