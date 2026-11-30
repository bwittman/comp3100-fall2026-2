package uno.controller;

import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * Shows the UNO rules. Kept in the controller package so that
 * views only build the screen and never handle button clicks.
 */
final class RulesDialog {

    private static final String MENU_RULES =
            "Goal: Be the first player to empty your hand.\n\n"
                    + "Each player starts with 7 cards. Play a card that "
                    + "matches the active color or the top card's number "
                    + "or symbol.\n\n"
                    + "Skip: The next player loses their turn.\n\n"
                    + "Reverse: Changes the direction of play. With two "
                    + "players, it acts like Skip.\n\n"
                    + "Draw Two: The next player draws 2 cards and "
                    + "loses their turn.\n\n"
                    + "Wild: Choose the next active color.\n\n"
                    + "Wild Draw Four: Choose a color. The next player "
                    + "draws 4 cards and loses their turn. You may play "
                    + "this only when you have no card matching the "
                    + "active color.\n\n"
                    + "Drawing: Draw one card. If it is playable, you "
                    + "may play that card or press Keep Card to "
                    + "keep it and pass. An unplayable drawn card "
                    + "automatically ends your turn.";

    private static final String GAME_RULES =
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
                    + "An unplayable drawn card ends your turn.";

    private RulesDialog() {
    }

    static void showMenuRules(Stage owner) {
        show(owner, MENU_RULES);
    }

    static void showGameRules(Stage owner) {
        show(owner, GAME_RULES);
    }

    private static void show(Stage owner, String text) {
        Alert rules = new Alert(Alert.AlertType.INFORMATION);
        rules.setTitle("UNO Rules");
        rules.setHeaderText("How to Play");
        rules.setContentText(text);
        rules.initOwner(owner);
        rules.getDialogPane().setPrefWidth(540);
        rules.showAndWait();
    }
}
