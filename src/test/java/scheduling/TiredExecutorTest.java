package scheduling;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class TiredExecutorTest {
    @Test
    public void testConstructor(){
        int numTreads = -1;
        assertThrows(IllegalArgumentException.class, () -> new TiredExecutor(numTreads));
    }
    @Test
    public void testSingleSubmit(){
        TiredExecutor executor = new TiredExecutor(1);
        AtomicBoolean executed = new AtomicBoolean(false);
        Runnable task = () ->  {
            executed.set(true);
        };
        executor.submit(task);
        try {
            Thread.sleep(100);
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        try {
            executor.shutdown();
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(true,executed.get());
    }

    @Test
    public void testSingleSubmitNull(){
        TiredExecutor executor = new TiredExecutor(1);
        Runnable t = null;
        assertThrows(NullPointerException.class, ()-> executor.submit(t));
        try {
            executor.shutdown();
        }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
    }

    @Test
    public void testSubmitAll(){
        TiredExecutor executor = new TiredExecutor(100);
        AtomicInteger counter = new AtomicInteger(0);
        java.util.List<Runnable> tasks = new java.util.ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            tasks.add(() -> {
                counter.incrementAndGet();
            });
        }
        executor.submitAll(tasks);
        try {
            executor.shutdown();
        } catch (InterruptedException e){
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(1000, counter.get());
    }

    @Test
    public void testSubmitAllWithNull(){
        TiredExecutor executor = new TiredExecutor(100);
        AtomicInteger counter = new AtomicInteger(0);
        List<Runnable> tasks = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            if(i != 500)
                tasks.add(() -> {
                    counter.incrementAndGet();
                });
            else
                tasks.add(null);
        }
        try {
            assertThrows(NullPointerException.class, () -> executor.submitAll(tasks));
        } finally {
            try { executor.shutdown(); } catch (InterruptedException ignored) {}
        }

    }

    @Test
    public void testShutDown(){
        TiredExecutor executor = new TiredExecutor(2);
        AtomicBoolean started = new AtomicBoolean(false);
        AtomicBoolean allowFinish = new AtomicBoolean(false);
        AtomicBoolean finished = new AtomicBoolean(false);
        Runnable longTask = () -> {
            started.set(true);
            while (!allowFinish.get()) {
                try{
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            finished.set(true);
        };
        executor.submit(longTask);
        try {
            for (int i = 0; i < 500; i++) {
                if (started.get()) break;
                Thread.sleep(1);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertTrue(started.get(), "Task should start before shutdown");
        try {
            executor.shutdown();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        allowFinish.set(true);
        try {
            for (int i = 0; i < 500; i++) {
                if (finished.get()) break;
                Thread.sleep(1);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertTrue(finished.get(), "Task should be able to finish even if shutdown was called");
        assertThrows(IllegalStateException.class, () -> executor.submit(() -> {}));
    }

}
