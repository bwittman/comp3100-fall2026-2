
package uno.controller;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;

public class TestClient {

    public static void main(String[] args) {

        CountDownLatch start = new CountDownLatch(1);

        Thread player1 = new Thread(() ->
                testPlayer("Hassan", start));

        Thread player2 = new Thread(() ->
                testPlayer("Cabdullaahi", start));

        player1.start();
        player2.start();

        start.countDown();

        try {
            player1.join();
            player2.join();

            System.out.println("Message handler test finished!");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Test interrupted.");
        }
    }

    private static void testPlayer(
            String playerName, CountDownLatch start) {

        try {
            start.await();

            try (Socket socket = new Socket(
                    "localhost", NetworkConfig.STANDARD_PORT)) {

                socket.setSoTimeout(5000);

                ObjectOutputStream output =
                        new ObjectOutputStream(socket.getOutputStream());
                output.flush();

                ObjectInputStream input =
                        new ObjectInputStream(socket.getInputStream());

                String message = playerName + " says hello!";

                output.writeObject(message);
                output.flush();

                System.out.println(
                        playerName + " sent: " + message);

                Object response = input.readObject();

                System.out.println(
                        playerName + " received: " + response);

            }

        } catch (IOException | ClassNotFoundException e) {
            System.out.println(
                    playerName + " error: " + e.getMessage());

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
