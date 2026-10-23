
package uno.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Displays the host setup screen.
 * HostGameController handles the button actions.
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
        root.setPadding(new Insets(20));

        // Groups the setup fields and buttons into one panel.
        VBox setupPanel = new VBox();
        setupPanel.getStyleClass().add("host-setup-panel");

        Label title = new Label("Host Game");
        title.getStyleClass().add("host-setup-title");

        // GridPane arranges labels and fields into rows and columns.
        GridPane fields = new GridPane();
        fields.getStyleClass().add("host-setup-fields");

        Label playerNameLabel = new Label("Player Name:");
        Label portLabel = new Label("Port:");
        Label maxPlayersLabel = new Label("Max Players:");

        playerNameField = new TextField();
        playerNameField.setPromptText("Enter your name");
        playerNameField.getStyleClass().add("host-setup-field");

        portField = new TextField("5000");
        portField.getStyleClass().add("host-setup-field");

        // The total includes the host, other players, and AI players.
        maxPlayersField = new TextField("6");
        maxPlayersField.getStyleClass().add("host-setup-field");

        fields.add(playerNameLabel, 0, 0);
        fields.add(playerNameField, 1, 0);
        fields.add(portLabel, 0, 1);
        fields.add(portField, 1, 1);
        fields.add(maxPlayersLabel, 0, 2);
        fields.add(maxPlayersField, 1, 2);

        createButton = new Button("Create");
        createButton.getStyleClass().add("host-setup-button");

        cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("host-setup-button");

        HBox buttons = new HBox(cancelButton, createButton);
        buttons.getStyleClass().add("host-setup-buttons");

        setupPanel.getChildren().addAll(title, fields, buttons);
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
