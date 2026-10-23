
package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import uno.model.Card;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class GameView {

    private final VBox root;
    private final Button exitButton;
    private final Button drawCardButton;
    private final VBox playerInfo;
    private final Label activeColor;
    private final Label actionMessage;
    private final Label handLabel;
    private final Button discardPile;
    private final HBox handCards;
    private final Label drawPile;

    private String discardColorStyle;

    private final List<Button> handButtons = new ArrayList<>();
    private Consumer<Card> onCardPlayed = card -> {};

    public GameView() {
        root = new VBox(20);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.TOP_CENTER);

        exitButton = new Button("< Exit Game");

        playerInfo = new VBox(5);
        playerInfo.setAlignment(Pos.CENTER);
        playerInfo.getStyleClass().add("player-info-panel");

        BorderPane topRow = new BorderPane();
        topRow.setLeft(exitButton);
        topRow.setCenter(playerInfo);

        drawPile = new Label("DRAW\nPILE");
        discardPile = new Button("DISCARD PILE");

        drawPile.getStyleClass().add("draw-pile");
        drawPile.setWrapText(true);

        discardPile.getStyleClass().add("uno-card");
        discardPile.setWrapText(true);
        discardPile.setDisable(true);

        drawCardButton = new Button("Draw Card");

        VBox drawArea = new VBox(12, drawPile, drawCardButton);
        drawArea.setAlignment(Pos.TOP_CENTER);

        HBox piles = new HBox(50, drawArea, discardPile);
        piles.setAlignment(Pos.TOP_CENTER);

        activeColor = new Label("Active Color");
        activeColor.getStyleClass().add("active-color-label");

        actionMessage = new Label("Your Turn");
        actionMessage.getStyleClass().add("turn-label");

        VBox gameStatus = new VBox(4, actionMessage, activeColor);
        gameStatus.setAlignment(Pos.CENTER);

        VBox mainGameArea = new VBox(8, piles, gameStatus);
        mainGameArea.setAlignment(Pos.CENTER);
        mainGameArea.setPadding(new Insets(25));
        mainGameArea.getStyleClass().add("game-panel");

        handLabel = new Label("YOUR HAND");
        handLabel.getStyleClass().add("game-section-title");

        handCards = new HBox(10);
        handCards.setAlignment(Pos.CENTER);
        handCards.setPadding(new Insets(4));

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

    public Button getDrawCardButton() {
        return drawCardButton;
    }

    /**
     * Registers what should happen when a player clicks a card.
     * The controller decides whether to play it locally or send
     * the play request to the host.
     */
    public void setOnCardPlayed(Consumer<Card> callback) {
        onCardPlayed = callback == null ? card -> {} : callback;
    }

    public void updateGameInfo(
            String playerName,
            int aiCardCount,
            Card topCard,
            String colorText,
            String message) {

        handLabel.setText("YOUR HAND (" + playerName + ")");

        if (topCard != null) {
            discardPile.setText(getCardText(topCard));

            if (discardColorStyle != null) {
                discardPile.getStyleClass().remove(discardColorStyle);
            }

            discardColorStyle = "card-" +
                    topCard.getColor().name().toLowerCase(Locale.ROOT);

            if (!discardPile.getStyleClass().contains(discardColorStyle)) {
                discardPile.getStyleClass().add(discardColorStyle);
            }
        }

        activeColor.setText("Active Color: " + colorText);
        actionMessage.setText(message);
    }

    public void updatePlayerCardCounts(
            List<String> playerNames,
            List<String> handSizes) {

        playerInfo.getChildren().clear();

        Label heading = new Label("PLAYERS");
        heading.getStyleClass().add("game-section-title");
        playerInfo.getChildren().add(heading);

        if (playerNames == null || handSizes == null
                || playerNames.size() != handSizes.size()) {
            playerInfo.getChildren().add(
                    new Label("Player information unavailable")
            );
            return;
        }

        for (int i = 0; i < playerNames.size(); i++) {
            Label playerLabel = new Label(
                    playerNames.get(i) + ": " + handSizes.get(i) + " cards"
            );

            playerLabel.getStyleClass().add("secondary-label");
            playerInfo.getChildren().add(playerLabel);
        }
    }

    public void showHand(List<Card> cards) {
        handCards.getChildren().clear();
        handButtons.clear();

        if (cards == null) {
            return;
        }

        for (Card card : cards) {
            Button cardButton = new Button(getCardText(card));
            cardButton.setWrapText(true);
            cardButton.getStyleClass().add("uno-card");

            String colorStyle = "card-" +
                    card.getColor().name().toLowerCase(Locale.ROOT);

            if (!cardButton.getStyleClass().contains(colorStyle)) {
                cardButton.getStyleClass().add(colorStyle);
            }

            cardButton.setOnAction(event -> onCardPlayed.accept(card));

            handButtons.add(cardButton);
            handCards.getChildren().add(cardButton);
        }
    }

    public List<Button> getHandButtons() {
        return handButtons;
    }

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

    public Card.Color chooseWildColor() {
        Dialog<Card.Color> dialog = new Dialog<>();
        dialog.setTitle("Choose a Color");
        dialog.setHeaderText("Choose the active color.");

        if (getRoot().getScene() != null) {
            dialog.initOwner(getRoot().getScene().getWindow());
        }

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
        dialog.setResultConverter(button -> null);

        return dialog.showAndWait().orElse(null);
    }

    private Button createColorButton(
            Dialog<Card.Color> dialog,
            Card.Color color) {

        Button button = new Button(color.name());
        button.setPrefSize(100, 50);

        button.setOnAction(event -> {
            dialog.setResult(color);
            dialog.close();
        });

        return button;
    }

    public void setPlayerControlsEnabled(boolean enabled) {
        drawCardButton.setDisable(!enabled);

        for (Button cardButton : handButtons) {
            cardButton.setDisable(!enabled);
        }
    }

    public void updateDrawPileCount(int remainingCards) {
        drawPile.setText("DRAW\n" + remainingCards);
    }
}
