package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

import java.util.List;

import uno.model.Card;

import java.util.Locale;
import java.util.ArrayList;

import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.layout.GridPane;
import javafx.scene.control.ScrollPane;

/**
 * Display the main game screen (show players hand, discard pile, draw pile)
 */
public class GameView {
    private final VBox root;
    private final Button exitButton;
    private final Button drawCardButton;
    private final Label aiCards;
    private final Label activeColor;
    private final Label actionMessage;
    private final Label handLabel;
    private final Button discardPile;
    private final HBox handCards;
    private String discardColorStyle;
    private final List<Button> handButtons = new ArrayList<>();
    private final Label drawPile;

    public GameView() {
        root = new VBox(20);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_CENTER);

        // Top row.
        exitButton = new Button("< Exit Game");

        Label aiLabel = new Label("AI"); //for demo
        aiLabel.getStyleClass().add("game-section-title");

        aiCards = new Label("Cards: 7");
        aiCards.getStyleClass().add("secondary-label");

        VBox aiInfo = new VBox(5, aiLabel, aiCards);
        aiInfo.setAlignment(Pos.CENTER);

        BorderPane topRow = new BorderPane();


        topRow.setLeft(exitButton);
        topRow.setCenter(aiInfo);

        // main game area css
        drawPile = new Label("DRAW\nPILE");
        discardPile = new Button("DISCARD PILE");

        drawPile.getStyleClass().add("draw-pile");
        drawPile.setWrapText(true);
        discardPile.getStyleClass().add("uno-card");
        discardPile.setWrapText(true);

        drawCardButton = new Button("Draw Card");

        // Center the draw button directly beneath the draw pile.
        VBox drawArea = new VBox(12, drawPile, drawCardButton);
        drawArea.setAlignment(Pos.TOP_CENTER);

        // Align the draw pile and discard card at the top.
        HBox piles = new HBox(50, drawArea, discardPile);
        piles.setAlignment(Pos.TOP_CENTER);

        activeColor = new Label("Active Color");
        activeColor.getStyleClass().add("active-color-label");

        actionMessage = new Label("Your Turn");
        actionMessage.getStyleClass().add("turn-label");

        // Keep the turn message and active color directly above each other.
        VBox gameStatus = new VBox(4, actionMessage, activeColor);
        gameStatus.setAlignment(Pos.CENTER);

        // Leave a small gap beneath the pile and draw button area.
        VBox mainGameArea = new VBox(8, piles, gameStatus);
        mainGameArea.setAlignment(Pos.CENTER);
        mainGameArea.setPadding(new Insets(25));
        mainGameArea.getStyleClass().add("game-panel");

        // player hand area for css
        handLabel = new Label("YOUR HAND (Player Name)"); //only for demo
        handLabel.getStyleClass().add("game-section-title");

        handCards = new HBox(10);
        handCards.setAlignment(Pos.CENTER);
        handCards.setPadding(new Insets(4));

// Allow horizontal scrolling when the hand becomes too wide.
        ScrollPane handScroll = new ScrollPane(handCards);
        handScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        handScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        handScroll.setFitToWidth(false);
        handScroll.setFitToHeight(true);
        handScroll.setPrefViewportHeight(135);
        handScroll.setMaxWidth(Double.MAX_VALUE);
        handScroll.getStyleClass().add("hand-scroll");

        VBox handArea = new VBox(10, handLabel, handScroll);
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

    //    public Button getDrawButton() {
//        return drawButton;
//    }
    public Button getDrawCardButton() {
        return drawCardButton;
    }

    //updating the game information , data for this comes from the game controller
    public void updateGameInfo(String playerName, int aiCardCount,
                               Card topCard, String colorText,
                               String message) {
        handLabel.setText("YOUR HAND (" + playerName + ")");
        aiCards.setText("Cards: " + aiCardCount);
        discardPile.setText(getCardText(topCard));

        // Remove the previous card's color style if one was applied.
        if (discardColorStyle != null) {
            discardPile.getStyleClass().remove(discardColorStyle);
        }

        // Remember and apply the new card's color style.
        discardColorStyle = "card-" + topCard.getColor().name().toLowerCase(Locale.ROOT);
        discardPile.getStyleClass().add(discardColorStyle);

        activeColor.setText("Active Color: " + colorText);
        actionMessage.setText(message);
    }

    //displays current card in players hand
    public void showHand(List<Card> cards) {
        handCards.getChildren().clear();
        handButtons.clear();

        for (Card card : cards) {
            Button cardButton = new Button(getCardText(card));
            cardButton.setWrapText(true);

            // Apply the shared card style and the card's actual color.
            cardButton.getStyleClass().add("uno-card");
            cardButton.getStyleClass().add(
                    "card-" + card.getColor().name().toLowerCase(Locale.ROOT)
            );

            // Keep the buttons in the same order as the cards.
            handButtons.add(cardButton);
            handCards.getChildren().add(cardButton);
        }
    }


    //returns the buttons representing the player's hand.
    public List<Button> getHandButtons() {
        return handButtons;
    }


    //get string text on card
    private String getCardText(Card card) {
        return switch (card.getType()) {
            case ZERO -> "0";
            case ONE -> "1";
            case TWO -> "2";
            case THREE -> "3";
            case FOUR -> "4";
            case FIVE -> "5";
            case SIX -> "6";
            case SEVEN -> "7";
            case EIGHT -> "8";
            case NINE -> "9";
            case SKIP -> "Skip";
            case REVERSE -> "Reverse";
            case DRAW_TWO -> "+2";
            case WILD -> "Wild";
            case WILD_DRAW_FOUR -> "Wild\n+4";
        };
    }

    /**
     * Lets the player choose the active color for a Wild card.
     * Returns null if the player cancels.
     */
    public Card.Color chooseWildColor() {
        Dialog<Card.Color> dialog = new Dialog<>();
        dialog.setTitle("Choose a Color");
        dialog.setHeaderText("Choose the active color.");
        dialog.initOwner(getRoot().getScene().getWindow());

        GridPane colors = new GridPane();
        colors.setHgap(10);
        colors.setVgap(10);
        colors.setAlignment(Pos.CENTER);

        colors.add(createColorButton(dialog, Card.Color.RED), 0, 0);
        colors.add(createColorButton(dialog, Card.Color.BLUE), 1, 0);
        colors.add(createColorButton(dialog, Card.Color.GREEN), 0, 1);
        colors.add(createColorButton(dialog, Card.Color.YELLOW), 1, 1);

        dialog.getDialogPane().setContent(colors);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);

        // Cancel closes the dialog without choosing a color.
        dialog.setResultConverter(button -> null);

        return dialog.showAndWait().orElse(null);
    }

    /**
     * Creates a button that selects a Wild card's active color.
     */
    private Button createColorButton(Dialog<Card.Color> dialog, Card.Color color) {
        Button button = new Button(color.name());
        button.setPrefSize(100, 50);

        // Store the chosen color and close the dialog.
        button.setOnAction(event -> {
            dialog.setResult(color);
            dialog.close();
        });

        return button;
    }

    /**
     * enables or disables the human  gameplay controls.
     */
    public void setPlayerControlsEnabled(boolean enabled) {
        drawCardButton.setDisable(!enabled);

        for (Button cardButton : handButtons) {
            cardButton.setDisable(!enabled);
        }
    }

    public void updateDrawPileCount(int remainingCards) {
        drawPile.setText("UNO\n" + remainingCards);
    }

}
