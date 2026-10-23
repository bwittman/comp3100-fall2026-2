package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientConnection implements AutoCloseable {

    private final Socket socket;
    private final ObjectOutputStream output;
    private final ObjectInputStream input;

    public ClientConnection(String host, int port) throws IOException {
        socket = new Socket();
        socket.connect(
                new java.net.InetSocketAddress(host, port), 5000);
        //socket.setSoTimeout(10000);

        try {
            output = new ObjectOutputStream(socket.getOutputStream());
            output.flush();

            input = new ObjectInputStream(socket.getInputStream());

            input.setObjectInputFilter(NetworkFilters.unoProtocolFilter());

        } catch (IOException | RuntimeException exception) {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
            throw exception;
        }
    }

    public synchronized void send(NetworkMessage message)
            throws IOException {
        output.reset();
        output.writeObject(message);
        output.flush();
    }

    public NetworkMessage receive()
            throws IOException, ClassNotFoundException {
        Object message = input.readObject();

        if (!(message instanceof NetworkMessage)) {
            throw new IOException("Received an invalid server message.");
        }

        return (NetworkMessage) message;
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}