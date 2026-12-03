package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/** The host's connection to one client, identified by its client ID. */
public class ClientHandler {

    private final int clientId;
    private final Socket socket;
    private final ObjectInputStream input;
    private final ObjectOutputStream output;

    public ClientHandler(int clientId, Socket socket) throws IOException {
        this.clientId = clientId;
        this.socket = socket;

        // Output first, for the same reason as in ClientConnection.
        output = new ObjectOutputStream(socket.getOutputStream());
        output.flush();

        input = new ObjectInputStream(socket.getInputStream());

        // Whitelist the protocol classes (see NetworkFilters for details)
        input.setObjectInputFilter(NetworkFilters.unoProtocolFilter());
    }

    public int getClientId() {
        return clientId;
    }

    /**
     * Returns the socket used by this client connection.
     */
    public Socket getSocket() {
        return socket;
    }

    /** Sends one message. reset() makes changed objects go out in full. */
    public synchronized void send(Object message) throws IOException {
        output.reset();
        output.writeObject(message);
        output.flush();
    }

    /** Waits for the next message from this client. */
    public Object receive() throws IOException, ClassNotFoundException {
        return input.readObject();
    }

    public void close() throws IOException {
        socket.close();
    }
}
