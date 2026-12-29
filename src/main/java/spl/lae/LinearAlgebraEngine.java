package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static parser.ComputationNodeType.*;

public class LinearAlgebraEngine {

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    public LinearAlgebraEngine(int numThreads) {
        if (numThreads <= 0)
            throw new IllegalArgumentException("IllegalArgumentException: param numThreads of the constructor of LAE is invalid");
        executor = new TiredExecutor(numThreads);
    }

    public ComputationNode run(ComputationNode computationRoot) {
        try {
            if (computationRoot == null)
                throw new NullPointerException("NullPointerException: param computationRoot of run(computationRoot) in LinearAlgebraEngine must be initialized");
            while (computationRoot.getNodeType() != MATRIX || computationRoot.getChildren() != null) {
                ComputationNode resolvable = computationRoot.findResolvable();
                if (resolvable == null)
                    throw new NullPointerException("Illegal input file: only operators can compute matrices");
                int childrenSize = resolvable.getChildren().size();
                resolvable.associativeNesting();
                if (childrenSize <= 2)
                    loadAndCompute(resolvable);
            }
        }
        finally {
            try {
                System.out.println(getWorkerReport());
                executor.shutdown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        return computationRoot;
    }

    public void loadAndCompute(ComputationNode node) {
        if (node == null)
            throw new NullPointerException("Illegal input file: only operators can compute matrices");
        if (node.getChildren() == null)
            throw new NullPointerException("Illegal input file: operator must be defined with operands");
        if ((node.getNodeType() == ADD || node.getNodeType() == MULTIPLY) && node.getChildren().size() != 2)
            throw new IllegalArgumentException("Illegal input file: operators add and multiply must be defined with at least 2 operands");
        if ((node.getNodeType() == NEGATE || node.getNodeType() == TRANSPOSE) && node.getChildren().size() != 1)
            throw new IllegalArgumentException("Illegal input file: operators negate and transpose must be defined with a single operand");
        ComputationNodeType type = node.getNodeType();
        List<ComputationNode> children = node.getChildren();
        leftMatrix.loadRowMajor(children.getFirst().getMatrix());
        if (children.size() > 1)
            rightMatrix.loadRowMajor(children.getLast().getMatrix());
        List<Runnable> tasks = null;
        if (rightMatrix.length() != 0) {
            switch (type) {
                case ADD:
                    tasks = createAddTasks();
                    break;
                case MULTIPLY:
                    tasks = createMultiplyTasks();
                    break;
            }
        } else {
            switch (type) {
                case NEGATE:
                    tasks = createNegateTasks();
                    break;
                case TRANSPOSE:
                    tasks = createTransposeTasks();
                    break;
            }
        }
        if(tasks != null){
            AtomicReference<Throwable> error = new AtomicReference<>();
            List<Runnable> wrappedTasks = new LinkedList<Runnable>();
            for (Runnable task : tasks) {
                Runnable wrappedTask = () -> {
                    try {
                        task.run();
                    }
                    catch (Throwable t) {
                        error.compareAndSet(null, t);
                    }
                };
                wrappedTasks.add(wrappedTask);
            }
            executor.submitAll(wrappedTasks);
            if (error.get() != null){
                throw new RuntimeException(error.get());
            }
        }
        rightMatrix = new SharedMatrix();
        node.resolve(leftMatrix.readRowMajor());
    }

    public List<Runnable> createAddTasks() {
        List<Runnable> list = new LinkedList<>();
        for (int i = 0; i < leftMatrix.length(); i++){
            int j = i;
            Runnable task = () -> {
                leftMatrix.get(j).add(rightMatrix.get(j));
            };
            list.add(task);
        }
        return list;
    }

    public List<Runnable> createMultiplyTasks() {
        List<Runnable> list = new LinkedList<>();
        for (int i = 0; i < leftMatrix.length(); i++){
            int j = i;
            Runnable task = () -> {
                leftMatrix.get(j).vecMatMul(rightMatrix);
            };
            list.add(task);
        }
        return list;
    }

    public List<Runnable> createNegateTasks() {
        List<Runnable> list = new LinkedList<>();
        for (int i = 0; i < leftMatrix.length(); i++){
            int j = i;
            Runnable task = () -> {
                leftMatrix.get(j).negate();
            };
            list.add(task);
        }
        return list;
    }

    public List<Runnable> createTransposeTasks() {
        List<Runnable> list = new LinkedList<>();
        for (int i = 0; i < leftMatrix.length(); i++){
            int j = i;
            Runnable task = () -> {
                leftMatrix.get(j).transpose();
            };
            list.add(task);
        }
        return list;
    }

    public String getWorkerReport() {
        return executor.getWorkerReport();
    }
}
