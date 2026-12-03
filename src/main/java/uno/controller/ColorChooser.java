package uno.controller;

import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import uno.model.Card;

import java.util.Locale;

/**
 * Asks the player to pick a color after playing a Wild card.
 * Kept in the controller package because its buttons have handlers.
 */
final class ColorChooser {

    private ColorChooser() {
    }

    /**
     * @return the chosen color, or null if the player canceled
     */
    static Card.Color choose(Stage owner) {
        Dialog<Card.Color> dialog = new Dialog<>();
        dialog.setTitle("Select Target Color");
        dialog.setHeaderText("Select Target Color");
        dialog.setResizable(false);
        dialog.initOwner(owner);

        if (owner.getScene() != null) {
            dialog.getDialogPane().getStylesheets().addAll(
                    owner.getScene().getStylesheets()
            );
        }

        dialog.getDialogPane().getStyleClass().add("color-picker");

        GridPane colors = new GridPane();
        colors.getStyleClass().add("color-picker-grid");
        colors.add(createColorButton(dialog, Card.Color.RED), 0, 0);
        colors.add(createColorButton(dialog, Card.Color.BLUE), 1, 0);
        colors.add(createColorButton(dialog, Card.Color.YELLOW), 0, 1);
        colors.add(createColorButton(dialog, Card.Color.GREEN), 1, 1);

        dialog.getDialogPane().setContent(colors);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);

        // Only the color buttons set a result; Cancel or closing returns null.
        dialog.setResultConverter(button -> null);

        return dialog.showAndWait().orElse(null);
    }

    /** A button that closes the dialog with its color as the result. */
    private static Button createColorButton(
            Dialog<Card.Color> dialog,
            Card.Color color) {

        Button button = new Button(color.name());
        button.getStyleClass().addAll(
                "color-choice",
                "card-" + color.name().toLowerCase(Locale.ROOT)
        );

        button.setOnAction(event -> {
            dialog.setResult(color);
            dialog.close();
        });

        return button;
    }
}
