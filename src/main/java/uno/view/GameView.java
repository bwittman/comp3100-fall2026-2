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
import javafx.scene.control.ContentDisplay;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import uno.model.Card;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashMap;
import java.util.Map;
import uno.SoundEffects;

public class GameView {

    private static final Pattern PLAYED_CARD_MESSAGE = Pattern.compile(
            "^.+ (?:drew and )?played: "
                    + "(?:[0-9]|Skip|Reverse|Draw 2|Wild|Wild Draw 4)"
                    + " - (Red|Blue|Green|Yellow)$"
    );

    private final VBox root;
    private final Button returnToLobbyButton;
    private final Button rulesButton;
    private final Button drawCardButton;

    private final HBox playerInfo;
    private final Label directionLabel;
    private final Label activeColor;
    private final Label actionMessage;
    private final Label handLabel;
    private final Button discardPile;
    private final HBox handCards;
    private final Label drawPile;

    private String discardColorStyle;
    private String activeColorStyle;

    private final Map<String, Image> cardImages = new HashMap<>();

    private final List<Button> handButtons = new ArrayList<>();
    private Consumer<Card> onCardPlayed = card -> {};

    private boolean playerControlsEnabled = false;
    private String previousDiscardId;
    private int previousHandSize = -1;
    private boolean wasMyTurn;
    // Null supports older controllers without playable-card IDs.
    // An empty set means no hand cards are playable.
    private Set<String> playableCardIds;

