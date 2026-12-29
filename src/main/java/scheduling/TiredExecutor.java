package scheduling;

import java.util.Random;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutor {

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);

    public TiredExecutor(int numThreads) {
        if (numThreads <= 0)
            throw new IllegalArgumentException("IllegalArgumentException: param numThreads of the constructor of TiredExecutor is invalid");
        workers = new TiredThread[numThreads];
        for (int i = 0; i < numThreads; i++){
            workers[i] = new TiredThread(i,0.5 + Math.random());
            idleMinHeap.add(workers[i]);
            workers[i].start();
        }
    }

    public void submit(Runnable task) {
        try {
            if (workers[0] == null)
                throw new IllegalStateException("IllegalStateException: The program was shut down, you shouldn't submit anything");
            if (task == null)
                throw new NullPointerException("NullPointerException: Task must be initialized");
            TiredThread thread = idleMinHeap.take();
            Runnable wrappedTask = () -> {
                long current_time = System.nanoTime();;
                try {
                    task.run();
                } finally {
                    thread.setTimeUsed(thread.getTimeUsed() + System.nanoTime() - current_time);
                    idleMinHeap.add(thread);
                    int oldValue;
                    do {
                        oldValue = inFlight.get();
                    }
                    while (!inFlight.compareAndSet(oldValue,oldValue - 1));
                    if (inFlight.get() == 0){
                        synchronized(this){
                            notify();
                        }
                    }
                }
            };
            int oldValue;
            do {
                oldValue = inFlight.get();
            }
            while (!inFlight.compareAndSet(oldValue,oldValue + 1));
            thread.newTask(wrappedTask);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void submitAll(Iterable<Runnable> tasks) {
        for (Runnable t : tasks){
            if (t != null)
                submit(t);
            else
                throw new NullPointerException("NullPointerException: All tasks must be initialized");
        }
        synchronized (this) {
            while (inFlight.get() != 0) {
                try {
                    this.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    public void shutdown() throws InterruptedException {
        for (int i = 0; i < workers.length; i++)
            workers[i].shutdown();
        workers[0] = null; // a sign for shut down
    }

    public synchronized String getWorkerReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("------------------------------------------------------------\n");
        sb.append("Worker Report:\n");
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-5s | %-15s | %-15s | %-15s\n", "ID", "Used (ms)", "Idle (ms)", "Fatigue"));
        double totalFatigue = 0;
        double[] normalizedFatigues = new double[workers.length];
        for (int i = 0; i < workers.length; i++) {
            TiredThread worker = workers[i];
            double usedMs = worker.getTimeUsed() / 1_000_000.0;
            double idleMs = worker.getTimeIdle() / 1_000_000.0;
            double normalizedFatigue = worker.getFatigue() / 1_000_000.0;
            normalizedFatigues[i] = normalizedFatigue;
            totalFatigue += normalizedFatigue;
            sb.append(String.format("%-5d | %-15.3f | %-15.3f | %-15.3f\n",
                    worker.getWorkerId(), usedMs, idleMs, normalizedFatigue));
        }
        double averageFatigue = totalFatigue / workers.length;
        double sumSquaredDeviations = 0;
        for (double f : normalizedFatigues) {
            double diff = f - averageFatigue;
            sumSquaredDeviations += (diff * diff);
        }
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("Fairness Score (SSE): %.8f\n", sumSquaredDeviations));
        sb.append("------------------------------------------------------------\n");
        return sb.toString();
    }
}
