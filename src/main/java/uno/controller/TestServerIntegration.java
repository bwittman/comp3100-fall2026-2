
package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class TestServerIntegration {

    public static void main(String[] args) {

        HostServer server = new HostServer(2);

        server.setMessageHandler((clientId, message) -> {
            System.out.println(
                    "Game controller received from client "
                            + clientId + ": " + message);

            try {
                server.sendToClient(
                        clientId, "Action received: " + message);

            } catch (IOException e) {
                System.out.println(
                        "Could not send response: " + e.getMessage());
            }
        });

        try {
            // Use an available test port automatically.
            int port;
            try (ServerSocket availablePort = new ServerSocket(0)) {
                port = availablePort.getLocalPort();
            }

            server.start(port);

            try (Socket player = new Socket("localhost", port)) {

                player.setSoTimeout(5000);

                ObjectOutputStream output =
                        new ObjectOutputStream(player.getOutputStream());
                output.flush();

                ObjectInputStream input =
                        new ObjectInputStream(player.getInputStream());

                output.writeObject("DRAW_CARD_TEST");
                output.flush();

                Object response = input.readObject();

                System.out.println("Client received: " + response);

                if (!"Action received: DRAW_CARD_TEST".equals(response)) {
                    throw new IOException("Unexpected server response.");
                }

                if (server.getConnectedClientCount() != 1) {
                    throw new IOException("Incorrect connection count.");
                }

                System.out.println("Message handling test passed!");
            }

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Integration test failed: "
                    + e.getMessage());

        } finally {
            try {
                server.stop();
                System.out.println("Server shutdown completed.");

            } catch (IOException e) {
                System.out.println("Shutdown error: "
                        + e.getMessage());
            }
        }
    }
}

