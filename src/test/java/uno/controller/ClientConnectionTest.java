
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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests client connections, messages, and disconnections.
 *
 * <p>Connections are closed in the cleanup method after each test, and the
 * short sleep loops wait for the server to register clients, so the
 * resource and busy-wait warnings are suppressed on purpose.
 */
@SuppressWarnings({"resource", "BusyWait"})
class ClientConnectionTest {

    private HostServer server;
    private final List<ClientConnection> clients = new ArrayList<>();

    private int availablePort() throws IOException {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private ClientConnection connect(int port) throws IOException {
        ClientConnection client = new ClientConnection("localhost", port);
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

    /** A client can connect to a running server. */
    @Test
    void clientConnects() throws Exception {
        server = new HostServer(2);
        int port = availablePort();

        server.start(port);
        connect(port);

        waitForClients(1);
    }

    /** A client cannot connect when no server is running. */
    @Test
    void connectionRefused() throws Exception {
        int port = availablePort();

        assertThrows(IOException.class,
                () -> new ClientConnection("localhost", port));
    }

    /** A client can send a join request to the server. */
    @Test
    void clientSendsAction() throws Exception {
        server = new HostServer(2);

        CountDownLatch received = new CountDownLatch(1);
        AtomicInteger clientId = new AtomicInteger(-1);

        server.setMessageHandler((id, message) -> {
            if (message instanceof PlayerAction action
                    && action.getType() == ActionType.JOIN_LOBBY
                    && "Ahmed".equals(action.getPlayerName())) {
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
    }

    /** A client can receive a response from the server. */
    @Test
    void clientReceivesResponse() throws Exception {
        server = new HostServer(2);

        server.setMessageHandler((id, message) -> {
            NetworkResponse response = new NetworkResponse(
                    NetworkResponse.ResponseType.JOIN_ACCEPTED,
                    "Welcome to UNO",
                    List.of("Host", "Ahmed"),
                    null
            );

            try {
                server.sendToClient(id, response);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        int port = availablePort();
        server.start(port);

        ClientConnection client = connect(port);
        client.send(PlayerAction.joinLobby("Ahmed"));

        Object message = client.receive();

        assertInstanceOf(NetworkResponse.class, message);

        NetworkResponse response = (NetworkResponse) message;

        assertEquals(
                NetworkResponse.ResponseType.JOIN_ACCEPTED,
                response.getType());

        assertEquals("Welcome to UNO", response.getMessage());
        assertEquals(List.of("Host", "Ahmed"), response.getLobbyPlayers());
    }

    /** A client can send multiple actions on one connection. */
    @Test
    void clientSendsMultipleActions() throws Exception {
        server = new HostServer(2);

        CountDownLatch received = new CountDownLatch(3);
        AtomicInteger actionCount = new AtomicInteger(0);

        server.setMessageHandler((id, message) -> {
            if (message instanceof PlayerAction) {
                actionCount.incrementAndGet();
                received.countDown();
            }
        });

        int port = availablePort();
        server.start(port);

        ClientConnection client = connect(port);

        client.send(PlayerAction.joinLobby("Ahmed"));
        client.send(PlayerAction.drawCard());
        client.send(PlayerAction.drawCard());

        assertTrue(received.await(3, TimeUnit.SECONDS));
        assertEquals(3, actionCount.get());
    }

    /** Closing a client notifies the server. */
    @Test
    void clientDisconnects() throws Exception {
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

    /** A closed client cannot send another action. */
    @Test
    void closedClientCannotSend() throws Exception {
        server = new HostServer(2);
        int port = availablePort();

        server.start(port);

        ClientConnection client = connect(port);
        client.close();

        assertThrows(IOException.class,
                () -> client.send(PlayerAction.drawCard()));
    }

    /** Two clients can send actions through separate connections. */
    @Test
    void multipleClientsSendActions() throws Exception {
        server = new HostServer(3);

        CountDownLatch received = new CountDownLatch(2);
        List<String> names = new ArrayList<>();

        server.setMessageHandler((id, message) -> {
            if (message instanceof PlayerAction action
                    && action.getType() == ActionType.JOIN_LOBBY) {

                synchronized (names) {
                    names.add(action.getPlayerName());
                }

                received.countDown();
            }
        });

        int port = availablePort();
        server.start(port);

        ClientConnection player1 = connect(port);
        ClientConnection player2 = connect(port);

        player1.send(PlayerAction.joinLobby("Hassan"));
        player2.send(PlayerAction.joinLobby("Cabdullaahi"));

        assertTrue(received.await(3, TimeUnit.SECONDS));
        assertEquals(2, names.size());

        assertTrue(names.contains("Hassan"));
        assertTrue(names.contains("Cabdullaahi"));
    }
}

