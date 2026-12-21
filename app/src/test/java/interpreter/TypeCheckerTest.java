package interpreter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interpreter.exceptions.MyException;
import interpreter.exceptions.TypeCheckException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.MyDictionary;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.IExp;
import interpreter.model.exp.LogicExp;
import interpreter.model.exp.LogicOp;
import interpreter.model.exp.ReadHeapExp;
import interpreter.model.exp.RelOp;
import interpreter.model.exp.RelationalExp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CloseRFileStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.IfStmt;
import interpreter.model.stmt.NewStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.OpenRFileStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.ReadFileStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.stmt.WhileStmt;
import interpreter.model.stmt.WriteHeapStmt;
import interpreter.model.type.BoolType;
import interpreter.model.type.IType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.type.StringType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import interpreter.view.Examples;
import java.util.List;
import org.junit.jupiter.api.Test;

class TypeCheckerTest {
    private static IDictionary<String, IType> emptyEnv() {
        return new MyDictionary<>();
    }

    private static IDictionary<String, IType> envWith(String name, IType type) {
        IDictionary<String, IType> env = emptyEnv();
        env.put(name, type);
        return env;
    }

    private static IExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    private static IExp bool(boolean b) {
        return new ValueExp(new BoolValue(b));
    }

    private static IExp str(String s) {
        return new ValueExp(new StringValue(s));
    }

    private static IExp var(String name) {
        return new VarExp(name);
    }

    // chains the statements with CompStmt: seq(a, b, c) = a; (b; c)
    private static IStmt seq(IStmt first, IStmt... rest) {
        if (rest.length == 0) {
            return first;
        }
        IStmt tail = rest[rest.length - 1];
        for (int i = rest.length - 2; i >= 0; i--) {
            tail = new CompStmt(rest[i], tail);
        }
        return new CompStmt(first, tail);
    }

    private static void assertRejected(IStmt program) {
        assertThrows(TypeCheckException.class, () -> program.typecheck(emptyEnv()));
    }

    private static void assertAccepted(IStmt program) throws MyException {
        program.typecheck(emptyEnv());
    }

    @Test
    void valuesHaveTheTypeOfTheirValue() throws MyException {
        assertEquals(new IntType(), num(1).typecheck(emptyEnv()));
        assertEquals(new BoolType(), bool(true).typecheck(emptyEnv()));
        assertEquals(new StringType(), str("a").typecheck(emptyEnv()));
    }

    @Test
    void aDeclaredVariableHasItsDeclaredType() throws MyException {
        assertEquals(new IntType(), var("v").typecheck(envWith("v", new IntType())));
    }

    @Test
    void anUndeclaredVariableIsRejected() {
        assertThrows(TypeCheckException.class, () -> var("v").typecheck(emptyEnv()));
    }

    @Test
    void arithmeticOnIntegersHasTypeInt() throws MyException {
        IExp exp = new ArithExp(ArithOp.ADD, num(1), num(2));
        assertEquals(new IntType(), exp.typecheck(emptyEnv()));
    }

