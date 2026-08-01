package com.github.diogobelotto.uno.server.game;

import com.github.diogobelotto.uno.model.Card;
import com.github.diogobelotto.uno.model.CardColor;
import com.github.diogobelotto.uno.model.CardValue;
import com.github.diogobelotto.uno.protocol.GameStatus;
import com.github.diogobelotto.uno.protocol.GameView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class UnoGame {
    public static final int MIN_PLAYERS = 2;
    public static final int MAX_PLAYERS = 4;
    public static final int UNO_PENALTY = 2;

    private final Map<Integer, PlayerState> players = new LinkedHashMap<>();
    private final List<Integer> turnOrder = new ArrayList<>();
    private final CardDeck deck;
    private final int initialHandSize;

    private GameStatus status = GameStatus.LOBBY;
    private int currentPlayerIndex;
    private int direction = 1;
    private CardColor activeColor;
    private Integer vulnerableUnoPlayerId;
    private Integer winnerId;

    public UnoGame() {
        this(CardDeck.standard(new Random()), 7);
    }

    UnoGame(CardDeck deck, int initialHandSize) {
        this.deck = deck;
        this.initialHandSize = initialHandSize;
    }

    public GameResult join(int playerId, String rawName) {
        if (status != GameStatus.LOBBY) {
            return GameResult.rejected("game_already_started", "A partida ja comecou.");
        }
        if (players.containsKey(playerId)) {
            return GameResult.rejected("already_joined", "Este cliente ja entrou na partida.");
        }
        if (players.size() >= MAX_PLAYERS) {
            return GameResult.rejected("game_full", "A partida ja possui quatro jogadores.");
        }
        String name = rawName == null ? "" : rawName.strip();
        if (name.isEmpty() || name.length() > 24) {
            return GameResult.rejected("invalid_name", "O nome deve possuir entre 1 e 24 caracteres.");
        }
        boolean duplicateName = players.values().stream()
                .anyMatch(player -> player.name().equalsIgnoreCase(name));
        if (duplicateName) {
            return GameResult.rejected("duplicate_name", "Este nome ja esta em uso.");
        }
        players.put(playerId, new PlayerState(playerId, name));
        return GameResult.accepted(name + " entrou na partida.");
    }

    public GameResult ready(int playerId) {
        PlayerState player = player(playerId);
        if (player == null) {
            return notJoined();
        }
        if (status != GameStatus.LOBBY) {
            return GameResult.rejected("game_already_started", "A partida ja comecou.");
        }
        if (player.ready()) {
            return GameResult.rejected("already_ready", "Voce ja esta pronto.");
        }
        player.ready(true);
        if (players.size() >= MIN_PLAYERS && players.values().stream().allMatch(PlayerState::ready)) {
            start();
            return GameResult.accepted("Todos estao prontos. A partida comecou.");
        }
        return GameResult.accepted(player.name() + " esta pronto.");
    }

    public GameResult playCard(int playerId, Integer oneBasedCardIndex, CardColor chosenColor, boolean declaredUno) {
        GameResult turnValidation = validateTurn(playerId);
        if (turnValidation != null) {
            return turnValidation;
        }
        PlayerState player = player(playerId);
        if (oneBasedCardIndex == null || oneBasedCardIndex < 1 || oneBasedCardIndex > player.hand().size()) {
            return GameResult.rejected("invalid_card_index", "A posicao da carta nao existe na sua mao.");
        }

        Card card = player.hand().get(oneBasedCardIndex - 1);
        if (!card.canPlayOn(deck.topCard(), activeColor)) {
            return GameResult.rejected("card_not_playable", "A carta nao combina com a cor ou valor da mesa.");
        }
        if (card.value().isWild() && (chosenColor == null || chosenColor == CardColor.WILD)) {
            return GameResult.rejected("color_required", "Escolha uma cor ao jogar um curinga.");
        }
        if (!card.value().isWild() && chosenColor != null) {
            return GameResult.rejected("unexpected_color", "A escolha de cor so e valida para curingas.");
        }
        if (card.value() == CardValue.WILD_DRAW_FOUR && hasCardOfColor(player, activeColor, oneBasedCardIndex - 1)) {
            return GameResult.rejected("wild_draw_four_not_allowed",
                    "O +4 so pode ser jogado quando voce nao possui a cor ativa.");
        }

        expireUnoWindow();
        player.hand().remove(oneBasedCardIndex - 1);
        deck.discard(card);
        activeColor = card.value().isWild() ? chosenColor : card.color();

        if (player.hand().isEmpty()) {
            player.declaredUno(false);
            vulnerableUnoPlayerId = null;
            winnerId = playerId;
            status = GameStatus.FINISHED;
            return GameResult.accepted(player.name() + " venceu a partida.");
        }

        updateUnoStateAfterPlay(player, declaredUno);
        applyCardEffect(card);
        return GameResult.accepted(player.name() + " jogou " + card.displayName() + ".");
    }

    public GameResult drawCard(int playerId) {
        GameResult turnValidation = validateTurn(playerId);
        if (turnValidation != null) {
            return turnValidation;
        }
        expireUnoWindow();
        PlayerState player = player(playerId);
        drawCards(player, 1);
        advance(1);
        return GameResult.accepted(player.name() + " comprou uma carta.");
    }

    public GameResult declareUno(int playerId) {
        PlayerState player = player(playerId);
        if (player == null) {
            return notJoined();
        }
        if (status != GameStatus.IN_PROGRESS || !Integer.valueOf(playerId).equals(vulnerableUnoPlayerId)
                || player.hand().size() != 1) {
            return GameResult.rejected("uno_not_available", "Nao ha uma declaracao de UNO pendente para voce.");
        }
        player.declaredUno(true);
        vulnerableUnoPlayerId = null;
        return GameResult.accepted(player.name() + " declarou UNO a tempo.");
    }

    public GameResult catchUno(int challengerId, Integer targetPlayerId) {
        PlayerState challenger = player(challengerId);
        if (challenger == null) {
            return notJoined();
        }
        if (status != GameStatus.IN_PROGRESS) {
            return GameResult.rejected("game_not_running", "A partida nao esta em andamento.");
        }
        if (targetPlayerId == null || targetPlayerId == challengerId) {
            return GameResult.rejected("invalid_uno_target", "Informe outro jogador como alvo.");
        }
        PlayerState target = player(targetPlayerId);
        if (target == null || !targetPlayerId.equals(vulnerableUnoPlayerId)
                || target.declaredUno() || target.hand().size() != 1) {
            return GameResult.rejected("uno_catch_missed", "Esse jogador nao pode mais ser penalizado.");
        }
        drawCards(target, UNO_PENALTY);
        vulnerableUnoPlayerId = null;
        return GameResult.accepted(challenger.name() + " pegou " + target.name()
                + " sem declarar UNO. Penalidade: duas cartas.");
    }

    public GameResult disconnect(int playerId) {
        PlayerState player = player(playerId);
        if (player == null || !player.connected()) {
            return GameResult.accepted("Cliente desconectado.");
        }
        player.connected(false);
        player.declaredUno(false);
        if (Integer.valueOf(playerId).equals(vulnerableUnoPlayerId)) {
            vulnerableUnoPlayerId = null;
        }
        if (status == GameStatus.LOBBY) {
            players.remove(playerId);
            if (players.size() >= MIN_PLAYERS && players.values().stream().allMatch(PlayerState::ready)) {
                start();
                return GameResult.accepted(player.name() + " saiu. Os jogadores restantes iniciaram a partida.");
            }
            return GameResult.accepted(player.name() + " saiu da sala.");
        }
        if (status == GameStatus.IN_PROGRESS) {
            removeFromTurnOrder(playerId);
            if (turnOrder.size() == 1) {
                winnerId = turnOrder.getFirst();
                status = GameStatus.FINISHED;
                return GameResult.accepted(player(winnerId).name() + " venceu por desconexao.");
            }
        }
        return GameResult.accepted(player.name() + " desconectou.");
    }

    public GameView viewFor(int playerId) {
        PlayerState viewer = player(playerId);
        List<Card> hand = viewer == null ? List.of() : List.copyOf(viewer.hand());
        Integer currentPlayerId = status == GameStatus.IN_PROGRESS && !turnOrder.isEmpty()
                ? turnOrder.get(currentPlayerIndex) : null;
        return new GameView(
                status,
                playerId,
                currentPlayerId,
                deck.topCard(),
                activeColor,
                hand,
                players.values().stream().map(PlayerState::toView).toList(),
                vulnerableUnoPlayerId,
                winnerId
        );
    }

    public boolean hasPlayer(int playerId) {
        return players.containsKey(playerId);
    }

    public GameStatus status() {
        return status;
    }

    private void start() {
        turnOrder.clear();
        turnOrder.addAll(players.keySet());
        for (int round = 0; round < initialHandSize; round++) {
            for (Integer playerId : turnOrder) {
                player(playerId).hand().add(deck.draw());
            }
        }
        Card firstCard = deck.revealInitialNumberCard();
        activeColor = firstCard.color();
        currentPlayerIndex = 0;
        direction = 1;
        status = GameStatus.IN_PROGRESS;
    }

    private GameResult validateTurn(int playerId) {
        PlayerState player = player(playerId);
        if (player == null) {
            return notJoined();
        }
        if (status != GameStatus.IN_PROGRESS) {
            return GameResult.rejected("game_not_running", "A partida nao esta em andamento.");
        }
        if (turnOrder.get(currentPlayerIndex) != playerId) {
            return GameResult.rejected("not_your_turn", "Aguarde a sua vez.");
        }
        return null;
    }

    private void updateUnoStateAfterPlay(PlayerState player, boolean declaredUno) {
        if (player.hand().size() == 1) {
            player.declaredUno(declaredUno);
            vulnerableUnoPlayerId = declaredUno ? null : player.id();
        } else {
            player.declaredUno(false);
        }
    }

    private void applyCardEffect(Card card) {
        switch (card.value()) {
            case SKIP -> advance(2);
            case DRAW_TWO -> {
                PlayerState target = playerAtOffset(1);
                drawCards(target, 2);
                advance(2);
            }
            case REVERSE -> {
                direction *= -1;
                advance(turnOrder.size() == 2 ? 2 : 1);
            }
            case WILD_DRAW_FOUR -> {
                PlayerState target = playerAtOffset(1);
                drawCards(target, 4);
                advance(2);
            }
            default -> advance(1);
        }
    }

    private void drawCards(PlayerState player, int amount) {
        for (int i = 0; i < amount; i++) {
            player.hand().add(deck.draw());
        }
        player.declaredUno(false);
        if (Integer.valueOf(player.id()).equals(vulnerableUnoPlayerId)) {
            vulnerableUnoPlayerId = null;
        }
    }

    private PlayerState playerAtOffset(int offset) {
        int targetIndex = Math.floorMod(currentPlayerIndex + (direction * offset), turnOrder.size());
        return player(turnOrder.get(targetIndex));
    }

    private void advance(int positions) {
        currentPlayerIndex = Math.floorMod(currentPlayerIndex + (direction * positions), turnOrder.size());
    }

    private void expireUnoWindow() {
        if (vulnerableUnoPlayerId == null) {
            return;
        }
        PlayerState vulnerablePlayer = player(vulnerableUnoPlayerId);
        if (vulnerablePlayer != null) {
            vulnerablePlayer.declaredUno(false);
        }
        vulnerableUnoPlayerId = null;
    }

    private boolean hasCardOfColor(PlayerState player, CardColor color, int ignoredIndex) {
        for (int i = 0; i < player.hand().size(); i++) {
            Card candidate = player.hand().get(i);
            if (i != ignoredIndex && !candidate.value().isWild() && candidate.color() == color) {
                return true;
            }
        }
        return false;
    }

    private void removeFromTurnOrder(int playerId) {
        int removedIndex = turnOrder.indexOf(playerId);
        if (removedIndex < 0) {
            return;
        }
        boolean removedCurrentPlayer = removedIndex == currentPlayerIndex;
        turnOrder.remove(removedIndex);
        if (turnOrder.isEmpty()) {
            currentPlayerIndex = 0;
        } else if (removedIndex < currentPlayerIndex) {
            currentPlayerIndex--;
        } else if (removedCurrentPlayer) {
            currentPlayerIndex = direction > 0
                    ? Math.floorMod(removedIndex, turnOrder.size())
                    : Math.floorMod(removedIndex - 1, turnOrder.size());
        }
    }

    private PlayerState player(int playerId) {
        return players.get(playerId);
    }

    private GameResult notJoined() {
        return GameResult.rejected("not_joined", "Entre na partida antes de executar esta acao.");
    }
}
