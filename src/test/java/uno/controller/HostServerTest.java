
package uno.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests server connections, messages, player limits, and shutdown.
 *
 * <p>Connections are closed in the cleanup method after each test, and the
 * short sleep loops wait for the server to register clients, so the
 * resource and busy-wait warnings are suppressed on purpose.
 */
@SuppressWarnings({"resource", "BusyWait"})
class HostServerTest {

    private HostServer server;
    private final List<ClientConnection> clients = new ArrayList<>();

    private int availablePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private ClientConnection connect(int port) throws IOException {
        ClientConnection client =
                new ClientConnection("localhost", port);

        clients.add(client);
        return client;
    }

    private void waitForClients(int expected) throws InterruptedException {
        long end = System.currentTimeMillis() + 3000;

        while (server.getConnectedClientCount() != expected
                && System.currentTimeMillis() < end) {
            Thread.sleep(20);
        }

        assertEquals(expected, server.getConnectedClientCount());
    }

    @AfterEach
    void cleanup() throws IOException {
        for (ClientConnection client : clients) {
            client.close();
        }

        if (server != null) {
            server.stop();
        }
    }

    /** A server starts with no connected clients. */
    @Test
    void serverStarts() throws Exception {
        server = new HostServer(2);
        server.start(availablePort());

        assertEquals(0, server.getConnectedClientCount());
    }

    /** A lobby size must be between two and six players. */
    @Test
    void invalidPlayerLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> new HostServer(1));

        assertThrows(IllegalArgumentException.class,
                () -> new HostServer(7));
    }

    /** The same server cannot be started twice. */
    @Test
    void serverAlreadyRunning() throws Exception {
        server = new HostServer(2);
        server.start(availablePort());

        assertThrows(IllegalStateException.class,
                () -> server.start(availablePort()));
    }

    /** One remote player can connect to a two-player server. */
    @Test
    void playerConnects() throws Exception {
        server = new HostServer(2);
        int port = availablePort();

        server.start(port);
        connect(port);

        waitForClients(1);
    }

    /** Two remote players can connect to a three-player server. */
    @Test
    void multiplePlayersConnect() throws Exception {
        server = new HostServer(3);
        int port = availablePort();

        server.start(port);

        connect(port);
        connect(port);

        waitForClients(2);
    }

    /** The server receives a real player action. */
    @Test
    void serverReceivesAction() throws Exception {
        server = new HostServer(2);

        CountDownLatch received = new CountDownLatch(1);
        AtomicInteger clientId = new AtomicInteger(-1);

        server.setMessageHandler((id, message) -> {
            if (message instanceof PlayerAction action
                    && action.getType() == ActionType.JOIN_LOBBY) {
                clientId.set(id);
                received.countDown();
            }
        });

        int port = availablePort();
        server.start(port);

        ClientConnection client = connect(port);
        client.send(PlayerAction.joinLobby("Ahmed"));

        assertTrue(received.await(3, TimeUnit.SECONDS));
        assertTrue(clientId.get() > 0);
        assertTrue(server.isClientConnected(clientId.get()));
    }

    /** A server can send a message to one specific client. */
    @Test
    void sendToOnePlayer() throws Exception {
        server = new HostServer(2);

        CountDownLatch received = new CountDownLatch(1);

        server.setMessageHandler((id, message) -> {
            try {
                server.sendToClient(id, "WELCOME");
                received.countDown();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        int port = availablePort();
        server.start(port);

        ClientConnection client = connect(port);
        client.send(PlayerAction.joinLobby("Ahmed"));

        assertEquals("WELCOME", client.receive());
        assertTrue(received.await(3, TimeUnit.SECONDS));
    }

    /** Public messages can be sent to all connected players. */
    @Test
    void broadcastToPlayers() throws Exception {
        server = new HostServer(3);

        CountDownLatch ready = new CountDownLatch(2);

        server.setMessageHandler((id, message) -> {
            try {
                server.sendToClient(id, "READY");
                ready.countDown();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        int port = availablePort();
        server.start(port);

        ClientConnection player1 = connect(port);
        ClientConnection player2 = connect(port);

        player1.send(PlayerAction.joinLobby("Hassan"));
        player2.send(PlayerAction.joinLobby("Cabdullaahi"));

        assertEquals("READY", player1.receive());
        assertEquals("READY", player2.receive());

        assertTrue(ready.await(3, TimeUnit.SECONDS));

        server.broadcast("GAME STARTING");

        assertEquals("GAME STARTING", player1.receive());
        assertEquals("GAME STARTING", player2.receive());
    }

    /** A client disconnect triggers the server's callback. */
    @Test
    void playerDisconnects() throws Exception {
        server = new HostServer(2);

        CountDownLatch disconnected = new CountDownLatch(1);
        CountDownLatch received = new CountDownLatch(1);

        server.setDisconnectHandler(id -> disconnected.countDown());

        server.setMessageHandler((id, message) -> received.countDown());

        int port = availablePort();
        server.start(port);

        ClientConnection client = connect(port);
        client.send(PlayerAction.joinLobby("Ahmed"));

        assertTrue(received.await(3, TimeUnit.SECONDS));

        client.close();

        assertTrue(disconnected.await(3, TimeUnit.SECONDS));
        waitForClients(0);
    }

    /** Stopping the server closes connections and frees the port. */
    @Test
    void serverStops() throws Exception {
        server = new HostServer(2);
        int port = availablePort();

        server.start(port);
        connect(port);

        waitForClients(1);

        server.stop();

        assertEquals(0, server.getConnectedClientCount());

        try (ServerSocket socket = new ServerSocket(port)) {
            assertTrue(socket.isBound());
        }
    }
}

