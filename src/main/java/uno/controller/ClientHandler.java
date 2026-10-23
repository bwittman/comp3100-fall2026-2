
package uno.controller;

import java.io.IOException;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientHandler {

    private final int clientId;
    private final Socket socket;
    private final ObjectInputStream input;
    private final ObjectOutputStream output;

    public ClientHandler(int clientId, Socket socket)
            throws IOException {

        this.clientId = clientId;
        this.socket = socket;

        output = new ObjectOutputStream(
                socket.getOutputStream());
        output.flush();

        input = new ObjectInputStream(
                socket.getInputStream());

        // Restrict incoming serialized objects.
        ObjectInputFilter filter = info -> {

            if (info.depth() > 10 ||
                    info.references() > 100 ||
                    info.streamBytes() > 65536 ||
                    info.arrayLength() > 1000) {

                return ObjectInputFilter.Status.REJECTED;
            }

            Class<?> receivedClass = info.serialClass();

            if (receivedClass == null) {
                return ObjectInputFilter.Status.UNDECIDED;
            }

            // Strings are allowed for our temporary tests.
            if (receivedClass == String.class
                    || receivedClass == PlayerAction.class
                    || receivedClass == ActionType.class
                    || receivedClass == uno.model.Card.Color.class
                    || receivedClass == Enum.class) {
                return ObjectInputFilter.Status.ALLOWED;
            }

            // Do not accept unknown object types.
            return ObjectInputFilter.Status.REJECTED;
        };

        input.setObjectInputFilter(filter);
    }

    public int getClientId() {
        return clientId;
    }

    public synchronized void send(Object message)
            throws IOException {

        output.reset();
        output.writeObject(message);
        output.flush();
    }

    public Object receive()
            throws IOException, ClassNotFoundException {

        return input.readObject();
    }

    public void close() throws IOException {
        socket.close();
    }
}
