
package uno.controller;

import java.io.EOFException;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

public class HostServer {

    private ServerSocket serverSocket;

    private final List<ClientHandler> clients = new ArrayList<>();
    private final List<Socket> connections = new ArrayList<>();
    private final Object clientLock = new Object();

    private final AtomicInteger nextClientId =
            new AtomicInteger(1);

    private final int maxPlayers;
    private volatile boolean running = false;

    private volatile BiConsumer<Integer, Object> messageHandler;
    private volatile IntConsumer disconnectHandler;

    public HostServer() {
        this(6);
    }

    public HostServer(int maxPlayers) {
        if (maxPlayers < 2 || maxPlayers > 6) {
            throw new IllegalArgumentException(
                    "UNO requires between 2 and 6 players.");
        }

        this.maxPlayers = maxPlayers;
    }

    public void setMessageHandler(
            BiConsumer<Integer, Object> messageHandler) {

        this.messageHandler = messageHandler;
    }

    // Called when a connected client disconnects unexpectedly
    // or closes its socket.
    public void setDisconnectHandler(IntConsumer disconnectHandler) {
        this.disconnectHandler = disconnectHandler;
    }

    public synchronized void start(int port) throws IOException {

        if (running) {
            throw new IllegalStateException(
                    "UNO server is already running.");
        }

        serverSocket = new ServerSocket(port);
        running = true;

        System.out.println("UNO server started on port " + port);
        System.out.println("Maximum players: " + maxPlayers);

        Thread serverThread = new Thread(() -> {

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();

                    boolean accepted;

                    synchronized (clientLock) {
                        accepted = running
                                && connections.size() < maxPlayers - 1;

                        if (accepted) {
                            connections.add(clientSocket);
                        }
                    }

                    if (!accepted) {
                        System.out.println(
                                "Connection rejected: lobby is full.");
                        clientSocket.close();
                        continue;
                    }

                    int clientId = nextClientId.getAndIncrement();

                    Thread clientThread = new Thread(
                            () -> handleClient(clientId, clientSocket),
                            "UNO-Client-" + clientId
                    );

                    clientThread.start();

                } catch (IOException e) {
                    if (running) {
                        System.out.println(
                                "Server error: " + e.getMessage());
                    }
                }
            }

        }, "UNO-Accept-Thread");

        serverThread.start();
    }

    private void handleClient(int clientId, Socket clientSocket) {

        ClientHandler client = null;
        boolean registered = false;

        try {
            client = new ClientHandler(clientId, clientSocket);

            synchronized (clientLock) {
                if (!running || clientSocket.isClosed()) {
                    return;
                }

                clients.add(client);
                registered = true;
            }

            System.out.println("Client " + clientId + " connected.");

            while (running && !clientSocket.isClosed()) {

                Object message = client.receive();

                BiConsumer<Integer, Object> handler = messageHandler;

                if (handler != null) {
                    try {
                        synchronized (this) {
                            handler.accept(clientId, message);
                        }
                    } catch (RuntimeException e) {
                        System.out.println(
                                "Message handling error for client "
                                        + clientId + ": " + e.getMessage());
                    }
                }
            }

        } catch (EOFException | SocketException e) {
            if (running) {
                System.out.println(
                        "Client " + clientId + " disconnected.");
            }

        } catch (IOException | ClassNotFoundException e) {
            if (running) {
                System.out.println(
                        "Client " + clientId + " error: "
                                + e.getMessage());
            }

        } finally {

            synchronized (clientLock) {
                clients.remove(client);
                connections.remove(clientSocket);
            }

            try {
                clientSocket.close();
            } catch (IOException ignored) {
            }

            System.out.println(
                    "Client " + clientId + " cleaned up.");

            // Notify GameSession only about clients that completed
            // registration, and not when the entire host shuts down.
            if (registered && running) {

                IntConsumer handler = disconnectHandler;

                if (handler != null) {
                    try {
                        synchronized (this) {
                            // Recheck: stop() may have started
                            // while we were waiting for the lock.
                            if (running) {
                                handler.accept(clientId);
                            }
                        }
                    } catch (RuntimeException e) {
                        System.out.println(
                                "Disconnect handler error for client "
                                        + clientId + ": " + e.getMessage());
                    }
                }
            }
        }
    }

    public void sendToClient(int clientId, Object message)
            throws IOException {

        ClientHandler target = null;

        synchronized (clientLock) {
            for (ClientHandler client : clients) {
                if (client.getClientId() == clientId) {
                    target = client;
                    break;
                }
            }
        }

        if (target == null) {
            throw new IOException(
                    "Client " + clientId + " is not connected.");
        }

        target.send(message);
    }

    public void sendToClient(
            ClientHandler client, Object message) throws IOException {

        synchronized (clientLock) {
            if (!clients.contains(client)) {
                throw new IOException("Client is not connected.");
            }
        }

        client.send(message);
    }

    // Use only for public information, never private player hands.
    public void broadcast(Object message) {

        List<ClientHandler> currentClients;

        synchronized (clientLock) {
            currentClients = new ArrayList<>(clients);
        }

        for (ClientHandler client : currentClients) {
            try {
                client.send(message);
            } catch (IOException e) {
                System.out.println(
                        "Could not send to client "
                                + client.getClientId() + ": "
                                + e.getMessage());
            }
        }
    }

    public int getConnectedClientCount() {
        synchronized (clientLock) {
            return connections.size();
        }
    }

    public synchronized void stop() throws IOException {

        if (!running) {
            return;
        }

        running = false;

        IOException firstError = null;

        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                firstError = e;
            }
        }

        List<Socket> socketsToClose;

        synchronized (clientLock) {
            socketsToClose = new ArrayList<>(connections);
            connections.clear();
            clients.clear();
        }

        for (Socket socket : socketsToClose) {
            try {
                socket.close();
            } catch (IOException e) {
                if (firstError == null) {
                    firstError = e;
                }
            }
        }

        System.out.println("UNO server stopped.");

        if (firstError != null) {
            throw firstError;
        }
    }
}
