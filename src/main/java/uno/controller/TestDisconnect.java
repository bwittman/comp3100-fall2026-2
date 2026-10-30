
package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class TestDisconnect {

    public static void main(String[] args) {

        HostServer server = new HostServer(2);

        CountDownLatch disconnected = new CountDownLatch(1);
        AtomicInteger disconnectedClientId = new AtomicInteger(-1);

        server.setDisconnectHandler(clientId -> {

            System.out.println(
                    "Disconnect handler notified for Client " + clientId);

            disconnectedClientId.set(clientId);
            disconnected.countDown();
        });

        try {
            server.start(NetworkConfig.STANDARD_PORT);

            try (Socket player = new Socket(
                    "localhost", NetworkConfig.STANDARD_PORT)) {

                player.setSoTimeout(5000);

                ObjectOutputStream output =
                        new ObjectOutputStream(player.getOutputStream());
                output.flush();

                ObjectInputStream input =
                        new ObjectInputStream(player.getInputStream());

                // Confirm the server registered this connection.
                // We use our existing message handler for that.
                server.setMessageHandler((clientId, message) -> {
                    try {
                        server.sendToClient(clientId, "CONNECTED");
                    } catch (IOException e) {
                        System.out.println(e.getMessage());
                    }
                });

                output.writeObject("JOIN_TEST");
                output.flush();

                Object response = input.readObject();

                System.out.println("Server replied: " + response);

                if (!"CONNECTED".equals(response)) {
                    throw new IOException("Unexpected server response.");
                }

                System.out.println("Player is disconnecting...");
            }

            // The try-with-resources block closed the player's socket.
            // Wait for the server's disconnect callback.
            boolean notified = disconnected.await(
                    5, TimeUnit.SECONDS);

            if (notified && disconnectedClientId.get() > 0) {

                System.out.println(
                        "Disconnect callback test passed!");

            } else {

                System.out.println(
                        "TEST FAILED: No disconnect notification.");
            }

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Test error: " + e.getMessage());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Test interrupted.");

        } finally {
            try {
                server.stop();
                System.out.println("Server stopped.");

            } catch (IOException e) {
                System.out.println(
                        "Shutdown error: " + e.getMessage());
            }
        }
    }
}

