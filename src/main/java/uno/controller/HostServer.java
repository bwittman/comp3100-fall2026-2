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

    private final AtomicInteger nextClientId = new AtomicInteger(1);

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

    // Called when a connected client disconnects.
    public void setDisconnectHandler(IntConsumer disconnectHandler) {
        this.disconnectHandler = disconnectHandler;
    }

    /**
     * Starts the server and listens for incoming player connections.
     *
     * @param port the port on which the server listens
     * @throws IOException if the port cannot be opened
     */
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
                    } else {
                        int clientId = nextClientId.getAndIncrement();

                        Thread clientThread = new Thread(
                                () -> handleClient(clientId, clientSocket),
                                "UNO-Client-" + clientId
                        );

                        clientThread.setDaemon(true);
                        clientThread.start();
                    }

                } catch (IOException e) {
                    if (running) {
                        System.out.println(
                                "Server error: " + e.getMessage());
                    }
                }
            }
        }, "UNO-Accept-Thread");

        // Closing the window can end the program.
        serverThread.setDaemon(true);
        serverThread.start();
    }

    /**
     * Handles incoming messages and cleans up when a client disconnects.
     */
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
                            // The handler may have changed while waiting.
                            handler = messageHandler;

                            if (handler != null) {
                                handler.accept(clientId, message);
                            }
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
                if (client != null) {
                    clients.remove(client);
                }
                connections.remove(clientSocket);
            }

            try {
                clientSocket.close();
            } catch (IOException ignored) {
                // The socket may already be closed.
            }

            System.out.println(
                    "Client " + clientId + " cleaned up.");

            // Notify the coordinator only for registered clients
            // and only while the server is still running.
            if (registered && running) {
                IntConsumer handler = disconnectHandler;

                if (handler != null) {
                    try {
                        synchronized (this) {
                            // The handler may have changed while waiting.
                            handler = disconnectHandler;

                            // The server may have stopped while waiting.
                            if (running && handler != null) {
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

    /**
     * Sends a message to a specific connected client.
     *
     * @param clientId the recipient's client ID
     * @param message the message to send
     * @throws IOException if the client is not connected or sending fails
     */
    public void sendToClient(int clientId, Object message)
            throws IOException {
        ClientHandler target = null;

        synchronized (clientLock) {
            int clientIndex = 0;

            while (clientIndex < clients.size() && target == null) {
                ClientHandler client = clients.get(clientIndex);

                if (client.getClientId() == clientId) {
                    target = client;
                }

                clientIndex++;
            }
        }

        if (target == null) {
            throw new IOException(
                    "Client " + clientId + " is not connected.");
        }

        target.send(message);
    }

    /**
     * Sends a message to a specific handler if it is still connected.
     */
    public void sendToClient(
            ClientHandler client, Object message) throws IOException {
        synchronized (clientLock) {
            if (!clients.contains(client)) {
                throw new IOException("Client is not connected.");
            }
        }

        client.send(message);
    }

    /**
     * Broadcasts public information to all connected clients.
     * Never use this method to send private player hands.
     */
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

    /**
     * Disconnects one client without stopping the entire server.
     *
     * @param clientId the ID of the client to disconnect
     * @throws IOException if the client is not connected or cannot be closed
     */
    public void disconnectClient(int clientId) throws IOException {
        ClientHandler target = null;

        synchronized (clientLock) {
            int clientIndex = 0;

            while (clientIndex < clients.size() && target == null) {
                ClientHandler client = clients.get(clientIndex);

                if (client.getClientId() == clientId) {
                    target = client;
                }

                clientIndex++;
            }
        }

        if (target == null) {
            throw new IOException(
                    "Client " + clientId + " is not connected.");
        }

        target.close();
    }

    /**
     * Returns the number of remote sockets currently tracked by the server.
     */
    public int getConnectedClientCount() {
        synchronized (clientLock) {
            return connections.size();
        }
    }

    /**
     * Checks whether a client is still registered with an open socket.
     */
    public boolean isClientConnected(int clientId) {
        synchronized (clientLock) {
            for (ClientHandler client : clients) {
                if (client.getClientId() == clientId
                        && !client.getSocket().isClosed()) {
                    return true;
                }
            }

            return false;
        }
    }

    /**
     * Stops the server and closes all client connections.
     */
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