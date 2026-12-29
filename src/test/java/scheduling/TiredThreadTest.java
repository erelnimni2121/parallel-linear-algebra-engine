package scheduling;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

public class TiredThreadTest {

    @Test
    public void testConstructorAndGetter(){
        TiredThread t = new TiredThread(1, 0.5);
        assertEquals(1 , t.getWorkerId());
        AtomicBoolean finish = new AtomicBoolean(false);
        AtomicBoolean equal = new AtomicBoolean(false);
        Runnable task = () -> {
            long start = System.nanoTime();
            try {
                Thread.sleep(100);
            }
            catch (InterruptedException e){
                Thread.currentThread().interrupt();
            }
            finally {
                long end = System.nanoTime();
                t.setTimeUsed(t.getTimeUsed() + (end - start));
                finish.set(true);
            }
        };
        t.start();
        try {
            Thread.sleep(100);
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
        }
        t.newTask(task);
        while (!finish.get()){
            try {
                Thread.sleep(1);
            }
            catch (InterruptedException e){
                Thread.currentThread().interrupt();
                fail("Test thread got interrupted");
            }
        }
        t.shutdown();
        try{
            t.join(1000);
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(100000000 , t.getTimeIdle(), 20000000);
        assertEquals(100000000 , t.getTimeUsed(),20000000);
        assertEquals(100000000 * 0.5, t.getFatigue(),20000000);
    }
    @Test
    public void testRun()
    {
        TiredThread t = new TiredThread(1, 1);
        t.start();
        AtomicInteger i = new AtomicInteger(0);
        AtomicBoolean ready = new AtomicBoolean(true);
        Runnable task = () -> {
            ready.set(true);
            i.incrementAndGet();
        };
        for (int j = 0; j < 100; j++){
            while (!ready.get()) {
                try {
                    Thread.sleep(1);
                }
                catch (InterruptedException e){
                    Thread.currentThread().interrupt();
                    fail("Test thread got interrupted");
                }
            }
            ready.set(false);
            t.newTask(task);
        }
        t.shutdown();
        try {
            t.join(1000);
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(100,i.get());
        // exception test
        TiredThread t2 = new TiredThread(2, 1);
        t2.newTask(task);
        assertThrows(IllegalStateException.class, () -> t2.newTask(task));
    }

    @Test
    public void testShutdownWhileWorking() {
        try {
            TiredThread t = new TiredThread(1, 1.0);
            AtomicBoolean started = new AtomicBoolean(false);
            AtomicBoolean allowFinish = new AtomicBoolean(false);
            Runnable task = () -> {
                started.set(true);
                while (!allowFinish.get()) {
                    try{
                        Thread.sleep(1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            };                                                                                                   // simple task that won't be finished until allowed
            t.start();
            t.newTask(task);
            for (int i = 0; i < 1000; i++) {                                                                     // gives time for t to start running task
                if (started.get() && t.isBusy()) break;
                Thread.sleep(1);
            }
            assertTrue(started.get(), "Task should start");
            assertTrue(t.isBusy(), "Thread should be busy while running the task");                     // tests correctness of isBusy()
            t.shutdown();                                                                                       // handoff is empty so exception shouldn't be thrown
            allowFinish.set(true);                                                                              // allowing the task to finish only after shutDown was called
            t.join(1000);                                                                                 // gives time for t to finish task
            assertFalse(t.isAlive(), "Thread should terminate after shutdown once task finishes");     // tests correctness of isAlive()
        } catch (Exception e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
    }

    @Test
    public void testShutdownWhileIdle() {
        try {
            TiredThread t = new TiredThread(2, 1.0);
            t.start();
            t.shutdown();
            t.join(1000);                                                               // give time for t to start running task before correctness check of isAlive
            assertFalse(t.isAlive(), "Idle thread should terminate after shutdown"); // tests correctness of isAlive()
        } catch (Exception e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
    }

    @Test
    public void testShutdownBeforeStart() {
        try {
            TiredThread t = new TiredThread(3, 1.0);
            t.shutdown();
            t.start();
            t.join(1000);
            assertFalse(t.isAlive(), "Thread should terminate immediately if shutdown was called before start");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        } catch (Exception e) {
            fail("Unexpected exception: " + e + " " + e.getMessage());
        }
    }
    @Test
    public void testCompareTo() {
        TiredThread t1 = new TiredThread(1, 1.0);
        TiredThread t2 = new TiredThread(2, 1.0);
        assertEquals(0, t1.compareTo(t2));
        t1.start();
        AtomicBoolean done = new AtomicBoolean(false);
        t1.newTask(() -> {
            long start = System.nanoTime();
            try {
                Thread.sleep(50);
            }
            catch (Exception e) {
                Thread.currentThread().interrupt();
            }
            finally {
                long end = System.nanoTime();
                t1.setTimeUsed(t1.getTimeUsed() + (end - start));
                done.set(true);
            }
        });
        while (!done.get())
        {
            try {
                Thread.sleep(1);
            }
            catch (Exception e) {
                Thread.currentThread().interrupt();
                fail("Test thread got interrupted");
            }
        }
        t1.shutdown();
        t2.shutdown();
        try{
            t1.join();
            t2.join();
        } catch (Exception e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertTrue(t1.compareTo(t2) > 0, "Thread with more fatigue should be greater");
        assertTrue(t2.compareTo(t1) < 0, "Thread with less fatigue should be smaller");
    }
}