package interpreter.model.stmt;

import interpreter.model.PrgState;
import interpreter.model.adt.IDictionary;
import interpreter.model.type.IType;

import java.util.Optional;

public record NopStmt() implements IStmt {
    @Override
    public Optional<PrgState> execute(PrgState state) {
        return Optional.empty();
    }

    @Override
    public IDictionary<String, IType> typecheck(IDictionary<String, IType> typeEnv) {
        return typeEnv;
    }

    @Override
    public String toString() {
        return "nop";
    }
}
