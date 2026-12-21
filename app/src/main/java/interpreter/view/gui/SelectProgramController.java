package interpreter.view.gui;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.adt.MyDictionary;
import interpreter.model.stmt.IStmt;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import java.io.IOException;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.stage.Stage;

public class SelectProgramController {
    @FXML private ListView<IStmt> programs;
    @FXML private Button runButton;

    @FXML
    private void initialize() {
        programs.getItems().setAll(Examples.all());
        runButton
                .disableProperty()
                .bind(programs.getSelectionModel().selectedItemProperty().isNull());
        programs.setOnMouseClicked(
                e -> {
                    if (e.getClickCount() == 2 && !programs.getSelectionModel().isEmpty()) {
                        handleRun();
                    }
                });
    }

    @FXML
    private void handleRun() {
        IStmt program = programs.getSelectionModel().getSelectedItem();
        int number = programs.getSelectionModel().getSelectedIndex() + 1;
        try {
            program.typecheck(new MyDictionary<>());
            var repo = new Repository(PrgState.of(program), "log" + number + ".txt");
            openProgramWindow(new Controller(repo, true), "Example " + number);
        } catch (MyException e) {
            showError("The program is not well typed:\n" + e.getMessage());
        } catch (IOException e) {
            showError("Cannot open the program window: " + e.getMessage());
        }
    }

    private void openProgramWindow(Controller controller, String title) throws IOException {
        var loader = new FXMLLoader(getClass().getResource("program-view.fxml"));
        Parent root = loader.load();
        ProgramViewController view = loader.getController();
        view.setController(controller);

        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.setOnHidden(e -> controller.shutdown());
        stage.show();
    }

    private static void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