    public GameView() {
        root = new VBox(14);
        root.setMinSize(0, 0);
        root.getStyleClass().addAll("screen", "game-screen");

        // Top navigation stays visible outside the scrolling content.
        returnToLobbyButton = new Button("< Return to Lobby");

        rulesButton = new Button("[?] Rules");
        rulesButton.setOnAction(event -> showRules());

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        Button musicButton = new Button("Mute Music");
        musicButton.setId("music-button");

        HBox topRow = new HBox(
                12, returnToLobbyButton, topSpacer, musicButton, rulesButton
        );
        topRow.setAlignment(Pos.CENTER);
        topRow.setMinHeight(Region.USE_PREF_SIZE);

        // Players displayed in their original seating order.
        playerInfo = new HBox(10);
        playerInfo.setAlignment(Pos.CENTER);

        ScrollPane playerScroll = new ScrollPane(playerInfo);
        playerScroll.setFitToHeight(true);
        playerScroll.setFitToWidth(true);
        playerScroll.setMinWidth(0);
        playerScroll.setMaxWidth(Double.MAX_VALUE);
        playerScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );
        playerScroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );
        playerScroll.setMinHeight(112);
        playerScroll.setPrefHeight(112);
        playerScroll.setMaxHeight(112);
        playerScroll.getStyleClass().add("hand-scroll");

        directionLabel = new Label();
        directionLabel.getStyleClass().add("secondary-label");
        directionLabel.setWrapText(true);
        directionLabel.setAlignment(Pos.CENTER);
        directionLabel.setMaxWidth(Double.MAX_VALUE);
        directionLabel.setVisible(false);
        directionLabel.setManaged(false);

        VBox playersArea = new VBox(
                4, playerScroll, directionLabel
        );
        playersArea.setAlignment(Pos.CENTER);
        playersArea.setMinWidth(0);
        playersArea.setMinHeight(Region.USE_PREF_SIZE);

        // Draw pile.
        Label drawHeading = new Label("Draw Pile");
        drawHeading.getStyleClass().add("pile-label");

        drawPile = new Label();
        drawPile.getStyleClass().addAll("pile", "draw-pile-back");
        drawPile.setAccessibleText("Draw pile");

        drawCardButton = new Button("Draw Card");
        drawCardButton.getStyleClass().add("gameplay-button");
        drawCardButton.setDisable(true);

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

        // Only the color name is colored in this row.
        Label colorHeading = new Label("Active Color:");
        colorHeading.getStyleClass().add("active-color-heading");

        activeColor = new Label("\u2014");
        activeColor.getStyleClass().add("active-color-value");

        HBox colorRow = new HBox(
                8, colorHeading, activeColor
        );
        colorRow.setAlignment(Pos.CENTER);

        actionMessage = new Label("Waiting for game...");
        actionMessage.setWrapText(true);
        actionMessage.setMinWidth(0);
        actionMessage.setMaxWidth(Double.MAX_VALUE);
        actionMessage.setMinHeight(Region.USE_PREF_SIZE);
        actionMessage.getStyleClass().add("action-banner");

        VBox gameArea = new VBox(
                14, piles, colorRow, actionMessage
        );
        gameArea.setAlignment(Pos.CENTER);
        gameArea.setMinWidth(0);
        gameArea.setMaxWidth(880);
        VBox.setVgrow(gameArea, Priority.ALWAYS);
        gameArea.setMinHeight(Region.USE_PREF_SIZE);
        gameArea.getStyleClass().add("game-table-area");

        // Player's hand.
        handLabel = new Label("Your Hand");
        handLabel.setWrapText(true);
        handLabel.getStyleClass().add("game-section-title");

        handCards = new HBox(10);
        handCards.setAlignment(Pos.CENTER);

        // Preserve the full width of the cards so overflow scrolls.
        handCards.setMinWidth(Region.USE_PREF_SIZE);
        handCards.getStyleClass().add("game-hand-cards");

        ScrollPane handScroll = new ScrollPane(handCards);
        handScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        handScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        handScroll.setFitToWidth(true);
        handScroll.setFitToHeight(true);

        // Reserve enough space for the complete cards and scrollbar.
        handScroll.setMinHeight(165);
        handScroll.setPrefHeight(165);
        handScroll.setMaxHeight(165);
        handScroll.setMinWidth(0);
        handScroll.setPrefWidth(0);
        handScroll.setMaxWidth(Double.MAX_VALUE);
        handScroll.getStyleClass().add("hand-scroll");

        VBox handArea = new VBox(
                10, handLabel, handScroll
        );
        handArea.setMinWidth(0);
        handArea.setMaxWidth(Double.MAX_VALUE);
        handArea.setMinHeight(Region.USE_PREF_SIZE);
        handArea.getStyleClass().add("game-hand-area");

        // Scroll vertically when the window is too short.
        VBox content = new VBox(
                14, playersArea, gameArea, handArea
        );
        content.setAlignment(Pos.TOP_CENTER);
        content.setFillWidth(true);
        content.setMinWidth(0);
        content.setMaxWidth(Double.MAX_VALUE);
        content.setMinHeight(Region.USE_PREF_SIZE);

        ScrollPane contentScroll = new ScrollPane(content);
        contentScroll.setFitToWidth(true);
        contentScroll.setFitToHeight(true);
        contentScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );
        contentScroll.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );
        contentScroll.setMinSize(0, 0);
        contentScroll.setMaxSize(
                Double.MAX_VALUE,
                Double.MAX_VALUE
        );
        contentScroll.getStyleClass().add("hand-scroll");
        VBox.setVgrow(contentScroll, Priority.ALWAYS);

        root.getChildren().addAll(topRow, contentScroll);
    }

    public VBox getRoot() {
        return root;
    }

    public Button getReturnToLobbyButton() {
        return returnToLobbyButton;
    }

    public Button getDrawCardButton() {
        return drawCardButton;
    }

    public void setKeepCardAvailable(boolean available) {
        drawCardButton.setText(available ? "Keep Card" : "Draw Card");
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
        updateActionBanner(message);

        if (topCard != null) {
            setCardFace(discardPile, topCard);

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
            activeColor.setText("\u2014");
        } else {
            String color = colorText.trim().toLowerCase(Locale.ROOT);

            activeColor.setText(
                    color.substring(0, 1).toUpperCase(Locale.ROOT)
                            + color.substring(1)
            );

            activeColorStyle = "color-" + color;
            activeColor.getStyleClass().add(activeColorStyle);
        }
    }

    /**
     * Uses the played card's displayed color for the action text.
     * Wild messages already contain the chosen color.
     * Drawing, passing, and other messages use neutral text.
     */
    private void updateActionBanner(String message) {
        String text = message == null ? "" : message.trim();
        actionMessage.setText(text);

        // Remove the previous action's color before showing a new one.
        actionMessage.getStyleClass().removeAll(
                "color-red",
                "color-blue",
                "color-green",
                "color-yellow"
        );

        Matcher matcher = PLAYED_CARD_MESSAGE.matcher(text);

        if (matcher.matches()) {
            String color = matcher.group(1).toLowerCase(Locale.ROOT);
            actionMessage.getStyleClass().add("color-" + color);
        }
    }

    /**
     * Supports controllers that only supply names and hand sizes.
     */
    public void updatePlayerCardCounts(
            List<String> playerNames,
            List<String> handSizes) {

        playerInfo.getChildren().clear();
        directionLabel.setVisible(false);
        directionLabel.setManaged(false);

        if (!hasValidPlayerInformation(playerNames, handSizes)) {
            playerInfo.getChildren().add(
                    new Label("Player information unavailable")
            );
            return;
        }

        for (int i = 0; i < playerNames.size(); i++) {
            playerInfo.getChildren().add(
                    createPlayerBox(
                            playerNames.get(i),
                            handSizes.get(i),
                            false
                    )
            );
        }
    }

    /**
     * Displays every player in engine order, including the local player.
     */
    public void updatePlayerTurnOrder(
            List<String> playerNames,
            List<String> handSizes,
            int currentPlayerIndex,
            int localPlayerIndex,
            int turnDirection) {

        playerInfo.getChildren().clear();
        directionLabel.setVisible(false);
        directionLabel.setManaged(false);

        if (!hasValidPlayerInformation(playerNames, handSizes)) {
            playerInfo.getChildren().add(
                    new Label("Player information unavailable")
            );
            return;
        }

        boolean reverse = turnDirection < 0;

        for (int i = 0; i < playerNames.size(); i++) {
            if (i > 0) {
                Label arrow = new Label(
                        reverse ? "\u2190" : "\u2192"
                );
                arrow.getStyleClass().addAll(
                        "game-section-title", "color-blue"
                );
                arrow.setMinWidth(Region.USE_PREF_SIZE);
                arrow.setAccessibleText(
                        reverse
                                ? "Turn order moves left"
                                : "Turn order moves right"
                );

                playerInfo.getChildren().add(arrow);
            }

            String displayName = playerNames.get(i);

            if (i == localPlayerIndex) {
                displayName += " (You)";
            }

            playerInfo.getChildren().add(
                    createPlayerBox(
                            displayName,
                            handSizes.get(i),
                            i == currentPlayerIndex
                    )
            );
        }
    }

    private boolean hasValidPlayerInformation(
            List<String> playerNames,
            List<String> handSizes) {

        return playerNames != null
                && handSizes != null
                && playerNames.size() == handSizes.size();
    }

    private VBox createPlayerBox(
            String playerName,
            String handSize,
            boolean active) {

        Label name = new Label(playerName);
        name.setWrapText(true);
        name.setAlignment(Pos.CENTER);
        name.setMaxWidth(Double.MAX_VALUE);
        name.getStyleClass().add("game-player-name");

        Label count = new Label(handSize + " cards");
        count.getStyleClass().add("secondary-label");

        VBox playerBox = new VBox(6, name, count);
        playerBox.setAlignment(Pos.CENTER);
        playerBox.setMinWidth(110);
        playerBox.setPrefWidth(130);
        playerBox.getStyleClass().addAll(
                "player-box", "game-player-box"
        );

        if (active) {
            playerBox.getStyleClass().add("player-box-active");
        }

        playerBox.setAccessibleText(
                playerName + ", " + handSize + " cards"
                        + (active ? ", current turn" : "")
        );

        return playerBox;
    }

    /**
     * Supports older controllers without individual card filtering.
     */
    public void showHand(List<Card> cards) {
        showHand(cards, null);
    }

    /**
     * Displays the hand and remembers which card IDs may be played.
     * An empty allowed-card list disables every hand card.
     */
    public void showHand(
            List<Card> cards,
            List<String> allowedCardIds) {

        playableCardIds = allowedCardIds == null
                ? null
                : new HashSet<>(allowedCardIds);

        handCards.getChildren().clear();
        handButtons.clear();

        if (cards == null) {
            return;
        }

        for (Card card : cards) {
            Button cardButton = new Button();
            setCardFace(cardButton, card);
            cardButton.setWrapText(true);
            cardButton.setUserData(card.getId());
            cardButton.getStyleClass().addAll(
                    "uno-card",
                    "card-" + card.getColor().name()
                            .toLowerCase(Locale.ROOT)
            );

            cardButton.setOnAction(event -> {
                if (!cardButton.isDisabled()) {
                    onCardPlayed.accept(card);
                }
            });

            handButtons.add(cardButton);
            handCards.getChildren().add(cardButton);
        }

        updateHandAvailability();
    }

    /**
     * Combines turn availability with individual card playability.
     */
    private void updateHandAvailability() {
        for (Button cardButton : handButtons) {
            String cardId = (String) cardButton.getUserData();

            boolean playable = playerControlsEnabled
                    && (playableCardIds == null
                    || playableCardIds.contains(cardId));

            cardButton.setDisable(!playable);
            cardButton.getStyleClass().remove("card-disabled");

            if (!playable) {
                cardButton.getStyleClass().add("card-disabled");
            }
        }
    }

    public List<Button> getHandButtons() {
        return handButtons;
    }

    private void setCardFace(Button button, Card card) {
        String text = getCardText(card);
        button.setText(text);
        button.setAccessibleText(
                card.getColor() == Card.Color.WILD
                        ? text.replace('\n', ' ')
                        : card.getColor().name() + " " + text
        );

        Image image = cardImages.computeIfAbsent(
                getCardImageFileName(card), this::loadCardImage
        );

        if (image == null) {
            button.setGraphic(null);
            button.setContentDisplay(ContentDisplay.TEXT_ONLY);
            button.getStyleClass().remove("card-with-image");
            return;
        }

        ImageView picture = new ImageView(image);
        picture.setFitWidth(86);
        picture.setFitHeight(121);
        picture.setPreserveRatio(true);
        picture.setSmooth(true);
        picture.setMouseTransparent(true);
        picture.getStyleClass().add("card-face");

        button.setGraphic(picture);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);

        if (!button.getStyleClass().contains("card-with-image")) {
            button.getStyleClass().add("card-with-image");
        }
    }

    private Image loadCardImage(String fileName) {
        var resource = GameView.class.getResource("/cards/" + fileName);

        if (resource == null) {
            return null;
        }

        Image image = new Image(resource.toExternalForm());
        return image.isError() ? null : image;
    }

    private String getCardImageFileName(Card card) {
        return switch (card.getType()) {
            case WILD -> "WC.png";
            case WILD_DRAW_FOUR -> "W4.png";
            default -> {
                String color = card.getColor().name().substring(0, 1);
                String value = switch (card.getType()) {
                    case SKIP -> "S";
                    case REVERSE -> "R";
                    case DRAW_TWO -> "A2";
                    default -> getCardText(card);
                };
                yield color + value + ".png";
            }
        };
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

    public void updateSoundState(String discardId, int handSize, boolean myTurn) {
        if (previousDiscardId != null && discardId != null
                && !previousDiscardId.equals(discardId)) {
            SoundEffects.play(SoundEffects.Effect.PLAY_CARD);
        }

        if (previousHandSize >= 0 && handSize > previousHandSize) {
            SoundEffects.play(SoundEffects.Effect.DRAW_CARD);
        }

        if (myTurn && !wasMyTurn) {
            SoundEffects.play(SoundEffects.Effect.YOUR_TURN);
        }

        previousDiscardId = discardId;
        previousHandSize = handSize;
        wasMyTurn = myTurn;
    }

    public void setPlayerControlsEnabled(boolean enabled) {
        playerControlsEnabled = enabled;

        // Drawing remains available even when no hand card is playable.
        drawCardButton.setDisable(!enabled);

        updateHandAvailability();
    }

    public void updateDrawPileCount(int remainingCards) {
        drawPile.setAccessibleText(
                "Draw pile, " + remainingCards + " cards remaining"
        );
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
                        + "play it or press Keep Card to keep it and pass. "
                        + "An unplayable drawn card ends your turn."
        );

        if (root.getScene() != null) {
            rules.initOwner(root.getScene().getWindow());
        }

        rules.getDialogPane().setPrefWidth(540);
        rules.showAndWait();
    }
}