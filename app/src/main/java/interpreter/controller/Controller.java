package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.value.IValue;
import interpreter.repository.IRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

public class Controller {
    private final IRepository repo;
    private final boolean displayFlag;
    private ExecutorService executor;

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    List<PrgState> removeCompletedPrg(List<PrgState> inPrgList) {
        return inPrgList.stream().filter(PrgState::isNotCompleted).collect(Collectors.toList());
    }

    void oneStepForAllPrg(List<PrgState> prgList) throws MyException, InterruptedException {
        for (PrgState prg : prgList) {
            repo.logPrgStateExec(prg);
        }

        List<Callable<Optional<PrgState>>> callList =
                prgList.stream().map(p -> (Callable<Optional<PrgState>>) p::oneStep).toList();

        List<PrgState> newPrgList = new ArrayList<>();
        for (Future<Optional<PrgState>> future : executor.invokeAll(callList)) {
            try {
                future.get().ifPresent(newPrgList::add);
            } catch (ExecutionException e) {
                if (e.getCause() instanceof MyException me) {
                    throw me;
                }
                throw new MyException("unexpected error: " + e.getCause());
            }
        }
        prgList.addAll(newPrgList);

        for (PrgState prg : prgList) {
            repo.logPrgStateExec(prg);
            display(prg);
        }
        repo.setPrgList(prgList);
    }

    public void allStep() throws MyException, InterruptedException {
        executor = Executors.newFixedThreadPool(2);
        try {
            List<PrgState> prgList = removeCompletedPrg(repo.getPrgList());
            while (!prgList.isEmpty()) {
                collectGarbage(prgList);
                oneStepForAllPrg(prgList);
                prgList = removeCompletedPrg(repo.getPrgList());
            }
        } finally {
            shutdown();
        }
    }

    public boolean runOneRound() throws MyException, InterruptedException {
        List<PrgState> prgList = removeCompletedPrg(repo.getPrgList());
        if (prgList.isEmpty()) {
            shutdown();
            return false;
        }
        if (executor == null) {
            executor = Executors.newFixedThreadPool(2);
        }
        try {
            collectGarbage(prgList);
            oneStepForAllPrg(prgList);
            return true;
        } catch (MyException | InterruptedException e) {
            shutdown();
            throw e;
        }
    }

    public boolean isFinished() {
        return removeCompletedPrg(repo.getPrgList()).isEmpty();
    }

    public List<PrgState> getPrgList() {
        return repo.getPrgList();
    }

    public void shutdown() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }

    void collectGarbage(List<PrgState> prgList) {
        List<IValue> symTableValues =
                prgList.stream().flatMap(p -> p.getSymTable().toMap().values().stream()).toList();
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(symTableValues);
        var heap = prgList.getFirst().getHeap();
        heap.setContent(GarbageCollector.safeGarbageCollector(roots, heap.getContent()));
    }

    private void display(PrgState prg) {
        if (displayFlag) {
            System.out.println(prg);
        }
    }
}
