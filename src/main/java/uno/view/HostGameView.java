package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Displays the host setup screen.
 * HostGameController handles creating and cancelling the game.
 */
public class HostGameView {

    private final VBox root;
    private final TextField playerNameField;
    private final TextField portField;
    private final TextField maxPlayersField;
    private final Button createButton;
    private final Button cancelButton;

    public HostGameView() {
        root = new VBox();
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("screen");

        VBox setupPanel = new VBox();
        setupPanel.getStyleClass().add("host-setup-panel");
        setupPanel.setMaxHeight(Region.USE_PREF_SIZE);

        Label title = new Label("Host Game");
        title.getStyleClass().add("host-setup-title");

        GridPane fields = new GridPane();
        fields.getStyleClass().add("host-setup-fields");

        playerNameField = new TextField();
        playerNameField.setPromptText("Enter your name");
        playerNameField.getStyleClass().add("host-setup-field");

        // Retained for controller compatibility, but not displayed.
        portField = new TextField("5000");
        portField.setEditable(false);
        portField.setFocusTraversable(false);
        portField.setVisible(false);
        portField.setManaged(false);

        maxPlayersField = new TextField("6");
        maxPlayersField.getStyleClass().add("host-setup-field");

        Label playerNameLabel = new Label("Player Name:");
        playerNameLabel.setLabelFor(playerNameField);

        Label maxPlayersLabel = new Label("Max Players:");
        maxPlayersLabel.setLabelFor(maxPlayersField);

        fields.add(playerNameLabel, 0, 0);
        fields.add(playerNameField, 1, 0);

        fields.add(maxPlayersLabel, 0, 1);
        fields.add(maxPlayersField, 1, 1);

        cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("host-setup-button");

        createButton = new Button("Create");
        createButton.getStyleClass().addAll(
                "host-setup-button", "button-primary"
        );

        HBox buttons = new HBox(cancelButton, createButton);
        buttons.getStyleClass().add("host-setup-buttons");

        setupPanel.getChildren().addAll(title, fields, buttons);
        Button musicButton = new Button("Mute Music");
        musicButton.setId("music-button");
        setupPanel.getChildren().add(musicButton);

        root.getChildren().add(setupPanel);
    }

    public VBox getRoot() {
        return root;
    }

    public TextField getPlayerNameField() {
        return playerNameField;
    }

    public TextField getPortField() {
        return portField;
    }

    public TextField getMaxPlayersField() {
        return maxPlayersField;
    }

    public Button getCreateButton() {
        return createButton;
    }

    public Button getCancelButton() {
        return cancelButton;
    }
}