# UNO (COMP 3100, Team 2)

Multiplayer UNO for 2 to 6 players over a local network, written in Java 17 with JavaFX 17. One player hosts; the others join with the host's IP address. The host can fill seats with AI players.

## Requirements

- JDK 17 or newer
- Maven 3.8 or newer, or IntelliJ IDEA (which bundles Maven). JavaFX is downloaded by Maven from `pom.xml`.
- For multiplayer: every computer on the same network, and TCP port 5000 allowed through the host's firewall.

## Run

**From IntelliJ IDEA:** open the project, let Maven finish importing, then open `src/main/java/uno/Launcher.java` and click the green Run arrow next to `main`.

**From a terminal:**

    mvn javafx:run

`Launcher` only calls `Main.main`. It exists because `Main` extends `javafx.application.Application`, and Java refuses to start an `Application` subclass directly when JavaFX is on the classpath ("JavaFX runtime components are missing"). A warning about an "unsupported JavaFX configuration" may appear in the console when using `Launcher`; it is harmless.

## Test

    mvn test

## Play

1. **Host:** Host Game, enter a name and the maximum players (2 to 6), click Create. Give the other players the Host IP shown at the top of the lobby. Add AI players if wanted, then click Start Game (needs at least 2 players).
2. **Join:** Join Game, enter a name and the host's IP (`localhost` if the host is on the same computer), click Connect, then wait for the host to start.
3. Press **Rules** on the main menu or during a match to see the rules.

Everyone must run the same build. Players on an older or newer version can join the lobby but are disconnected when the match starts, with a message saying the host runs a different version.

## Project layout

- `src/main/java/uno/model` – cards, deck, players and game rules
- `src/main/java/uno/controller` – screen controllers and the networking (host server, client connection, messages)
- `src/main/java/uno/view` – JavaFX screens (layout only; no event handlers)
- `src/test/java` – JUnit 5 tests
- `docs/` – requirements, design, project reports, code review logs and timeline
