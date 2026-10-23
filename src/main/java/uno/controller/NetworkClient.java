package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

/**
 *
 */
public class NetworkClient {
    private Socket socket;
    private ObjectInputStream input;
    private ObjectOutputStream output;

    /**
     *
     * @param host
     * @param port
     * @param name
     * @throws IOException
     */
    public synchronized void connect(String host, int port, String name) throws IOException {
        if (isConnected()){
            throw new IllegalStateException("Client is already connected!");
        }
        if (host == null || host.isBlank()){
            throw new IllegalArgumentException("Host address cannot be empty!");
        }
        if (name == null || name.isBlank()){
            throw new IllegalArgumentException("Player name cannot be empty!");
        }

        socket = new Socket(host.trim(), port);

        output = new ObjectOutputStream(socket.getOutputStream());
        output.flush();

        input = new ObjectInputStream(socket.getInputStream());

        sendAction(PlayerAction.joinLobby(name.trim()));
    }

    /**
     *
     * @param action
     * @throws IOException
     */
    public synchronized void sendAction(PlayerAction action) throws IOException {
        if (!isConnected() || output == null){
            throw new IOException("Client is not connected to host!");
        }
        if (action == null){
            throw new IllegalArgumentException("PlayerAction cannot be null!");
        }

        output.reset();
        output.writeObject(action);
        output.flush();
    }

    /**
     *
     * @return
     * @throws IOException
     * @throws ClassNotFoundException
     */
    public Object receiveMessage() throws IOException, ClassNotFoundException {
        if (!isConnected()){
            throw new IOException("Client is not connected to host!");
        }
        return input.readObject();
    }

    /**
     *
     * @return
     */
    public boolean isConnected(){
        return socket != null && !socket.isClosed();
    }

    /**
     *
     */
    public void disconnect(){
        try{
            if (socket != null){
                socket.close();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