    @Test
    void arithmeticRejectsAWrongFirstOperand() {
        IExp exp = new ArithExp(ArithOp.SUB, bool(true), num(1));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(emptyEnv()));
    }

    @Test
    void arithmeticRejectsAWrongSecondOperand() {
        IExp exp = new ArithExp(ArithOp.MUL, num(1), bool(true));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(emptyEnv()));
    }

    @Test
    void anErrorInANestedExpressionIsFound() {
        IExp exp = new ArithExp(ArithOp.ADD, num(1), new ArithExp(ArithOp.DIV, str("a"), num(2)));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(emptyEnv()));
    }

    @Test
    void logicOnBooleansHasTypeBool() throws MyException {
        IExp exp = new LogicExp(LogicOp.AND, bool(true), bool(false));
        assertEquals(new BoolType(), exp.typecheck(emptyEnv()));
    }

    @Test
    void logicRejectsAnIntegerOperand() {
        assertThrows(
                TypeCheckException.class,
                () -> new LogicExp(LogicOp.OR, num(1), bool(true)).typecheck(emptyEnv()));
        assertThrows(
                TypeCheckException.class,
                () -> new LogicExp(LogicOp.OR, bool(true), num(1)).typecheck(emptyEnv()));
    }

    @Test
    void relationalOnIntegersHasTypeBool() throws MyException {
        IExp exp = new RelationalExp(RelOp.LT, num(1), num(2));
        assertEquals(new BoolType(), exp.typecheck(emptyEnv()));
    }

    @Test
    void relationalRejectsABooleanOperand() {
        assertThrows(
                TypeCheckException.class,
                () -> new RelationalExp(RelOp.EQ, bool(true), num(1)).typecheck(emptyEnv()));
        assertThrows(
                TypeCheckException.class,
                () -> new RelationalExp(RelOp.GE, num(1), bool(true)).typecheck(emptyEnv()));
    }

    @Test
    void readHeapGivesTheInnerType() throws MyException {
        IExp exp = new ReadHeapExp(var("a"));
        assertEquals(new IntType(), exp.typecheck(envWith("a", new RefType(new IntType()))));
        assertEquals(
                new RefType(new IntType()),
                exp.typecheck(envWith("a", new RefType(new RefType(new IntType())))));
    }

    @Test
    void readHeapOfANonReferenceIsRejected() {
        IExp exp = new ReadHeapExp(var("v"));
        assertThrows(TypeCheckException.class, () -> exp.typecheck(envWith("v", new IntType())));
    }

    @Test
    void aDeclarationAddsTheVariableToTheEnvironment() throws MyException {
        IDictionary<String, IType> env = emptyEnv();
        new VarDeclStmt("v", new IntType()).typecheck(env);
        assertTrue(env.isDefined("v"));
        assertEquals(new IntType(), env.lookup("v"));
    }

    @Test
    void aSecondDeclarationOfTheSameVariableIsRejected() {
        assertRejected(
                seq(new VarDeclStmt("v", new IntType()), new VarDeclStmt("v", new BoolType())));
    }

    @Test
    void anAssignmentOfTheRightTypeIsAccepted() throws MyException {
        assertAccepted(seq(new VarDeclStmt("v", new IntType()), new AssignStmt("v", num(1))));
    }

    @Test
    void anAssignmentOfTheWrongTypeIsRejected() {
        assertRejected(seq(new VarDeclStmt("v", new IntType()), new AssignStmt("v", bool(true))));
    }

    @Test
    void anAssignmentToAnUndeclaredVariableIsRejected() {
        assertRejected(new AssignStmt("v", num(1)));
    }

    @Test
    void printAcceptsAnyTypeButNeedsAWellTypedExpression() throws MyException {
        assertAccepted(new PrintStmt(num(1)));
        assertAccepted(new PrintStmt(bool(true)));
        assertAccepted(new PrintStmt(str("a")));
        assertRejected(new PrintStmt(var("v")));
        assertRejected(new PrintStmt(new ArithExp(ArithOp.ADD, bool(true), num(1))));
    }

    @Test
    void nopIsAlwaysWellTyped() throws MyException {
        assertAccepted(new NopStmt());
    }

    @Test
    void theEnvironmentAfterTheFirstStatementIsUsedForTheSecond() throws MyException {
        assertAccepted(seq(new VarDeclStmt("v", new IntType()), new PrintStmt(var("v"))));
        assertRejected(seq(new PrintStmt(var("v")), new VarDeclStmt("v", new IntType())));
    }

    @Test
    void anIfConditionMustBeABoolean() {
        assertRejected(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new IfStmt(var("v"), new NopStmt(), new NopStmt())));
    }

    @Test
    void aWhileConditionMustBeABoolean() {
        assertRejected(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new WhileStmt(var("v"), new PrintStmt(var("v")))));
    }

    @Test
    void bothBranchesOfAnIfAreChecked() {
        IStmt declare = new VarDeclStmt("v", new IntType());
        IStmt bad = new AssignStmt("v", bool(true));
        assertRejected(seq(declare, new IfStmt(bool(true), bad, new NopStmt())));
        assertRejected(seq(declare, new IfStmt(bool(true), new NopStmt(), bad)));
    }

    @Test
    void theBodyOfAWhileIsChecked() {
        assertRejected(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new WhileStmt(bool(false), new AssignStmt("v", bool(true)))));
    }

    @Test
    void aVariableDeclaredInABranchOfIfIsUnknownAfterIt() {
        IStmt program =
                seq(
                        new IfStmt(
                                bool(true),
                                new VarDeclStmt("x", new IntType()),
                                new VarDeclStmt("x", new IntType())),
                        new PrintStmt(var("x")));
        assertRejected(program);
    }

    @Test
    void aVariableDeclaredInTheBodyOfWhileIsUnknownAfterIt() {
        IStmt program =
                seq(
                        new WhileStmt(bool(false), new VarDeclStmt("x", new IntType())),
                        new PrintStmt(var("x")));
        assertRejected(program);
    }

    @Test
    void aVariableDeclaredInAForkIsUnknownAfterIt() {
        IStmt program =
                seq(new ForkStmt(new VarDeclStmt("w", new IntType())), new PrintStmt(var("w")));
        assertRejected(program);
    }

    @Test
    void aVariableDeclaredInABranchCanBeDeclaredAgainAfterIt() throws MyException {
        IStmt program =
                seq(
                        new IfStmt(
                                bool(true),
                                new VarDeclStmt("x", new IntType()),
                                new VarDeclStmt("x", new IntType())),
                        new VarDeclStmt("x", new BoolType()));
        assertAccepted(program);
    }

    @Test
    void theEnvironmentPassedToTheStatementIsNotChangedByABranch() throws MyException {
        IDictionary<String, IType> env = emptyEnv();
        new IfStmt(bool(true), new VarDeclStmt("x", new IntType()), new NopStmt()).typecheck(env);
        assertFalse(env.isDefined("x"));
    }

    @Test
    void aForkSeesTheVariablesDeclaredBeforeIt() throws MyException {
        assertAccepted(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new ForkStmt(new AssignStmt("v", num(1)))));
    }

    @Test
    void anErrorInsideAForkIsFound() {
        assertRejected(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new ForkStmt(new AssignStmt("v", bool(true)))));
    }

    @Test
    void newWithTheRightTypeIsAccepted() throws MyException {
        assertAccepted(
                seq(new VarDeclStmt("a", new RefType(new IntType())), new NewStmt("a", num(1))));
        assertAccepted(
                seq(
                        new VarDeclStmt("b", new RefType(new RefType(new IntType()))),
                        new VarDeclStmt("a", new RefType(new IntType())),
                        new NewStmt("b", var("a"))));
    }

    @Test
    void newWithTheWrongTypeIsRejected() {
        assertRejected(
                seq(
                        new VarDeclStmt("a", new RefType(new IntType())),
                        new NewStmt("a", bool(true))));
    }

    @Test
    void newOnAVariableThatIsNotAReferenceIsRejected() {
        assertRejected(seq(new VarDeclStmt("v", new IntType()), new NewStmt("v", num(1))));
    }

    @Test
    void newOnAnUndeclaredVariableIsRejected() {
        assertRejected(new NewStmt("a", num(1)));
    }

    @Test
    void writeHeapWithTheRightTypeIsAccepted() throws MyException {
        assertAccepted(
                seq(
                        new VarDeclStmt("a", new RefType(new IntType())),
                        new NewStmt("a", num(1)),
                        new WriteHeapStmt("a", num(2))));
    }

    @Test
    void writeHeapWithTheWrongTypeIsRejected() {
        assertRejected(
                seq(
                        new VarDeclStmt("a", new RefType(new IntType())),
                        new NewStmt("a", num(1)),
                        new WriteHeapStmt("a", bool(true))));
    }

    @Test
    void writeHeapOnANonReferenceIsRejected() {
        assertRejected(seq(new VarDeclStmt("v", new IntType()), new WriteHeapStmt("v", num(1))));
    }

    @Test
    void openAndCloseNeedAStringFileName() throws MyException {
        assertAccepted(new OpenRFileStmt(str("f.txt")));
        assertAccepted(new CloseRFileStmt(str("f.txt")));
        assertRejected(new OpenRFileStmt(num(1)));
        assertRejected(new CloseRFileStmt(bool(true)));
    }

    @Test
    void readFileIntoAnIntegerVariableIsAccepted() throws MyException {
        assertAccepted(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new ReadFileStmt(str("f.txt"), "v")));
    }

    @Test
    void readFileWithANonStringFileNameIsRejected() {
        assertRejected(seq(new VarDeclStmt("v", new IntType()), new ReadFileStmt(num(1), "v")));
    }

    @Test
    void readFileIntoANonIntegerVariableIsRejected() {
        assertRejected(
                seq(
                        new VarDeclStmt("b", new BoolType()),
                        new ReadFileStmt(str("f.txt"), "b")));
    }

    @Test
    void readFileIntoAnUndeclaredVariableIsRejected() {
        assertRejected(new ReadFileStmt(str("f.txt"), "v"));
    }

    @Test
    void allWellTypedExamplesAreAccepted() throws MyException {
        List<IStmt> programs =
                List.of(
                        Examples.EX1,
                        Examples.EX2,
                        Examples.EX3,
                        Examples.EX4,
                        Examples.EX5,
                        Examples.EX6,
                        Examples.EX7,
                        Examples.EX8,
                        Examples.EX9,
                        Examples.EX10,
                        Examples.EX11);
        for (IStmt program : programs) {
            assertAccepted(program);
        }
    }

    @Test
    void theIllTypedExamplesAreRejected() {
        assertRejected(Examples.EX12);
        assertRejected(Examples.EX13);
        assertRejected(Examples.EX14);
    }

    @Test
    void newWithABooleanOnARefIntIsRejected() {
        // Ref int a; new(a, true)
        assertRejected(
                seq(
                        new VarDeclStmt("a", new RefType(new IntType())),
                        new NewStmt("a", bool(true))));
    }

    @Test
    void whileOnAnIntegerVariableIsRejected() {
        // int v; while (v) print(v)
        assertRejected(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new WhileStmt(var("v"), new PrintStmt(var("v")))));
    }

    @Test
    void readHeapOfAnIntegerVariableIsRejected() {
        // int v; print(rH(v))
        assertRejected(
                seq(new VarDeclStmt("v", new IntType()), new PrintStmt(new ReadHeapExp(var("v")))));
    }

    @Test
    void aVariableDeclaredInAForkIsUnknownAfterItInTheAssignmentExample() {
        // int v; fork(int w); print(w)
        assertRejected(
                seq(
                        new VarDeclStmt("v", new IntType()),
                        new ForkStmt(new VarDeclStmt("w", new IntType())),
                        new PrintStmt(var("w"))));
    }
}
