
package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class TestServerShutdown {

    public static void main(String[] args) {

        HostServer server = new HostServer(6);

        try {
            // Step 1: Start the server
            server.start(NetworkConfig.STANDARD_PORT);
            System.out.println("Test server started.");

            // Step 2: Connect two players
            try (Socket player1 = new Socket(
                    "localhost", NetworkConfig.STANDARD_PORT);
                 Socket player2 = new Socket(
                         "localhost", NetworkConfig.STANDARD_PORT)) {

                player1.setSoTimeout(3000);
                player2.setSoTimeout(3000);

                ObjectOutputStream output1 =
                        new ObjectOutputStream(player1.getOutputStream());
                output1.flush();

                ObjectOutputStream output2 =
                        new ObjectOutputStream(player2.getOutputStream());
                output2.flush();

                ObjectInputStream input1 =
                        new ObjectInputStream(player1.getInputStream());

                ObjectInputStream input2 =
                        new ObjectInputStream(player2.getInputStream());

                // Send messages to confirm both connections work
                output1.writeObject("Player 1 connected");
                output1.flush();

                output2.writeObject("Player 2 connected");
                output2.flush();

                System.out.println("Player 1 reply: "
                        + input1.readObject());

                System.out.println("Player 2 reply: "
                        + input2.readObject());

                System.out.println("Connected clients: "
                        + server.getConnectedClientCount());

                // Step 3: Stop the server
                System.out.println("Stopping UNO server...");
                server.stop();

                // Step 4: Check that the clients were disconnected
                checkDisconnected("Player 1", input1);
                checkDisconnected("Player 2", input2);
            }

            // Step 5: Check whether port 5000 is free
            try (ServerSocket testSocket =
                         new ServerSocket(NetworkConfig.STANDARD_PORT)) {

                System.out.println("Port 5000 is available again!");
                System.out.println("Shutdown test successful!");
            }

        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Test failed: " + e.getMessage());

        } finally {
            try {
                server.stop();
            } catch (IOException e) {
                System.out.println("Cleanup error: " + e.getMessage());
            }
        }
    }

    private static void checkDisconnected(
            String playerName, ObjectInputStream input) {

        try {
            input.readObject();
            System.out.println(playerName
                    + ": Unexpected message after shutdown.");

        } catch (IOException e) {
            System.out.println(playerName
                    + " disconnected successfully.");

        } catch (ClassNotFoundException e) {
            System.out.println(playerName
                    + ": Unexpected object received.");
        }
    }
}

