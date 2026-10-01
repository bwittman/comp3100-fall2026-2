package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

/**
 * Display the main game screen (show players hand, discard pile, draw pile)
 */
public class GameView {
    private final VBox root;
    private final Button exitButton;
    private final Button drawButton;
    //private final Button playButton;

    public GameView() {
        root = new VBox(20);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_CENTER);

        // Top row.
        exitButton = new Button("< Exit Game");

        Label aiLabel = new Label("AI"); //for demo
        aiLabel.getStyleClass().add("game-section-title");

        Label aiCards = new Label("Cards: 7"); //this has to be automatically updated, only for demo
        aiCards.getStyleClass().add("secondary-label");

        VBox aiInfo = new VBox(5, aiLabel, aiCards);
        aiInfo.setAlignment(Pos.CENTER);

        BorderPane topRow = new BorderPane();

        topRow.setLeft(exitButton);
        topRow.setCenter(aiInfo);

        // main game area css
        Button drawPile = new Button("DRAW PILE");
        Button discardPile = new Button("DISCARD PILE");

        drawPile.setPrefSize(150, 200);
        discardPile.setPrefSize(150, 200);

        HBox piles = new HBox(50, drawPile, discardPile);
        piles.setAlignment(Pos.CENTER);

        drawButton = new Button("Draw Card");

        Label activeColor = new Label("Active Color");
        activeColor.getStyleClass().add("secondary-label");

        Label actionMessage = new Label("Game action");
        actionMessage.getStyleClass().add("secondary-label");

        VBox mainGameArea = new VBox(20, piles, drawButton, activeColor, actionMessage);
        mainGameArea.setAlignment(Pos.CENTER);
        mainGameArea.setPadding(new Insets(25));
        mainGameArea.getStyleClass().add("game-panel");

        // player hand area for css
        Label handLabel = new Label("YOUR HAND (Player Name)"); //only for demo
        handLabel.getStyleClass().add("game-section-title");

        Label handPlaceholder = new Label("Your cards will appear here");
        handPlaceholder.getStyleClass().add("secondary-label");

        VBox handArea = new VBox(10, handLabel, handPlaceholder);
        handArea.setAlignment(Pos.CENTER);
        handArea.setPadding(new Insets(20));
        handArea.getStyleClass().add("hand-panel");

        root.getChildren().addAll(topRow, mainGameArea, handArea);
    }


    public VBox getRoot() {
        return root;
    }

    public Button getExitButton() {
        return exitButton;
    }

    public Button getDrawButton() {
        return drawButton;
    }
}
