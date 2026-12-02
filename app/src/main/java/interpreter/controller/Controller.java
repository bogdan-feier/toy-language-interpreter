package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;
import java.util.Set;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    public void allStep() throws MyException {
        PrgState prg = repo.getCrtPrg();
        repo.logPrgStateExec();
        display(prg);
        while (!prg.getExeStack().isEmpty()) {
            prg.oneStep();
            repo.logPrgStateExec();
            collectGarbage(prg);
            repo.logPrgStateExec();
            display(prg);
        }
    }

    private void collectGarbage(PrgState prg) {
        var heap = prg.getHeap();
        Set<Integer> roots =
                GarbageCollector.getAddrFromSymTable(prg.getSymTable().toMap().values());
        // heap.setContent(GarbageCollector.unsafeGarbageCollector(roots, heap.getContent()));
        heap.setContent(GarbageCollector.safeGarbageCollector(roots, heap.getContent()));
    }

    private void display(PrgState prg) {
        if (displayFlag) {
            System.out.println(prg);
        }
    }
}
