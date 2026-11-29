package uno.view;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Displays the winner and match results.
 * Controllers provide the results and navigation actions.
 */
public class GameOverView {

    private final VBox root;
    private final Label winnerLabel;
    private final TableView<ResultEntry> resultsTable;
    private final Button mainMenuButton;
    private final Button returnToLobbyButton;

    /**
     * Creates an empty results screen for multiplayer integration.
     */
    public GameOverView() {
        root = new VBox();
        root.getStyleClass().add("screen");

        BorderPane layout = new BorderPane();
        VBox.setVgrow(layout, Priority.ALWAYS);
        root.getChildren().add(layout);

        Label title = new Label("Match Results");
        title.getStyleClass().add("title");

        winnerLabel = new Label("Waiting for results...");
        winnerLabel.getStyleClass().add("results-winner");
        winnerLabel.setWrapText(true);
        winnerLabel.setAlignment(Pos.CENTER);

        resultsTable = new TableView<>();
        resultsTable.setEditable(false);
        resultsTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );
        resultsTable.setPlaceholder(
                new Label("Results will appear here.")
        );
        resultsTable.getStyleClass().add("results-table");

        TableColumn<ResultEntry, String> rankColumn =
                new TableColumn<>("Rank");
        rankColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        Integer.toString(data.getValue().getRank())
                )
        );
        rankColumn.setMinWidth(65);
        rankColumn.setMaxWidth(90);

        TableColumn<ResultEntry, String> nameColumn =
                new TableColumn<>("Player Name");
        nameColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getPlayerName()
                )
        );
        nameColumn.setMinWidth(160);

        TableColumn<ResultEntry, String> typeColumn =
                new TableColumn<>("Type");
        typeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        data.getValue().getType()
                )
        );
        typeColumn.setMinWidth(90);
        typeColumn.setMaxWidth(120);

        TableColumn<ResultEntry, String> cardsColumn =
                new TableColumn<>("Cards Left");
        cardsColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        Integer.toString(data.getValue().getCardsLeft())
                )
        );
        cardsColumn.setMinWidth(100);
        cardsColumn.setMaxWidth(120);

        resultsTable.getColumns().add(rankColumn);
        resultsTable.getColumns().add(nameColumn);
        resultsTable.getColumns().add(typeColumn);
        resultsTable.getColumns().add(cardsColumn);

        // Preserve the ranking order supplied by the controller.
        for (TableColumn<ResultEntry, ?> column
                : resultsTable.getColumns()) {
            column.setSortable(false);
            column.setReorderable(false);
        }

        resultsTable.setRowFactory(table ->
                new TableRow<ResultEntry>() {
                    @Override
                    protected void updateItem(
                            ResultEntry entry,
                            boolean empty) {

                        super.updateItem(entry, empty);
                        getStyleClass().remove("results-winner-row");

                        if (!empty && entry != null
                                && entry.getRank() == 1) {
                            getStyleClass().add("results-winner-row");
                        }
                    }
                }
        );

        VBox resultsPanel = new VBox(
                24, title, winnerLabel, resultsTable
        );
        resultsPanel.setAlignment(Pos.CENTER);
        resultsPanel.setMaxWidth(700);
        resultsPanel.setMaxHeight(Region.USE_PREF_SIZE);
        resultsPanel.getStyleClass().add("results-panel");

        javafx.scene.layout.StackPane center =
                new javafx.scene.layout.StackPane(resultsPanel);
        layout.setCenter(center);

        mainMenuButton = new Button("< Main Menu");

        returnToLobbyButton = new Button("Return to Lobby");
        returnToLobbyButton.getStyleClass().add("button-primary");

        // Enabled when a controller supplies its navigation action.
        returnToLobbyButton.setDisable(true);
        returnToLobbyButton.onActionProperty().addListener(
                (observable, oldAction, newAction) ->
                        returnToLobbyButton.setDisable(newAction == null)
        );

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bottomBar = new HBox(
                16, mainMenuButton, spacer, returnToLobbyButton
        );
        bottomBar.setAlignment(Pos.CENTER);
        bottomBar.getStyleClass().add("results-bottom-bar");
        Button musicButton = new Button("Mute Music");
        musicButton.setId("music-button");
        bottomBar.getChildren().add(1, musicButton);

        layout.setBottom(bottomBar);
    }

    /**
     * Keeps compatibility with the existing two-player GameController.
     */
    public GameOverView(
            String winnerName,
            String playerName,
            int playerCards,
            String aiName,
            int aiCards) {

        this();

        boolean humanWon = winnerName.equals(playerName);

        ResultEntry human = new ResultEntry(
                humanWon ? 1 : 2,
                playerName,
                "Human",
                playerCards
        );

        ResultEntry ai = new ResultEntry(
                humanWon ? 2 : 1,
                aiName,
                "AI",
                aiCards
        );

        setResults(
                winnerName,
                humanWon ? "Human" : "AI",
                humanWon ? List.of(human, ai) : List.of(ai, human)
        );
    }

    /**
     * Displays results in the order supplied by the controller.
     */
    public void setResults(
            String winnerName,
            String winnerType,
            List<ResultEntry> entries) {

        winnerLabel.setText(
                "Winner: " + winnerName + " (" + winnerType + ")!"
        );
        resultsTable.getItems().setAll(entries);
    }

    public VBox getRoot() {
        return root;
    }

    public Button getMainMenuButton() {
        return mainMenuButton;
    }

    public Button getReturnToLobbyButton() {
        return returnToLobbyButton;
    }

    /**
     * Presentation data for one row in the results table.
     */
    public static class ResultEntry {

        private final int rank;
        private final String playerName;
        private final String type;
        private final int cardsLeft;

        public ResultEntry(
                int rank,
                String playerName,
                String type,
                int cardsLeft) {

            this.rank = rank;
            this.playerName = playerName;
            this.type = type;
            this.cardsLeft = cardsLeft;
        }

        public int getRank() {
            return rank;
        }

        public String getPlayerName() {
            return playerName;
        }

        public String getType() {
            return type;
        }

        public int getCardsLeft() {
            return cardsLeft;
        }
    }
}