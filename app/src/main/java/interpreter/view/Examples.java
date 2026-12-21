package interpreter.view;

import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.IExp;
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
import interpreter.model.stmt.OpenRFileStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.ReadFileStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.stmt.WhileStmt;
import interpreter.model.stmt.WriteHeapStmt;
import interpreter.model.type.BoolType;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.type.StringType;
import interpreter.model.value.BoolValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import java.util.List;

public class Examples {
    // Ex1: int v; v = 2; print(v)
    public static final IStmt EX1 =
            new CompStmt(
                    new VarDeclStmt("v", new IntType()),
                    new CompStmt(
                            new AssignStmt("v", new ValueExp(new IntValue(2))),
                            new PrintStmt(new VarExp("v"))));

    // Ex2: int a; int b; a = 2 + 3 * 5; b = a + 1; print(b)
    public static final IStmt EX2 =
            new CompStmt(
                    new VarDeclStmt("a", new IntType()),
                    new CompStmt(
                            new VarDeclStmt("b", new IntType()),
                            new CompStmt(
                                    new AssignStmt(
                                            "a",
                                            new ArithExp(
                                                    ArithOp.ADD,
                                                    new ValueExp(new IntValue(2)),
                                                    new ArithExp(
                                                            ArithOp.MUL,
                                                            new ValueExp(new IntValue(3)),
                                                            new ValueExp(new IntValue(5))))),
                                    new CompStmt(
                                            new AssignStmt(
                                                    "b",
                                                    new ArithExp(
                                                            ArithOp.ADD,
                                                            new VarExp("a"),
                                                            new ValueExp(new IntValue(1)))),
                                            new PrintStmt(new VarExp("b"))))));

    // Ex3: bool a; int v; a = true; (if a then v = 2 else v = 3); print(v)
    public static final IStmt EX3 =
            new CompStmt(
                    new VarDeclStmt("a", new BoolType()),
                    new CompStmt(
                            new VarDeclStmt("v", new IntType()),
                            new CompStmt(
                                    new AssignStmt("a", new ValueExp(new BoolValue(true))),
                                    new CompStmt(
                                            new IfStmt(
                                                    new VarExp("a"),
                                                    new AssignStmt(
                                                            "v", new ValueExp(new IntValue(2))),
                                                    new AssignStmt(
                                                            "v", new ValueExp(new IntValue(3)))),
                                            new PrintStmt(new VarExp("v"))))));

    // fileExample: string varf; varf = "<fileName>"; openRFile(varf); int varc;
    //   readFile(varf, varc); print(varc); readFile(varf, varc); print(varc); closeRFile(varf)
    public static IStmt fileExample(String fileName) {
        return seq(
                new VarDeclStmt("varf", new StringType()),
                new AssignStmt("varf", new ValueExp(new StringValue(fileName))),
                new OpenRFileStmt(new VarExp("varf")),
                new VarDeclStmt("varc", new IntType()),
                new ReadFileStmt(new VarExp("varf"), "varc"),
                new PrintStmt(new VarExp("varc")),
                new ReadFileStmt(new VarExp("varf"), "varc"),
                new PrintStmt(new VarExp("varc")),
                new CloseRFileStmt(new VarExp("varf")));
    }

    // Ex4: the file example on test.in
    public static final IStmt EX4 = fileExample("test.in");

    // Ex5: int a; int b; a = 5; b = 7; (if a < b then print(a) else print(b))
    public static final IStmt EX5 =
            new CompStmt(
                    new VarDeclStmt("a", new IntType()),
                    new CompStmt(
                            new VarDeclStmt("b", new IntType()),
                            new CompStmt(
                                    new AssignStmt("a", new ValueExp(new IntValue(5))),
                                    new CompStmt(
                                            new AssignStmt("b", new ValueExp(new IntValue(7))),
                                            new IfStmt(
                                                    new RelationalExp(
                                                            RelOp.LT,
                                                            new VarExp("a"),
                                                            new VarExp("b")),
                                                    new PrintStmt(new VarExp("a")),
                                                    new PrintStmt(new VarExp("b")))))));

    // seq(a, b, c) builds (a; (b; c)), the same tree as CompStmt(a, CompStmt(b, c))
    private static IStmt seq(IStmt... stmts) {
        IStmt result = stmts[stmts.length - 1];
        for (int i = stmts.length - 2; i >= 0; i--) {
            result = new CompStmt(stmts[i], result);
        }
        return result;
    }

    private static IExp num(int n) {
        return new ValueExp(new IntValue(n));
    }

    private static IExp variable(String name) {
        return new VarExp(name);
    }

    // Ex6: Ref int v; new(v, 20); Ref Ref int a; new(a, v); print(v); print(a)
    public static final IStmt EX6 =
            seq(
                    new VarDeclStmt("v", new RefType(new IntType())),
                    new NewStmt("v", num(20)),
                    new VarDeclStmt("a", new RefType(new RefType(new IntType()))),
                    new NewStmt("a", variable("v")),
                    new PrintStmt(variable("v")),
                    new PrintStmt(variable("a")));

