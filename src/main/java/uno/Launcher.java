package uno;

/**
 * Run this class to start UNO directly from the IDE.
 *
 * <p>Main extends javafx.application.Application. When the class with
 * main() is an Application subclass, Java checks for the JavaFX modules
 * before main() runs and stops with "JavaFX runtime components are
 * missing" if JavaFX is only on the classpath. This class is not an
 * Application, so that check is skipped and Main starts normally.
 */
public class Launcher {

    public static void main(String[] args) {
        Main.main(args);
    }
}
