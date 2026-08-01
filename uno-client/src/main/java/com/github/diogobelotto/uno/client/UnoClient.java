package com.github.diogobelotto.uno.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.github.diogobelotto.uno.model.CardColor;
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
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicBoolean;

final class UnoClient implements AutoCloseable {
    private final Socket socket;
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final ConsoleRenderer renderer = new ConsoleRenderer();
    private final AtomicBoolean running = new AtomicBoolean(true);

    UnoClient(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setTcpNoDelay(true);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
    }

    void run() {
        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            ServerMessage connected = readMessage();
            if (connected == null) {
                return;
            }
            renderer.render(connected);
            if (!join(scanner)) {
                return;
            }

            Thread.ofVirtual().name("uno-server-listener").start(this::listen);
            printHelp();
            while (running.get() && scanner.hasNextLine()) {
                handleInput(scanner.nextLine());
            }
        } catch (IOException exception) {
            if (running.get()) {
                System.err.println("Conexao com o servidor encerrada: " + exception.getMessage());
            }
        } finally {
            close();
        }
    }

    private boolean join(Scanner scanner) throws IOException {
        while (running.get()) {
            System.out.print("Nome do jogador: ");
            System.out.flush();
            if (!scanner.hasNextLine()) {
                return false;
            }

            String name = scanner.nextLine().strip();
            if (name.isEmpty()) {
                System.out.println("O nome nao pode ficar vazio.");
                continue;
            }

            send(ClientMessage.join(name));
            ServerMessage response = readMessage();
            if (response == null) {
                return false;
            }
            renderer.render(response);
            if (response.success() && response.game() != null
                    && response.game().players().stream().anyMatch(player -> player.id() == response.game().viewerId())) {
                return true;
            }
        }
        return false;
    }

    private ServerMessage readMessage() throws IOException {
        String line = reader.readLine();
        return line == null ? null : JsonLineProtocol.decode(line, ServerMessage.class);
    }

    private void listen() {
        try {
            String line;
            while (running.get() && (line = reader.readLine()) != null) {
                renderer.render(JsonLineProtocol.decode(line, ServerMessage.class));
            }
        } catch (IOException exception) {
            if (running.get()) {
                System.err.println("Conexao com o servidor encerrada: " + exception.getMessage());
            }
        } finally {
            running.set(false);
        }
    }

    private void handleInput(String input) {
        String trimmed = input.strip();
        if (trimmed.isEmpty()) {
            return;
        }
        String[] parts = trimmed.split("\\s+");
        try {
            switch (parts[0].toLowerCase()) {
                case "ready", "pronto" -> send(ClientMessage.ready());
                case "draw", "pescar" -> send(ClientMessage.draw());
                case "uno" -> send(ClientMessage.declareUno());
                case "catch", "pegar" -> send(ClientMessage.catchUno(requiredNumber(parts, 1)));
                case "play", "jogar" -> send(parsePlay(parts));
                case "help", "ajuda" -> printHelp();
                case "quit", "sair" -> {
                    send(ClientMessage.quit());
                    running.set(false);
                }
                default -> System.out.println("Comando desconhecido. Use 'help'.");
            }
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private ClientMessage parsePlay(String[] parts) {
        int cardIndex = requiredNumber(parts, 1);
        CardColor color = null;
        boolean declaredUno = false;
        for (int i = 2; i < parts.length; i++) {
            if (parts[i].equalsIgnoreCase("uno")) {
                declaredUno = true;
                continue;
            }
            CardColor parsedColor = CardColor.fromInput(parts[i]);
            if (parsedColor == null || color != null) {
                throw new IllegalArgumentException("Uso: play <carta> [azul|verde|amarelo|vermelho] [uno]");
            }
            color = parsedColor;
        }
        return ClientMessage.play(cardIndex, color, declaredUno);
    }

    private int requiredNumber(String[] parts, int index) {
        if (parts.length <= index) {
            throw new IllegalArgumentException("O comando precisa de um numero.");
        }
        try {
            return Integer.parseInt(parts[index]);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Numero invalido: " + parts[index]);
        }
    }

    private synchronized void send(ClientMessage message) {
        if (!running.get()) {
            return;
        }
        try {
            writer.write(JsonLineProtocol.encode(message));
            writer.newLine();
            writer.flush();
        } catch (IOException exception) {
            System.err.println("Nao foi possivel enviar a mensagem: " + exception.getMessage());
            running.set(false);
        }
    }

    private void printHelp() {
        System.out.println("Comandos disponiveis:");
        System.out.println("  ready                         confirma que voce esta pronto");
        System.out.println("  play 2                       joga a carta 2");
        System.out.println("  play 2 uno                   joga e declara UNO atomicamente");
        System.out.println("  play 2 azul uno              joga um curinga, escolhe azul e declara UNO");
        System.out.println("  draw                          compra uma carta e encerra o turno");
        System.out.println("  uno                           declara UNO depois da jogada, se ainda houver tempo");
        System.out.println("  catch 3                       denuncia o jogador 3 por nao declarar UNO");
        System.out.println("  quit                          sai da partida");
    }

    @Override
    public void close() {
        if (!running.getAndSet(false) && socket.isClosed()) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            // The socket is already closed.
        }
    }
}
