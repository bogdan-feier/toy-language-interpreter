package interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interpreter.controller.Controller;
import interpreter.model.PrgState;
import interpreter.model.stmt.IStmt;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RunOneRoundTest {
    @TempDir Path dir;

    private Controller controllerFor(IStmt program) {
        String log = dir.resolve("log.txt").toString();
        return new Controller(new Repository(PrgState.of(program), log), false);
    }

    @Test
    void forkCreatesASecondProgramStateInTheSameRound() throws Exception {
        Controller controller = controllerFor(Examples.EX11);
        int maxStates = 0;
        while (controller.runOneRound()) {
            maxStates = Math.max(maxStates, controller.getPrgList().size());
        }
        assertEquals(2, maxStates);
        assertTrue(controller.isFinished());
    }

    @Test
    void roundByRoundGivesTheOutputOfTheLab() throws Exception {
        Controller controller = controllerFor(Examples.EX11);
        while (controller.runOneRound()) {}
        List<String> output =
                controller.getPrgList().getFirst().getOut().toList().stream()
                        .map(Object::toString)
                        .toList();
        assertEquals(List.of("10", "30", "32", "30"), output);
    }

    @Test
    void aFinishedProgramIsNotExecutedAgain() throws Exception {
        Controller controller = controllerFor(Examples.EX1);
        while (controller.runOneRound()) {}
        assertFalse(controller.runOneRound());
    }
}
