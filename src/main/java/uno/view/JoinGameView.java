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
 * Displays the join setup screen.
 * JoinGameController handles connecting and returning to the menu.
 */
public class JoinGameView {

    private final VBox root;
    private final TextField nameField;
    private final TextField ipField;
    private final TextField portField;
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

        // The controller currently connects through port 5000.
        portField = new TextField("5000");
        portField.setEditable(false);
        portField.setFocusTraversable(false);
        portField.getStyleClass().addAll(
                "join-setup-field", "field-readonly"
        );

        Label nameLabel = new Label("Player Name:");
        nameLabel.setLabelFor(nameField);

        Label ipLabel = new Label("Host IP:");
        ipLabel.setLabelFor(ipField);

        Label portLabel = new Label("Port:");
        portLabel.setLabelFor(portField);

        fields.add(nameLabel, 0, 0);
        fields.add(nameField, 1, 0);

        fields.add(ipLabel, 0, 1);
        fields.add(ipField, 1, 1);

        fields.add(portLabel, 0, 2);
        fields.add(portField, 1, 2);

        backButton = new Button("Cancel");
        backButton.getStyleClass().add("join-setup-button");

        connectButton = new Button("Connect");
        connectButton.getStyleClass().addAll(
                "join-setup-button", "button-primary"
        );

        HBox buttons = new HBox(backButton, connectButton);
        buttons.getStyleClass().add("join-setup-buttons");

        // The controller writes connection and error messages here.
        statusLabel = new Label("");
        statusLabel.setWrapText(true);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        statusLabel.setMinHeight(Region.USE_PREF_SIZE);
        statusLabel.getStyleClass().add("join-status");

        setupPanel.getChildren().addAll(
                title,
                fields,
                buttons,
                statusLabel
        );

        root.getChildren().add(setupPanel);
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

    public TextField getPortField() {
        return portField;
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