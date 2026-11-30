package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Displays the join setup screen.
 * JoinGameController handles connecting and returning to the menu.
 */
public class JoinGameView {

    private final VBox root;
    private final TextField nameField;
    private final TextField ipField;
    private final Button connectButton;
    private final Button backButton;
    private final Label statusLabel;

    public JoinGameView() {
        root = new VBox();
        root.setAlignment(Pos.CENTER);
        root.getStyleClass().add("screen");

        VBox setupPanel = new VBox();
        setupPanel.getStyleClass().add("join-setup-panel");
        setupPanel.setMaxHeight(Region.USE_PREF_SIZE);

        Label title = new Label("Join Game");
        title.getStyleClass().add("join-setup-title");

        GridPane fields = new GridPane();
        fields.getStyleClass().add("join-setup-fields");

        nameField = new TextField();
        nameField.setPromptText("Enter your name");
        nameField.getStyleClass().add("join-setup-field");

        ipField = new TextField();
        ipField.setPromptText("Host IP or localhost");
        ipField.getStyleClass().add("join-setup-field");

        Label nameLabel = new Label("Player Name:");
        nameLabel.setLabelFor(nameField);

        Label ipLabel = new Label("Host IP:");
        ipLabel.setLabelFor(ipField);

        fields.add(nameLabel, 0, 0);
        fields.add(nameField, 1, 0);

        fields.add(ipLabel, 0, 1);
        fields.add(ipField, 1, 1);

        backButton = NavButtons.back("Main Menu");

        connectButton = new Button("Connect");
        connectButton.getStyleClass().addAll(
                "join-setup-button", "button-primary"
        );

        HBox buttons = new HBox(connectButton);
        buttons.getStyleClass().add("join-setup-buttons");

        // The controller writes connection and error messages here.
        statusLabel = new Label("");
        statusLabel.setWrapText(true);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setMinHeight(Region.USE_PREF_SIZE);
        statusLabel.getStyleClass().add("join-status");

        // Takes no space until there is a message, so this panel is
        // the same size as the Host Game panel.
        statusLabel.visibleProperty().bind(
                statusLabel.textProperty().isNotEmpty()
        );
        statusLabel.managedProperty().bind(statusLabel.visibleProperty());

        setupPanel.getChildren().addAll(
                title,
                fields,
                buttons,
                statusLabel
        );

        // Back to the menu at the top left, music at the top right.
        Region topSpacer = new Region();
        HBox.setHgrow(topSpacer, Priority.ALWAYS);

        HBox topRow = new HBox(backButton, topSpacer, NavButtons.music());
        topRow.setAlignment(Pos.CENTER);

        StackPane center = new StackPane(setupPanel);
        VBox.setVgrow(center, Priority.ALWAYS);

        root.getChildren().addAll(topRow, center);
    }

    public VBox getRoot() {
        return root;
    }

    public TextField getNameField() {
        return nameField;
    }

    public TextField getIpField() {
        return ipField;
    }

    public Button getConnectButton() {
        return connectButton;
    }

    public Button getBackButton() {
        return backButton;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }
}