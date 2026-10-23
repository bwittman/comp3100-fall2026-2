
package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

public class JoinGameView {

    private final VBox root;
    private final TextField nameField;
    private final TextField ipField;
    private final TextField portField;
    private final Button connectButton;
    private final Button backButton;
    private final Label statusLabel;

    public JoinGameView() {
        root = new VBox(12);
        root.setAlignment(Pos.CENTER);
        root.setMaxWidth(360);

        Label title = new Label("Join UNO Game");
        title.getStyleClass().add("game-title");

        nameField = new TextField();
        nameField.setPromptText("Your player name");

        ipField = new TextField();
        ipField.setPromptText("Host IP address");

        portField = new TextField("5000");
        portField.setPromptText("Port");

        connectButton = new Button("Connect");
        backButton = new Button("Back");

        statusLabel = new Label("");
        statusLabel.setWrapText(true);

        root.getChildren().addAll(
                title,
                new Label("Player Name"),
                nameField,
                new Label("Host IP Address"),
                ipField,
                new Label("Port"),
                portField,
                connectButton,
                backButton,
                statusLabel
        );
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
