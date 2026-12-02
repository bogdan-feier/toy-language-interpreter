package interpreter.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interpreter.exceptions.RepositoryException;
import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RepositoryTest {
    @TempDir Path dir;

    @Test
    void everyCallAppendsAnotherStateToTheLogFile() throws Exception {
        Path log = dir.resolve("log.txt");
        PrgState state = PrgState.of(new NopStmt());
        var repo = new Repository(state, log.toString());
        repo.logPrgStateExec(state);
        repo.logPrgStateExec(state);
        assertEquals(2, Files.readString(log).split("ExeStack:", -1).length - 1);
    }

    @Test
    void anUnwritableLogFileThrowsARepositoryException() {
        String bad = dir.resolve("no-such-folder/log.txt").toString();
        PrgState state = PrgState.of(new NopStmt());
        var repo = new Repository(state, bad);
        assertThrows(RepositoryException.class, () -> repo.logPrgStateExec(state));
    }

    @Test
    void theRepositoryStartsWithOnlyTheMainProgram() {
        PrgState main = PrgState.of(new NopStmt());
        var repo = new Repository(main, dir.resolve("log.txt").toString());
        assertEquals(1, repo.getPrgList().size());
        assertSame(main, repo.getPrgList().get(0));
    }

    @Test
    void getPrgListReturnsACopyOfTheList() {
        var repo = new Repository(PrgState.of(new NopStmt()), dir.resolve("log.txt").toString());
        List<PrgState> list = repo.getPrgList();
        list.add(PrgState.of(new NopStmt()));
        assertEquals(1, repo.getPrgList().size());
    }

    @Test
    void setPrgListReplacesTheStatesAndKeepsACopy() {
        var repo = new Repository(PrgState.of(new NopStmt()), dir.resolve("log.txt").toString());
        List<PrgState> newList = new ArrayList<>();
        newList.add(PrgState.of(new NopStmt()));
        newList.add(PrgState.of(new NopStmt()));
        repo.setPrgList(newList);
        newList.clear();
        assertEquals(2, repo.getPrgList().size());
    }

    @Test
    void logWritesTheIdOfTheStateThatWasPassed() throws Exception {
        Path log = dir.resolve("log.txt");
        PrgState main = PrgState.of(new NopStmt());
        PrgState other = PrgState.of(new NopStmt());
        var repo = new Repository(main, log.toString());
        repo.logPrgStateExec(other);
        assertTrue(Files.readString(log).startsWith("Id: " + other.getId()));
    }
}
