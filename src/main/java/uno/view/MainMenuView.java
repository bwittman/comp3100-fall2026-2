package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;

/**
 * Displays the main menu.
 * MainMenuController handles Host Game, Join Game and Rules.
 */
public class MainMenuView {

    // Cards shown fanned out above the title, left to right.
    private static final String[] FAN_CARDS = {
            "BR.png", "Y7.png", "W4.png", "GS.png", "RA2.png"
    };

    private final VBox root;
    private final Button hostButton;
    private final Button joinButton;
    private final Button rulesButton;

    public MainMenuView() {
        root = new VBox();
        root.getStyleClass().add("screen");
        root.getStyleClass().add("main-menu-screen");

        BorderPane layout = new BorderPane();
        VBox.setVgrow(layout, Priority.ALWAYS);

        // Rules at the top left, music at the top right.
        rulesButton = NavButtons.help("Rules");

        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topRow = new HBox(rulesButton, topSpacer, NavButtons.music());
        topRow.setAlignment(Pos.CENTER);
        layout.setTop(topRow);

        // Centered cards, title and navigation.
        Label title = new Label("UNO");
        title.getStyleClass().add("menu-title");

        Label subtitle = new Label("The Classic Card Game");
        subtitle.getStyleClass().add("menu-subtitle");

        hostButton = new Button("Host Game");
        hostButton.getStyleClass().addAll(
                "menu-button", "button-primary"
        );

        joinButton = new Button("Join Game");
        joinButton.getStyleClass().add("menu-button");

        VBox center = new VBox(
                10,
                createCardFan(),
                title,
                subtitle,
                hostButton,
                joinButton
        );
        // Pull the subtitle up under the large title, and lift the
        // whole group a little above the middle of the window.
        VBox.setMargin(subtitle, new Insets(-18, 0, 0, 0));
        VBox.setMargin(hostButton, new Insets(18, 0, 0, 0));
        center.setPadding(new Insets(0, 0, 70, 0));
        center.setAlignment(Pos.CENTER);
        layout.setCenter(center);

        root.getChildren().add(layout);
    }

    /** Fans five of the game's card images out above the title. */
    private StackPane createCardFan() {
        StackPane fan = new StackPane();
        fan.getStyleClass().add("menu-card-fan");

        for (int i = 0; i < FAN_CARDS.length; i++) {
            URL resource = MainMenuView.class.getResource(
                    "/cards/" + FAN_CARDS[i]
            );

            if (resource != null) {
                ImageView card = new ImageView(
                        new Image(resource.toExternalForm())
                );
                // Same size for every card, even if a file is a pixel off.
                card.setFitWidth(100);
                card.setFitHeight(150);
                card.setSmooth(true);
                card.getStyleClass().add("menu-fan-card");

                // -2 to 2: tilt and spread each card from the middle.
                int offset = i - FAN_CARDS.length / 2;
                card.setRotate(offset * 10);
                card.setTranslateX(offset * 64);
                card.setTranslateY(Math.abs(offset) * 10);

                fan.getChildren().add(card);
            }
        }

        return fan;
    }

    public VBox getRoot() {
        return root;
    }

    public Button getHostButton() {
        return hostButton;
    }

    public Button getJoinButton() {
        return joinButton;
    }

    public Button getRulesButton() {
        return rulesButton;
    }
}
