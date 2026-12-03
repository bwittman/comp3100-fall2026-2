package uno.view;

import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

/**
 * Builds the small text buttons in the corners of each screen: back,
 * rules and music. Views only build them; controllers (and
 * SoundController, for music) decide what they do.
 */
final class NavButtons {

    private NavButtons() {
    }

    /** A back button with a left chevron, for example "Main Menu". */
    static Button back(String text) {
        return create(text, icon("back-icon"));
    }

    /** The Rules button, with a gold question mark. */
    static Button rules() {
        Label mark = new Label("?");
        mark.getStyleClass().add("help-icon");
        return create("Rules", mark);
    }

    /** The music on/off button. SoundController finds it by its ID. */
    static Button music() {
        Button button = create("Music on", icon("music-icon"));
        button.setId("music-button");
        return button;
    }

    private static Region icon(String styleClass) {
        Region icon = new Region();
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    private static Button create(String text, Node icon) {
        Button button = new Button(text, icon);
        button.getStyleClass().add("nav-button");

        // Never shrink below the text, so labels are not cut off.
        button.setMinWidth(Region.USE_PREF_SIZE);
        return button;
    }
}
