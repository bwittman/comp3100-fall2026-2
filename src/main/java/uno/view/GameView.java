package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashMap;
import java.util.Map;

/**
 * The game screen: players in turn order, the discard and draw piles,
 * the last action and the player's hand. Controllers fill it in and
 * attach the button handlers.
 */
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

    private boolean playerControlsEnabled = false;

    // IDs of the hand cards that may be played now.
    // Null allows every card; an empty set allows none.
    private Set<String> playableCardIds;

    public GameView() {
        root = new VBox(14);
        root.setMinSize(0, 0);
        root.getStyleClass().addAll("screen", "game-screen");

        // Top navigation stays visible outside the scrolling content.
        returnToLobbyButton = NavButtons.back("Return to Lobby");

        rulesButton = NavButtons.rules();

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topRow = new HBox(
                12,
                returnToLobbyButton,
                topSpacer,
                rulesButton,
                NavButtons.music()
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

        VBox playersArea = new VBox(4, playerScroll);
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

        activeColor = new Label("—");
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

        VBox handArea = new VBox(
                10, handLabel, createHandScroll(handCards)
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

    /** Scrolls the hand sideways when it holds more cards than fit. */
    private ScrollPane createHandScroll(HBox cards) {
        ScrollPane handScroll = new ScrollPane(cards);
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
        return handScroll;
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

    public Button getRulesButton() {
        return rulesButton;
    }

    /** Relabels Draw Card as Keep Card while a drawn card may be played. */
    public void setKeepCardAvailable(boolean available) {
        drawCardButton.setText(available ? "Keep Card" : "Draw Card");
    }

    /** Updates the hand title, action banner, discard pile and active color. */
    public void updateGameInfo(
            String playerName,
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
            activeColor.setText("—");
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
     * Displays every player in engine order, including the local player.
     */
    public void updatePlayerTurnOrder(
            List<String> playerNames,
            List<String> handSizes,
            int currentPlayerIndex,
            int localPlayerIndex,
            int turnDirection) {

        playerInfo.getChildren().clear();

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
                        reverse ? "←" : "→"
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

    /** Names and hand sizes must line up one to one. */
    private boolean hasValidPlayerInformation(
            List<String> playerNames,
            List<String> handSizes) {

        return playerNames != null
                && handSizes != null
                && playerNames.size() == handSizes.size();
    }

    /** One player's name and card count. The current player is highlighted. */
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

            // The card ID is kept on the button to check playability later.
            cardButton.setUserData(card.getId());
            cardButton.getStyleClass().addAll(
                    "uno-card",
                    "card-" + card.getColor().name()
                            .toLowerCase(Locale.ROOT)
            );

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

    /**
     * Returns the hand's card buttons in the same order as the cards
     * passed to showHand, so a controller can attach click handlers.
     */
    public List<Button> getHandButtons() {
        return handButtons;
    }

    /** Shows the card image, or the card's text if the image is missing. */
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

    /** Loads an image from src/main/resources/cards, or returns null. */
    private Image loadCardImage(String fileName) {
        var resource = GameView.class.getResource("/cards/" + fileName);

        if (resource == null) {
            return null;
        }

        Image image = new Image(resource.toExternalForm());
        return image.isError() ? null : image;
    }

    /**
     * Color letter plus value, for example R5.png, BS.png (Skip),
     * YR.png (Reverse) or GA2.png (Draw 2). Wilds are WC.png and W4.png.
     */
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

    /** Short card label, used when an image is missing. */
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

    /** Enables the hand and Draw button during the player's turn only. */
    public void setPlayerControlsEnabled(boolean enabled) {
        playerControlsEnabled = enabled;

        // Drawing remains available even when no hand card is playable.
        drawCardButton.setDisable(!enabled);

        updateHandAvailability();
    }

    /** Updates the draw pile's screen-reader text with the cards left. */
    public void updateDrawPileCount(int remainingCards) {
        drawPile.setAccessibleText(
                "Draw pile, " + remainingCards + " cards remaining"
        );
    }
}
