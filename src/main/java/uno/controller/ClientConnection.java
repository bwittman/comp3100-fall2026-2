package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;

/**
 * The client's connection to the host. Sends player actions and
 * receives lobby updates, game states and results.
 */
public class ClientConnection implements AutoCloseable {

    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int JOIN_TIMEOUT_MS = 10000;

    private final Socket socket;
    private final ObjectOutputStream output;
    private final ObjectInputStream input;

    /**
     * Connects to the host. The read timeout only covers joining;
     * receive() removes it once the host accepts the player.
     */
    public ClientConnection(String host, int port) throws IOException {
        socket = new Socket();

        try {
            socket.connect(
                    new InetSocketAddress(host, port),
                    CONNECT_TIMEOUT_MS
            );

            // Limit waiting during the handshake and join response.
            socket.setSoTimeout(JOIN_TIMEOUT_MS);

            // Create and flush the output stream first. Each side's input stream
            // waits for the other side's header, so creating the inputs first
            // would block both sides.
            output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();

            input = new ObjectInputStream(socket.getInputStream());
            input.setObjectInputFilter(
                    NetworkFilters.unoProtocolFilter()
            );

        } catch (IOException | RuntimeException exception) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // Preserve the original connection error.
            }

            if (exception instanceof SocketTimeoutException) {
                throw new IOException(
                        "The host did not respond in time. "
                                + "Check the address and try again.",
                        exception
                );
            }

            throw exception;
        }
    }

    /**
     * Sends one message. reset() makes the stream send changed objects in
     * full instead of a reference to the copy it sent earlier.
     */
    public synchronized void send(Object message) throws IOException {
        output.reset();
        output.writeObject(message);
        output.flush();
    }

    /** Waits for the next message from the host. */
    public Object receive()
            throws IOException, ClassNotFoundException {

        Object message;

        try {
            message = input.readObject();
        } catch (SocketTimeoutException exception) {
            // A timed-out object stream should not be reused.
            try {
                close();
            } catch (IOException ignored) {
                // Preserve the timeout error.
            }

            throw new IOException(
                    "The host did not respond in time. Please try again.",
                    exception
            );
        }

        if (message == null) {
            throw new IOException("Received an invalid server message.");
        }

        if (message instanceof NetworkResponse response
                && response.getType()
                == NetworkResponse.ResponseType.JOIN_ACCEPTED) {

            // After joining, waiting for players or turns is normal.
            socket.setSoTimeout(0);
        }

        return message;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}
