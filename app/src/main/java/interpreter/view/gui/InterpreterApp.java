package interpreter.view.gui;

import java.io.IOException;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.stage.Stage;

public class InterpreterApp extends Application {
    @Override
    public void start(Stage stage) throws IOException {
        stage.setScene(new Scene(new Label("JavaFX works"), 300, 200));
        stage.setTitle("Toy interpreter");
        stage.show();
    }
}
