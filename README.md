# Uno

Jogo multiplayer de Uno para terminal, implementado em Java 21 com uma arquitetura cliente-servidor.
O servidor e a unica autoridade sobre cartas, turnos, penalidades e resultado da partida.

## Requisitos

- JDK 21 ou superior.
- Conexao com a internet apenas na primeira execucao do Maven Wrapper.

Nao e necessario instalar Maven ou usar uma IDE.

## Estrutura

```text
uno-common/  modelos de cartas, comandos e protocolo JSON
uno-server/  motor do jogo e servidor TCP
uno-client/  interface de terminal
```

## Compilar e testar

No Windows:

```powershell
.\mvnw.cmd clean verify
```

Encerre processos do servidor e do cliente antes de executar `clean verify`. O Windows nao permite
substituir os JARs enquanto eles estao sendo executados. Para rodar somente os testes com uma
partida aberta, use `.\mvnw.cmd test`.

No Linux ou macOS:

```bash
./mvnw clean verify
```

O build gera dois executaveis:

```text
uno-server/target/uno-server.jar
uno-client/target/uno-client.jar
```

## Executar

Inicie o servidor:

```powershell
java -jar uno-server\target\uno-server.jar
```

Abra de dois a quatro terminais e inicie um cliente em cada um:

```powershell
java -jar uno-client\target\uno-client.jar
```

O servidor usa a porta `6789` por padrao. Uma porta diferente pode ser passada como argumento:

```powershell
java -jar uno-server\target\uno-server.jar 7000
java -jar uno-client\target\uno-client.jar localhost 7000
```

O console do servidor exibe em tempo real conexoes, comandos recebidos, acoes aceitas ou
rejeitadas, compras, jogadas, declaracoes e denuncias de UNO, desconexoes e mensagens enviadas
aos clientes. As cartas presentes nas maos nao sao escritas nos logs.

## Comandos

```text
ready
play 2
play 2 uno
play 2 azul uno
draw
uno
catch 3
quit
```

- `play 2 uno` joga a segunda carta e declara UNO na mesma operacao.
- `uno` tenta declarar UNO depois da jogada, caso nenhum oponente tenha denunciado antes.
- `catch 3` denuncia especificamente o jogador de ID 3.

## Regras adotadas

- Partidas possuem de dois a quatro jogadores.
- Cada jogador recebe sete cartas.
- Comprar uma carta encerra o turno.
- Nao existe empilhamento de `+2` ou `+4`.
- O `+4` so pode ser jogado quando nao existe na mao uma carta da cor ativa.
- Com dois jogadores, inverter a ordem funciona como pular o adversario.
- Quem fica com uma carta sem declarar UNO pode ser denunciado e compra duas cartas.
- A janela de denuncia termina quando a proxima jogada ou compra valida e processada.
- Se dois comandos competirem, vale a ordem atomica em que o servidor os processar.

## Protocolo e concorrencia

Cliente e servidor trocam uma mensagem JSON por linha usando UTF-8. As conexoes podem ler em
paralelo, mas todos os comandos do jogo passam por uma unica fila no servidor. Isso torna a ordem das jogadas deterministica e impede que o cliente altere a propria mao ou execute uma acao fora do turno.

## Testes

A suite cobre:

- composicao e reciclagem do baralho;
- compatibilidade entre cartas;
- serializacao do protocolo;
- validacao de turno e de jogada;
- restricao do `+4`;
- efeitos de cartas especiais;
- vitoria e desconexao;
- declaracao, denuncia, penalidade e encerramento da janela de UNO;
- comunicacao TCP e rejeicao de mensagens invalidas.
