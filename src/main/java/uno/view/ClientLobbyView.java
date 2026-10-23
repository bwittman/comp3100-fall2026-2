
package uno.view;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class ClientLobbyView {

    private final VBox root;
    private final Label statusLabel;
    private final VBox playerList;
    private final Button leaveButton;

    public ClientLobbyView() {
        root = new VBox(16);
        root.setAlignment(Pos.CENTER);

        Label title = new Label("UNO Lobby");
        title.getStyleClass().add("game-title");

        statusLabel = new Label("Waiting for lobby updates...");
        playerList = new VBox(8);
        playerList.setAlignment(Pos.CENTER);

        leaveButton = new Button("Leave Lobby");

        root.getChildren().addAll(
                title, statusLabel, playerList, leaveButton);
    }

    public VBox getRoot() {
        return root;
    }

    public Label getStatusLabel() {
        return statusLabel;
    }

    public VBox getPlayerList() {
        return playerList;
    }

    public Button getLeaveButton() {
        return leaveButton;
    }
}
