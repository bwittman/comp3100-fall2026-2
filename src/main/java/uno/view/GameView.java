package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import uno.model.Card;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class GameView {

    private final VBox root;
    private final Button exitButton;
    private final Button rulesButton;
    private final Button drawCardButton;

    private final HBox playerInfo;
    private final Label activeColor;
    private final Label actionMessage;
    private final Label handLabel;
    private final Button discardPile;
    private final HBox handCards;
    private final Label drawPile;

    private String discardColorStyle;
    private String activeColorStyle;

    private final List<Button> handButtons = new ArrayList<>();
    private Consumer<Card> onCardPlayed = card -> {};

    public GameView() {
        root = new VBox(14);
        root.getStyleClass().addAll("screen", "game-screen");

        // Top navigation.
        exitButton = new Button("< Exit Game");

        rulesButton = new Button("? Rules");
        rulesButton.setOnAction(event -> showRules());

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topRow = new HBox(
                12, exitButton, topSpacer, rulesButton
        );
        topRow.setAlignment(Pos.CENTER);

        // Opponent information.
        playerInfo = new HBox(10);
        playerInfo.setAlignment(Pos.CENTER);

        ScrollPane playerScroll = new ScrollPane(playerInfo);
        playerScroll.setFitToHeight(true);
        playerScroll.setFitToWidth(true);
        playerScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );
        playerScroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );
        playerScroll.setMinHeight(112);
        playerScroll.setPrefHeight(112);
        playerScroll.getStyleClass().add("hand-scroll");

        // Draw pile.
        Label drawHeading = new Label("Draw Pile");
        drawHeading.getStyleClass().add("pile-label");

        drawPile = new Label("DRAW\nPILE");
        drawPile.getStyleClass().add("pile");
        drawPile.setWrapText(true);

        drawCardButton = new Button("Draw Card");

        VBox drawArea = new VBox(
                10, drawHeading, drawPile, drawCardButton
        );
        drawArea.setAlignment(Pos.TOP_CENTER);

        // Discard pile.
        Label discardHeading = new Label("Discard Pile");
        discardHeading.getStyleClass().add("pile-label");

        discardPile = new Button();
        discardPile.getStyleClass().addAll(
                "uno-card", "discard-pile"
        );
        discardPile.setWrapText(true);
        discardPile.setDisable(true);

        VBox discardArea = new VBox(
                10, discardHeading, discardPile
        );
        discardArea.setAlignment(Pos.TOP_CENTER);

        HBox piles = new HBox(65, drawArea, discardArea);
        piles.setAlignment(Pos.TOP_CENTER);

        // Active color and last action.
        Label colorHeading = new Label("Active Color:");

        activeColor = new Label("—");
        activeColor.getStyleClass().add("active-color-value");

        HBox colorRow = new HBox(
                8, colorHeading, activeColor
        );
        colorRow.setAlignment(Pos.CENTER);

        actionMessage = new Label("Waiting for game...");
        actionMessage.setWrapText(true);
        actionMessage.setMaxWidth(Double.MAX_VALUE);
        actionMessage.setMinHeight(Region.USE_PREF_SIZE);
        actionMessage.getStyleClass().add("action-banner");

        VBox gameArea = new VBox(
                14, piles, colorRow, actionMessage
        );
        gameArea.setAlignment(Pos.CENTER);
        gameArea.getStyleClass().add("game-table-area");
        VBox.setVgrow(gameArea, Priority.ALWAYS);

        // Player's hand.
        handLabel = new Label("Your Hand");
        handLabel.getStyleClass().add("game-section-title");

        handCards = new HBox(10);
        handCards.setAlignment(Pos.CENTER_LEFT);
        handCards.getStyleClass().add("game-hand-cards");

        ScrollPane handScroll = new ScrollPane(handCards);
        handScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );
        handScroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );
        handScroll.setFitToWidth(false);
        handScroll.setFitToHeight(true);
        handScroll.setPrefViewportHeight(145);
        handScroll.setMinHeight(155);
        handScroll.setMaxWidth(Double.MAX_VALUE);
        handScroll.getStyleClass().add("hand-scroll");

        VBox handArea = new VBox(
                10, handLabel, handScroll
        );
        handArea.getStyleClass().add("game-hand-area");

        root.getChildren().addAll(
                topRow,
                playerScroll,
                gameArea,
                handArea
        );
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

    public void setOnCardPlayed(Consumer<Card> callback) {
        onCardPlayed = callback == null ? card -> {} : callback;
    }

    public void updateGameInfo(
            String playerName,
            int aiCardCount,
            Card topCard,
            String colorText,
            String message) {

        handLabel.setText("Your Hand (" + playerName + ")");
        actionMessage.setText(message);

        if (topCard != null) {
            discardPile.setText(getCardText(topCard));

            if (discardColorStyle != null) {
                discardPile.getStyleClass().remove(discardColorStyle);
            }

            discardColorStyle = "card-"
                    + topCard.getColor().name()
                    .toLowerCase(Locale.ROOT);

            discardPile.getStyleClass().add(discardColorStyle);
        }

        if (activeColorStyle != null) {
            activeColor.getStyleClass().remove(activeColorStyle);
            activeColorStyle = null;
        }

        if (colorText == null || colorText.isBlank()) {
            activeColor.setText("—");
        } else {
            String color = colorText.toLowerCase(Locale.ROOT);

            activeColor.setText(
                    color.substring(0, 1).toUpperCase(Locale.ROOT)
                            + color.substring(1)
            );

            activeColorStyle = "color-" + color;
            activeColor.getStyleClass().add(activeColorStyle);
        }
    }

    public void updatePlayerCardCounts(
            List<String> playerNames,
            List<String> handSizes) {

        playerInfo.getChildren().clear();

        if (playerNames == null
                || handSizes == null
                || playerNames.size() != handSizes.size()) {

            playerInfo.getChildren().add(
                    new Label("Player information unavailable")
            );
            return;
        }

        for (int i = 0; i < playerNames.size(); i++) {
            Label name = new Label(playerNames.get(i));
            name.setWrapText(true);
            name.setAlignment(Pos.CENTER);
            name.setMaxWidth(Double.MAX_VALUE);
            name.getStyleClass().add("game-player-name");

            Label count = new Label(
                    handSizes.get(i) + " cards"
            );
            count.getStyleClass().add("secondary-label");

            VBox playerBox = new VBox(6, name, count);
            playerBox.setAlignment(Pos.CENTER);
            playerBox.getStyleClass().addAll(
                    "player-box", "game-player-box"
            );

            playerInfo.getChildren().add(playerBox);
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
            cardButton.getStyleClass().addAll(
                    "uno-card",
                    "card-" + card.getColor().name()
                            .toLowerCase(Locale.ROOT)
            );

            cardButton.setOnAction(
                    event -> onCardPlayed.accept(card)
            );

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
        dialog.setTitle("Select Target Color");
        dialog.setHeaderText("Select Target Color");
        dialog.setResizable(false);

        if (root.getScene() != null) {
            dialog.initOwner(root.getScene().getWindow());

            // Dialogs have their own scene.
            dialog.getDialogPane().getStylesheets().addAll(
                    root.getScene().getStylesheets()
            );
        }

        dialog.getDialogPane().getStyleClass().add("color-picker");

        GridPane colors = new GridPane();
        colors.getStyleClass().add("color-picker-grid");

        colors.add(
                createColorButton(dialog, Card.Color.RED),
                0, 0
        );
        colors.add(
                createColorButton(dialog, Card.Color.BLUE),
                1, 0
        );
        colors.add(
                createColorButton(dialog, Card.Color.YELLOW),
                0, 1
        );
        colors.add(
                createColorButton(dialog, Card.Color.GREEN),
                1, 1
        );

        dialog.getDialogPane().setContent(colors);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        dialog.setResultConverter(button -> null);

        return dialog.showAndWait().orElse(null);
    }

    private Button createColorButton(
            Dialog<Card.Color> dialog,
            Card.Color color) {

        Button button = new Button(color.name());
        button.getStyleClass().addAll(
                "color-choice",
                "card-" + color.name().toLowerCase(Locale.ROOT)
        );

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

    private void showRules() {
        Alert rules = new Alert(Alert.AlertType.INFORMATION);
        rules.setTitle("UNO Rules");
        rules.setHeaderText("How to Play");

        rules.setContentText(
                "Be the first player to empty your hand.\n\n"
                        + "Match the active color or the top card's number "
                        + "or symbol.\n\n"
                        + "Skip: The next player loses their turn.\n\n"
                        + "Reverse: Changes direction. With two players, "
                        + "it acts like Skip.\n\n"
                        + "Draw Two: The next player draws 2 cards "
                        + "and loses their turn.\n\n"
                        + "Wild: Choose the active color.\n\n"
                        + "Wild Draw Four: Choose a color. The next player "
                        + "draws 4 cards and loses their turn. Play this only "
                        + "when you have no card matching the active color.\n\n"
                        + "Draw one card. In multiplayer, if it is playable, "
                        + "play it or press Draw Card again to keep it and pass. "
                        + "An unplayable drawn card ends your turn."
        );

        if (root.getScene() != null) {
            rules.initOwner(root.getScene().getWindow());
        }

        rules.getDialogPane().setPrefWidth(540);
        rules.showAndWait();
    }
}