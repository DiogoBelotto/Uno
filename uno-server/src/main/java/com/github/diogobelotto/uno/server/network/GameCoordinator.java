package com.github.diogobelotto.uno.server.network;

import com.github.diogobelotto.uno.protocol.ClientAction;
import com.github.diogobelotto.uno.protocol.ClientMessage;
import com.github.diogobelotto.uno.protocol.ServerMessage;
import com.github.diogobelotto.uno.server.game.GameResult;
import com.github.diogobelotto.uno.server.game.UnoGame;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

final class GameCoordinator implements AutoCloseable {
    private final UnoGame game;
    private final Map<Integer, ClientSession> sessions = new ConcurrentHashMap<>();
    private final AtomicBoolean closed = new AtomicBoolean();
    private final ExecutorService commandExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "uno-game-engine");
        thread.setDaemon(true);
        return thread;
    });

    GameCoordinator(UnoGame game) {
        this.game = game;
    }

    void register(ClientSession session) {
        if (closed.get()) {
            session.close();
            return;
        }
        sessions.put(session.id(), session);
    }

    void handle(ClientSession session, ClientMessage message) {
        execute(() -> process(session, message));
    }

    void disconnect(ClientSession session) {
        execute(() -> {
            if (!sessions.remove(session.id(), session)) {
                return;
            }
            GameResult result = game.disconnect(session.id());
            ServerConsole.disconnected(session.id(), result.message());
            broadcastState(result.message());
        });
    }

    private void execute(Runnable command) {
        if (closed.get()) {
            return;
        }
        try {
            commandExecutor.execute(command);
        } catch (RejectedExecutionException ignored) {
            // Shutdown won the race with a connection thread.
        }
    }

    private void process(ClientSession session, ClientMessage message) {
        ServerConsole.incoming(session.id(), message);
        if (message == null || message.action() == null) {
            ServerConsole.rejected(session.id(), "missing_action", "A mensagem nao informa uma acao.");
            session.send(ServerMessage.error("missing_action", "A mensagem nao informa uma acao."));
            return;
        }

        ClientAction action = message.action();
        GameResult result = switch (action) {
            case JOIN -> game.join(session.id(), message.name());
            case READY -> game.ready(session.id());
            case PLAY_CARD -> game.playCard(session.id(), message.cardIndex(), message.chosenColor(),
                    Boolean.TRUE.equals(message.declaredUno()));
            case DRAW_CARD -> game.drawCard(session.id());
            case DECLARE_UNO -> game.declareUno(session.id());
            case CATCH_UNO -> game.catchUno(session.id(), message.targetPlayerId());
            case QUIT -> game.disconnect(session.id());
        };

        if (!result.accepted()) {
            ServerConsole.rejected(session.id(), result.code(), result.message());
            session.send(ServerMessage.error(result.code(), result.message()));
            return;
        }

        ServerConsole.accepted(session.id(), result.message());

        if (action == ClientAction.QUIT) {
            sessions.remove(session.id(), session);
            session.send(ServerMessage.info(result.message()));
            session.close();
        }
        broadcastState(result.message());
    }

    private void broadcastState(String message) {
        for (ClientSession session : sessions.values()) {
            if (game.hasPlayer(session.id())) {
                session.send(ServerMessage.state(message, game.viewFor(session.id())));
            }
        }
    }

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        sessions.values().forEach(ClientSession::close);
        sessions.clear();
        commandExecutor.shutdownNow();
    }
}
