
package uno.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the host's connection to one client: its ID and socket,
 * sending, receiving and closing.
 */
class ClientHandlerTest {

    private ServerSocket serverSocket;
    private ClientConnection client;
    private ClientHandler handler;
    private ExecutorService executor;

    @BeforeEach
    void setup() throws Exception {
        serverSocket = new ServerSocket(0);
        serverSocket.setSoTimeout(3000);
        executor = Executors.newSingleThreadExecutor();

        Future<ClientHandler> connection = executor.submit(() -> {
            Socket socket = serverSocket.accept();
            socket.setSoTimeout(3000);
            return new ClientHandler(1, socket);
        });

        client = new ClientConnection(
                "localhost", serverSocket.getLocalPort());

        handler = connection.get(3, TimeUnit.SECONDS);
    }

    @AfterEach
    void cleanup() throws IOException {
        if (handler != null) {
            handler.close();
        }

        if (client != null) {
            client.close();
        }

        if (serverSocket != null) {
            serverSocket.close();
        }

        if (executor != null) {
            executor.shutdownNow();
        }
    }

    /** Each handler keeps its assigned client ID. */
    @Test
    void clientId() {
        assertEquals(1, handler.getClientId());
    }

    /** The handler has an open socket for its client. */
    @Test
    void clientSocket() {
        assertNotNull(handler.getSocket());
        assertTrue(handler.getSocket().isConnected());
        assertFalse(handler.getSocket().isClosed());
    }

    /** The handler receives actions sent by the client. */
    @Test
    void handlerReceivesAction() throws Exception {
        client.send(PlayerAction.joinLobby("Ahmed"));

        Object message = handler.receive();

        assertInstanceOf(PlayerAction.class, message);

        PlayerAction action = (PlayerAction) message;

        assertEquals(ActionType.JOIN_LOBBY, action.getType());
        assertEquals("Ahmed", action.getPlayerName());
    }

    /** The handler sends a message back to the client. */
    @Test
    void handlerSendsMessage() throws Exception {
        handler.send("WELCOME");

        Future<Object> response =
                executor.submit(() -> client.receive());

        assertEquals("WELCOME",
                response.get(3, TimeUnit.SECONDS));
    }

    /** The handler receives several actions on one connection. */
    @Test
    void handlerReceivesMultipleActions() throws Exception {
        client.send(PlayerAction.joinLobby("Ahmed"));
        client.send(PlayerAction.drawCard());

        Object first = handler.receive();
        Object second = handler.receive();

        assertInstanceOf(PlayerAction.class, first);
        assertInstanceOf(PlayerAction.class, second);

        PlayerAction firstAction = (PlayerAction) first;
        PlayerAction secondAction = (PlayerAction) second;

        assertEquals(ActionType.JOIN_LOBBY,
                firstAction.getType());

        assertEquals(ActionType.DRAW_CARD,
                secondAction.getType());
    }

    /** Closing the handler closes its server-side socket. */
    @Test
    void handlerCloses() throws Exception {
        handler.close();

        assertTrue(handler.getSocket().isClosed());

        assertThrows(IOException.class,
                () -> handler.receive());
    }
}
