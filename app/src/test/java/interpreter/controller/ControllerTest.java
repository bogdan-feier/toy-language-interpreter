package interpreter.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import interpreter.view.Examples;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ControllerTest {
    @TempDir Path dir;

    private String logPath() {
        return dir.resolve("log.txt").toString();
    }

    private PrgState newState(IStmt program) {
        return PrgState.of(program);
    }

    private PrgState run(IStmt program) throws Exception {
        PrgState state = PrgState.of(program);
        new Controller(new Repository(state, logPath()), false).allStep();
        return state;
    }

    @Test
    void example1PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX1);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(1, state.getOut().size());
        assertEquals(new IntValue(2), state.getOut().get(0));
        assertEquals(new IntValue(2), state.getSymTable().lookup("v"));
    }

    @Test
    void example2PrintsEighteen() throws Exception {
        PrgState state = run(Examples.EX2);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(18), state.getOut().get(0));
    }

    @Test
    void example3PrintsTwo() throws Exception {
        PrgState state = run(Examples.EX3);
        assertTrue(state.getExeStack().isEmpty());
        assertEquals(new IntValue(2), state.getOut().get(0));
    }

    @Test
    void errorInsideAProgramStopsExecutionWithAnException() {
        IStmt declaredTwice =
                new CompStmt(
                        new VarDeclStmt("v", new IntType()), new VarDeclStmt("v", new IntType()));
        PrgState state = newState(declaredTwice);
        Controller controller = new Controller(new Repository(state, logPath()), false);
        assertThrows(StatementException.class, controller::allStep);
    }

    @Test
    void logFileContainsTheFourSectionsInOrder() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        int a = log.indexOf("ExeStack:");
        int b = log.indexOf("SymTable:");
        int c = log.indexOf("Out:");
        int d = log.indexOf("FileTable:");
        assertTrue(0 <= a && a < b && b < c && c < d);
    }

    @Test
    void logFileHasTwoStatesPerRound() throws Exception {
        run(Examples.EX1);
        String log = Files.readString(dir.resolve("log.txt"));
        assertEquals(10, log.split("ExeStack:", -1).length - 1);
        assertTrue(log.contains("Out:\n2\n"));
    }

    @Test
    void fileExampleReadsBothNumbersAndClosesTheFile() throws Exception {
        Path in = dir.resolve("test.in");
        Files.writeString(in, "15\n50\n");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(15), s.getOut().get(0));
        assertEquals(new IntValue(50), s.getOut().get(1));
        assertTrue(s.getFileTable().toMap().isEmpty());
    }

    @Test
    void fileExampleOnAnEmptyFilePrintsZeroTwice() throws Exception {
        Path in = dir.resolve("empty.in");
        Files.writeString(in, "");
        PrgState s = run(Examples.fileExample(in.toString()));
        assertEquals(new IntValue(0), s.getOut().get(0));
        assertEquals(new IntValue(0), s.getOut().get(1));
    }

    @Test
    void example5PrintsFive() throws Exception {
        PrgState s = run(Examples.EX5);
        assertEquals(new IntValue(5), s.getOut().get(0));
    }

    @Test
    void garbageCollectorRemovesALocationNoVariableReachesAnymore() throws Exception {
        // Ref int v; new(v, 20); new(v, 30); nop
        // The collector runs at the start of every round, so the final nop gives it
        // one more round after the second new.
        IStmt program =
                new CompStmt(
                        new VarDeclStmt("v", new RefType(new IntType())),
                        new CompStmt(
                                new NewStmt("v", new ValueExp(new IntValue(20))),
                                new CompStmt(
                                        new NewStmt("v", new ValueExp(new IntValue(30))),
                                        new NopStmt())));
        PrgState state = run(program);
        assertEquals(Set.of(2), state.getHeap().getContent().keySet());
        assertEquals(new IntValue(30), state.getHeap().get(2));
    }

    @Test
    void example6LeavesTwoLocationsAndPrintsTwoReferences() throws Exception {
        PrgState s = run(Examples.EX6);
        assertEquals(new RefValue(1, new IntType()), s.getOut().get(0));
        assertEquals(new RefValue(2, new RefType(new IntType())), s.getOut().get(1));
        assertEquals(Set.of(1, 2), s.getHeap().getContent().keySet());
        assertEquals(new IntValue(20), s.getHeap().get(1));
        assertEquals(new RefValue(1, new IntType()), s.getHeap().get(2));
    }

    @Test
    void example7Prints20And25() throws Exception {
        PrgState s = run(Examples.EX7);
        assertEquals(new IntValue(20), s.getOut().get(0));
        assertEquals(new IntValue(25), s.getOut().get(1));
    }

    @Test
    void example8Prints20And35AndChangesTheHeap() throws Exception {
        PrgState s = run(Examples.EX8);
        assertEquals(new IntValue(20), s.getOut().get(0));
        assertEquals(new IntValue(35), s.getOut().get(1));
        assertEquals(Set.of(1), s.getHeap().getContent().keySet());
        assertEquals(new IntValue(30), s.getHeap().get(1));
    }

    @Test
    void example9Prints20BecauseTheSafeCollectorKeepsLocationOne() throws Exception {
        PrgState s = run(Examples.EX9);
        assertEquals(1, s.getOut().size());
        assertEquals(new IntValue(20), s.getOut().get(0));
        assertEquals(Set.of(1, 2, 3), s.getHeap().getContent().keySet());
    }

    @Test
    void example10CountsDownFromFourToZero() throws Exception {
        PrgState s = run(Examples.EX10);
        assertEquals(5, s.getOut().size());
        for (int i = 0; i < 5; i++) {
            assertEquals(new IntValue(4 - i), s.getOut().get(i));
        }
    }

    @Test
    void removeCompletedPrgKeepsOnlyTheRunningStates() throws Exception {
        PrgState running = newState(new NopStmt());
        PrgState completed = newState(new NopStmt());
        completed.getExeStack().pop();
        Controller controller = new Controller(new Repository(running, logPath()), false);

        List<PrgState> left = controller.removeCompletedPrg(List.of(running, completed));

        assertEquals(1, left.size());
        assertSame(running, left.get(0));
    }

    @Test
    void example11GivesTheResultOfTheLab() throws Exception {
        PrgState main = run(Examples.EX11);

        assertTrue(main.getExeStack().isEmpty());
        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), main.getSymTable().lookup("a"));
        assertEquals(Map.of(1, new IntValue(30)), main.getHeap().getContent());
        // the order of the values depends on the threads, so compare them sorted
        List<Integer> out =
                main.getOut().toList().stream().map(v -> ((IntValue) v).value()).sorted().toList();
        assertEquals(List.of(10, 30, 30, 32), out);
    }

    @Test
    void theLogShowsTheMainThreadAndTheChildThread() throws Exception {
        run(Examples.EX11);
        String log = Files.readString(dir.resolve("log.txt"));
        assertTrue(log.contains("Id: "));
        long differentIds = log.lines().filter(l -> l.startsWith("Id: ")).distinct().count();
        assertEquals(2, differentIds);
    }

    @Test
    void anErrorInAChildThreadReachesTheCaller() {
        // the child assigns a variable that was never declared
        IStmt program =
                new CompStmt(
                        new ForkStmt(new AssignStmt("x", new ValueExp(new IntValue(1)))),
                        new NopStmt());
        PrgState state = newState(program);
        Controller controller = new Controller(new Repository(state, logPath()), false);
        assertThrows(StatementException.class, controller::allStep);
    }

    @Test
    void garbageCollectorKeepsALocationReachableOnlyFromAChildThread() throws Exception {
        PrgState main = newState(new NopStmt());
        PrgState child = new ForkStmt(new NopStmt()).execute(main).orElseThrow();
        int kept = main.getHeap().allocate(new IntValue(5));
        child.getSymTable().put("a", new RefValue(kept, new IntType()));
        Controller controller = new Controller(new Repository(main, logPath()), false);
        int garbage = main.getHeap().allocate(new IntValue(6));

        controller.collectGarbage(List.of(main, child));

        assertTrue(main.getHeap().isDefined(kept));
        assertFalse(main.getHeap().isDefined(garbage));
    }
}
