package interpreter.model.stmt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ForkStmtTest {
    private static ValueExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    @Test
    void forkCreatesAChildWithACopyOfTheSymTableAndTheSharedStructures() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new IntType()).execute(parent);
        var body = new AssignStmt("v", num(32));

        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();

        assertNotEquals(parent.getId(), child.getId());
        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getOut(), child.getOut());
        assertSame(parent.getFileTable(), child.getFileTable());
        assertNotSame(parent.getSymTable(), child.getSymTable());

        child.oneStep();
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), parent.getSymTable().lookup("v"));
    }

    @Test
    void aChangeInTheParentIsNotSeenByTheChild() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        new VarDeclStmt("v", new IntType()).execute(parent);

        PrgState child = new ForkStmt(new NopStmt()).execute(parent).orElseThrow();
        new AssignStmt("v", num(7)).execute(parent);

        assertEquals(new IntValue(7), parent.getSymTable().lookup("v"));
        assertEquals(new IntValue(0), child.getSymTable().lookup("v"));
    }

    @Test
    void theChildHasItsOwnStackWithOnlyTheForkedStatement() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        var body = new PrintStmt(num(1));

        PrgState child = new ForkStmt(body).execute(parent).orElseThrow();

        assertNotSame(parent.getExeStack(), child.getExeStack());
        assertEquals(body, child.getExeStack().pop());
        assertTrue(child.getExeStack().isEmpty());
    }

    @Test
    void theHeapIsReallySharedBetweenParentAndChild() throws MyException {
        PrgState parent = PrgState.of(new NopStmt());
        PrgState child = new ForkStmt(new NopStmt()).execute(parent).orElseThrow();

        int address = child.getHeap().allocate(new IntValue(5));

        assertEquals(new IntValue(5), parent.getHeap().get(address));
    }

    @Test
    void otherStatementsCreateNoThread() throws MyException {
        PrgState state = PrgState.of(new NopStmt());

        assertEquals(Optional.empty(), new NopStmt().execute(state));
        assertEquals(Optional.empty(), new VarDeclStmt("v", new IntType()).execute(state));
        assertEquals(Optional.empty(), new AssignStmt("v", num(1)).execute(state));
        assertEquals(Optional.empty(), new PrintStmt(num(1)).execute(state));
        assertEquals(Optional.empty(), new CompStmt(new NopStmt(), new NopStmt()).execute(state));
    }

    @Test
    void toStringShowsTheForkedStatement() {
        assertEquals("fork(nop)", new ForkStmt(new NopStmt()).toString());
    }
}
