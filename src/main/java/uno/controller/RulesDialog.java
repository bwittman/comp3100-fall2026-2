package uno.controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

/**
 * Shows the UNO rules. Kept in the controller package so that
 * views only build the screen and never handle button clicks.
 */
final class RulesDialog {

    // Each pair is a heading and its explanation.
    private static final String[][] SECTIONS = {
            {"Goal", "Be the first player to get rid of every card. "
                    + "Everyone starts with 7."},
            {"Your turn", "Play a card that matches the active color, or "
                    + "the number or symbol on the discard pile. Cards you "
                    + "cannot play are dimmed."},
            {"Drawing", "If you cannot (or do not want to) play, draw one "
                    + "card. If it fits, you may play it straight away or "
                    + "keep it and pass. If it does not fit, your turn ends."},
            {"Skip", "The next player loses their turn."},
            {"Reverse", "Play changes direction. With two players it works "
                    + "like Skip."},
            {"Draw 2", "The next player draws two cards and loses their "
                    + "turn."},
            {"Wild", "Choose the next active color."},
            {"Wild Draw 4", "Choose a color; the next player draws four and "
                    + "loses their turn. Only allowed when you hold no card "
                    + "of the active color."},
            {"Leaving", "If a player leaves or disconnects mid-match, an AI "
                    + "finishes with their cards. If the host leaves, the "
                    + "match ends for everyone."}
    };

    // Text wraps at this width, so every line is shown in full.
    private static final double TEXT_WIDTH = 490;

    private RulesDialog() {
    }

    /** Shows the rules in a dialog styled like the rest of the game. */
    static void show(Stage owner) {
        VBox content = new VBox(10);

        for (String[] section : SECTIONS) {
            Text heading = new Text(section[0]);
            heading.getStyleClass().add("rules-heading");

            Text text = new Text(section[1]);
            text.setWrappingWidth(TEXT_WIDTH);
            text.getStyleClass().add("rules-text");

            content.getChildren().add(new VBox(2, heading, text));
        }

        Alert rules = new Alert(Alert.AlertType.INFORMATION);
        rules.setTitle("UNO");
        rules.setHeaderText("How to play");
        rules.setGraphic(null);
        rules.initOwner(owner);

        rules.getDialogPane().setContent(content);
        rules.getDialogPane().setPrefWidth(540);
        rules.getDialogPane().getStyleClass().add("rules-dialog");

        // Use the game's colors instead of the default dialog look.
        if (owner.getScene() != null) {
            rules.getDialogPane().getStylesheets().addAll(
                    owner.getScene().getStylesheets()
            );
        }

        rules.getDialogPane().lookupButton(ButtonType.OK)
                .getStyleClass().add("button-primary");

        rules.showAndWait();
    }
}