    // Ex7: Ref int v; new(v, 20); Ref Ref int a; new(a, v); print(rH(v)); print(rH(rH(a)) + 5)
    public static final IStmt EX7 =
            seq(
                    new VarDeclStmt("v", new RefType(new IntType())),
                    new NewStmt("v", num(20)),
                    new VarDeclStmt("a", new RefType(new RefType(new IntType()))),
                    new NewStmt("a", variable("v")),
                    new PrintStmt(new ReadHeapExp(variable("v"))),
                    new PrintStmt(
                            new ArithExp(
                                    ArithOp.ADD,
                                    new ReadHeapExp(new ReadHeapExp(variable("a"))),
                                    num(5))));

    // Ex8: Ref int v; new(v, 20); print(rH(v)); wH(v, 30); print(rH(v) + 5)
    public static final IStmt EX8 =
            seq(
                    new VarDeclStmt("v", new RefType(new IntType())),
                    new NewStmt("v", num(20)),
                    new PrintStmt(new ReadHeapExp(variable("v"))),
                    new WriteHeapStmt("v", num(30)),
                    new PrintStmt(
                            new ArithExp(ArithOp.ADD, new ReadHeapExp(variable("v")), num(5))));

    // Ex9: Ref int v; new(v, 20); Ref Ref int a; new(a, v); new(v, 30); print(rH(rH(a)))
    public static final IStmt EX9 =
            seq(
                    new VarDeclStmt("v", new RefType(new IntType())),
                    new NewStmt("v", num(20)),
                    new VarDeclStmt("a", new RefType(new RefType(new IntType()))),
                    new NewStmt("a", variable("v")),
                    new NewStmt("v", num(30)),
                    new PrintStmt(new ReadHeapExp(new ReadHeapExp(variable("a")))));

    // Ex10: int v; v = 4; (while (v > 0) (print(v); v = v - 1)); print(v)
    public static final IStmt EX10 =
            seq(
                    new VarDeclStmt("v", new IntType()),
                    new AssignStmt("v", num(4)),
                    new WhileStmt(
                            new RelationalExp(RelOp.GT, variable("v"), num(0)),
                            seq(
                                    new PrintStmt(variable("v")),
                                    new AssignStmt(
                                            "v",
                                            new ArithExp(ArithOp.SUB, variable("v"), num(1))))),
                    new PrintStmt(variable("v")));

    // Ex11: int v; Ref int a; v = 10; new(a, 22);
    //       fork(wH(a, 30); v = 32; print(v); print(rH(a))); print(v); print(rH(a))
    public static final IStmt EX11 =
            seq(
                    new VarDeclStmt("v", new IntType()),
                    new VarDeclStmt("a", new RefType(new IntType())),
                    new AssignStmt("v", num(10)),
                    new NewStmt("a", num(22)),
                    new ForkStmt(
                            seq(
                                    new WriteHeapStmt("a", num(30)),
                                    new AssignStmt("v", num(32)),
                                    new PrintStmt(variable("v")),
                                    new PrintStmt(new ReadHeapExp(variable("a"))))),
                    new PrintStmt(variable("v")),
                    new PrintStmt(new ReadHeapExp(variable("a"))));

    // Ex12 (ill-typed): int v; v = true
    public static final IStmt EX12 =
            new CompStmt(
                    new VarDeclStmt("v", new IntType()),
                    new AssignStmt("v", new ValueExp(new BoolValue(true))));

    // Ex13 (ill-typed): int v; if (v < 1) then print(v) else print(true + 1)
    public static final IStmt EX13 =
            new CompStmt(
                    new VarDeclStmt("v", new IntType()),
                    new IfStmt(
                            new RelationalExp(
                                    RelOp.LT, new VarExp("v"), new ValueExp(new IntValue(1))),
                            new PrintStmt(new VarExp("v")),
                            new PrintStmt(
                                    new ArithExp(
                                            ArithOp.ADD,
                                            new ValueExp(new BoolValue(true)),
                                            new ValueExp(new IntValue(1))))));

    // Ex14 (ill-typed): bool c; c = true; (if c then int x else int x); print(x)
    public static final IStmt EX14 =
            new CompStmt(
                    new VarDeclStmt("c", new BoolType()),
                    new CompStmt(
                            new AssignStmt("c", new ValueExp(new BoolValue(true))),
                            new CompStmt(
                                    new IfStmt(
                                            new VarExp("c"),
                                            new VarDeclStmt("x", new IntType()),
                                            new VarDeclStmt("x", new IntType())),
                                    new PrintStmt(new VarExp("x")))));

    public static List<IStmt> all() {
        return List.of(EX1, EX2, EX3, EX4, EX5, EX6, EX7, EX8, EX9, EX10, EX11, EX12, EX13, EX14);
    }
}
