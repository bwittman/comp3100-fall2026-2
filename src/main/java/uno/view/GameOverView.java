package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
/**
 * Displays the winner and final rankings.
 */
public class GameOverView {

    private final VBox root;
    private final Button mainMenuButton;

    public GameOverView(String winnerName,
                        String playerName, int playerCards,
                        String aiName, int aiCards) {
        root = new VBox(20);
        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(30));

        Label title = new Label("GAME OVER");
        title.getStyleClass().add("game-section-title");

        Label winner = new Label(winnerName + " wins!");

        Label firstPlace;
        Label secondPlace;

        // Rank players by the number of cards remaining.
        if (playerCards <= aiCards) {
            firstPlace = new Label(
                    "1. " + playerName + " — Cards: " + playerCards);
            secondPlace = new Label(
                    "2. " + aiName + " — Cards: " + aiCards);
        } else {
            firstPlace = new Label(
                    "1. " + aiName + " — Cards: " + aiCards);
            secondPlace = new Label(
                    "2. " + playerName + " — Cards: " + playerCards);
        }

        mainMenuButton = new Button("Main Menu");

        root.getChildren().addAll(
                title, winner, firstPlace, secondPlace, mainMenuButton);
    }

    public VBox getRoot() {
        return root;
    }

    public Button getMainMenuButton() {
        return mainMenuButton;
    }
}
