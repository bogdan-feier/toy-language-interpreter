package interpreter.view.gui;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.value.IValue;
import interpreter.model.value.StringValue;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

public class ProgramViewController {
    @FXML private TextField stateCount;
    @FXML private ListView<Integer> prgStateIds;
    @FXML private ListView<String> exeStack;
    @FXML private ListView<String> out;
    @FXML private ListView<String> fileTable;
    @FXML private TableView<Map.Entry<String, IValue>> symTable;
    @FXML private TableColumn<Map.Entry<String, IValue>, String> symName;
    @FXML private TableColumn<Map.Entry<String, IValue>, String> symValue;
    @FXML private TableView<Map.Entry<Integer, IValue>> heap;
    @FXML private TableColumn<Map.Entry<Integer, IValue>, Integer> heapAddress;
    @FXML private TableColumn<Map.Entry<Integer, IValue>, String> heapValue;
    @FXML private Button runButton;

    private Controller controller;

    @FXML
    private void initialize() {
        symName.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getKey()));
        symValue.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(c.getValue().getValue().toString()));
        heapAddress.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getKey()));
        heapValue.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(c.getValue().getValue().toString()));

        prgStateIds
                .getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldId, newId) -> showState(newId));
    }

    public void setController(Controller controller) {
        this.controller = controller;
        refresh();
    }

    private void refresh() {
        final Integer selected = prgStateIds.getSelectionModel().getSelectedItem();
        List<PrgState> states = controller.getPrgList();

        stateCount.setText(String.valueOf(states.size()));
        prgStateIds.getItems().setAll(states.stream().map(PrgState::getId).toList());

        if (!states.isEmpty()) {
            PrgState any = states.getFirst();
            heap.getItems().setAll(new TreeMap<>(any.getHeap().getContent()).entrySet());
            out.getItems().setAll(strings(any.getOut().toList()));
            fileTable
                    .getItems()
                    .setAll(
                            any.getFileTable().toMap().keySet().stream()
                                    .map(StringValue::value)
                                    .toList());
        }

        if (selected != null && prgStateIds.getItems().contains(selected)) {
            prgStateIds.getSelectionModel().select(selected);
        } else {
            prgStateIds.getSelectionModel().selectFirst();
        }
        // the listener runs only when the selected id changes, so redraw the thread here
        showState(prgStateIds.getSelectionModel().getSelectedItem());
    }

    private void showState(Integer id) {
        symTable.getItems().clear();
        exeStack.getItems().clear();
        if (id == null) {
            return;
        }
        controller.getPrgList().stream()
                .filter(p -> p.getId() == id)
                .findFirst()
                .ifPresent(
                        p -> {
                            symTable.getItems()
                                    .setAll(new TreeMap<>(p.getSymTable().toMap()).entrySet());
                            exeStack.getItems().setAll(strings(p.getExeStack().toList()));
                        });
    }

    private static List<String> strings(Collection<?> values) {
        return values.stream().map(Object::toString).toList();
    }

    @FXML
    private void handleRunOneStep() {
        try {
            controller.runOneRound();
        } catch (MyException e) {
            runButton.setDisable(true);
            refresh();
            new Alert(Alert.AlertType.ERROR, "Execution error: " + e.getMessage()).showAndWait();
            return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        refresh();
        if (controller.isFinished()) {
            runButton.setDisable(true);
            controller.shutdown();
            new Alert(Alert.AlertType.INFORMATION, "The program has finished.").showAndWait();
        }
    }
}
