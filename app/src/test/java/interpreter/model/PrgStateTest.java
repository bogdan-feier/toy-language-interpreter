package interpreter.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interpreter.exceptions.ADTException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import java.io.BufferedReader;
import java.io.StringReader;
import org.junit.jupiter.api.Test;

class PrgStateTest {
    @Test
    void ofPutsTheProgramOnTheStackAndStartsWithEmptyStructures() throws ADTException {
        IStmt program = new NopStmt();
        PrgState state = PrgState.of(program);

        assertEquals(program, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
        assertTrue(state.getSymTable().toMap().isEmpty());
        assertEquals(0, state.getOut().size());
        assertNotNull(state.getFileTable());
        assertTrue(state.getFileTable().toMap().isEmpty());
    }

    @Test
    void toStringShowsTheFileTable() {
        assertTrue(PrgState.of(new NopStmt()).toString().contains("FileTable:"));
    }

    @Test
    void toLogStringHasTheFiveSectionsTopOfStackFirst() {
        IStmt program = new NopStmt();
        PrgState state = PrgState.of(program);
        state.getSymTable().put("v", new IntValue(5));
        state.getOut().add(new IntValue(7));
        assertEquals(
                "Id: "
                        + state.getId()
                        + "\nExeStack:\n"
                        + program
                        + "\nSymTable:\nv --> 5\nOut:\n7\nFileTable:\nHeap:\n",
                state.toLogString());
    }

    @Test
    void toLogStringListsOpenFilesByName() {
        PrgState state = PrgState.of(new NopStmt());
        state.getFileTable()
                .put(new StringValue("test.in"), new BufferedReader(new StringReader("")));
        assertTrue(state.toLogString().endsWith("FileTable:\ntest.in\nHeap:\n"));
    }

    @Test
    void ofStartsWithAnEmptyHeap() {
        assertTrue(PrgState.of(new NopStmt()).getHeap().getContent().isEmpty());
    }

    @Test
    void toLogStringListsTheHeapSortedByAddress() {
        PrgState state = PrgState.of(new NopStmt());
        state.getHeap().allocate(new IntValue(20));
        state.getHeap().allocate(new IntValue(30));
        assertTrue(state.toLogString().endsWith("Heap:\n1 --> 20\n2 --> 30\n"));
    }

    @Test
    void idsAreDistinct() {
        PrgState first = PrgState.of(new NopStmt());
        PrgState second = PrgState.of(new NopStmt());
        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void idIsPrintedFirstInToStringAndInTheLog() {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.toString().startsWith("Id: " + state.getId()));
        assertTrue(state.toLogString().startsWith("Id: " + state.getId()));
    }

    @Test
    void isNotCompletedUntilTheStackIsEmpty() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        assertTrue(state.isNotCompleted());
        state.oneStep();
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepOnEmptyStackThrows() throws MyException {
        PrgState state = PrgState.of(new NopStmt());
        state.getExeStack().pop();
        assertThrows(StatementException.class, state::oneStep);
    }
}
