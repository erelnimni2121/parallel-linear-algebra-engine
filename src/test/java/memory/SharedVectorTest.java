package memory;

import static memory.VectorOrientation.COLUMN_MAJOR;
import static memory.VectorOrientation.ROW_MAJOR;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class SharedVectorTest {
    @Test
    public void testConstructorAndGetters() {
        // construct null:
        double[] a1 = null;
        assertThrows(IllegalArgumentException.class, () -> new SharedVector(a1, ROW_MAJOR));
        // construct v2 = (45, 15, 93)
        double[] a2 = {45, 15, 93};
        SharedVector v2 = new SharedVector(a2, ROW_MAJOR);
        assertEquals(45.0, v2.get(0));
        assertEquals(15.0, v2.get(1));
        assertEquals(93.0, v2.get(2));
        // gets non existing element
        assertThrows(IndexOutOfBoundsException.class, () -> v2.get(4));
        assertThrows(IndexOutOfBoundsException.class, () -> v2.get(-1));
        // gets length
        assertEquals(3, v2.length());
        // gets length of an empty "vector"
        double[] a3 = {};
        SharedVector v3 = new SharedVector(a3, ROW_MAJOR);
        assertEquals(0, v3.length());
        // gets an orientation
        assertEquals(ROW_MAJOR, v2.getOrientation());
        assertEquals(ROW_MAJOR, v3.getOrientation());
    }

    @Test
    public void testTranspose() {
        double[] a1 = {1, 2, 3};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        v1.transpose();
        assertEquals(COLUMN_MAJOR, v1.getOrientation());
        v1.transpose();
        assertEquals(ROW_MAJOR, v1.getOrientation());
    }

    @Test
    public void testConcurrentTranspose() {
        double[] a1 = {1, 2, 3};
        AtomicInteger executionCount = new AtomicInteger(0);
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        Thread t1 = new Thread(() ->
        {
            v1.transpose();
            executionCount.incrementAndGet();
        });
        Thread t2 = new Thread(() ->
        {
            v1.transpose();
            executionCount.incrementAndGet();
        });
        t1.start();
        t2.start();
        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(ROW_MAJOR, v1.getOrientation());
        assertEquals(2, executionCount.get());
    }

    @Test
    public void testNegate() {
        double[] a1 = {1, 2, 3};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        v1.negate();
        assertEquals(-1, v1.get(0));
        assertEquals(-2, v1.get(1));
        assertEquals(-3, v1.get(2));
    }

    @Test
    public void testConcurrentNegate() {
        double[] a1 = {1, 2, 3};
        AtomicInteger executionCount = new AtomicInteger(0);
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        Thread t1 = new Thread(() ->
        {
            v1.negate();
            executionCount.incrementAndGet();
        });
        Thread t2 = new Thread(() ->
        {
            v1.negate();
            executionCount.incrementAndGet();
        });
        t1.start();
        t2.start();
        try {
            t1.join();
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(1, v1.get(0));
        assertEquals(2, v1.get(1));
        assertEquals(3, v1.get(2));
        assertEquals(2, executionCount.get());
    }

    @Test
    public void testBasicAdd() {
        // ROW_MAJOR addition
        double[] a1 = {1, 2, 3};
        double[] a2 = {5, 8, 12};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, ROW_MAJOR);
        v1.add(v2);
        assertEquals(6.0, v1.get(0));
        assertEquals(10.0, v1.get(1));
        assertEquals(15.0, v1.get(2));
        assertEquals(5.0, v2.get(0));
        assertEquals(8.0, v2.get(1));
        assertEquals(12.0, v2.get(2));
        // COLUMN_MAJOR addition
        double[] a3 = {1, 2, 3};
        double[] a4 = {5, 8, 12};
        SharedVector v3 = new SharedVector(a3, COLUMN_MAJOR);
        SharedVector v4 = new SharedVector(a4, COLUMN_MAJOR);
        v3.add(v4);
        assertEquals(6.0, v3.get(0));
        assertEquals(10.0, v3.get(1));
        assertEquals(15.0, v3.get(2));
        assertEquals(5.0, v4.get(0));
        assertEquals(8.0, v4.get(1));
        assertEquals(12.0, v4.get(2));
        // self addition
        double[] a5 = {32, 74, 1};
        SharedVector v5 = new SharedVector(a5, COLUMN_MAJOR);
        v5.add(v5);
        assertEquals(64.0, v5.get(0));
        assertEquals(148.0, v5.get(1));
        assertEquals(2.0, v5.get(2));
    }

    @Test
    public void testInvalidAdd() {
        // different orientations:
        double[] a1 = {1, 2, 3};
        double[] a2 = {5, 8, 12};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, COLUMN_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> v1.add(v2));
        // different lengths:
        double[] a3 = {1, 2, 3};
        double[] a4 = {5, 8};
        SharedVector v3 = new SharedVector(a3, COLUMN_MAJOR);
        SharedVector v4 = new SharedVector(a4, COLUMN_MAJOR);
        assertThrows(IllegalArgumentException.class, () -> v3.add(v4));
    }

    @Test
    public void testConcurrentAdd() {
        double[] a1 = {0, 1, 2, 3, 4};
        double[] a2 = {5, 6, 7, 8, 9};
        double[] a3 = {10, 11, 12, 13, 14};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, ROW_MAJOR);
        SharedVector v3 = new SharedVector(a3, ROW_MAJOR);
        Thread t1 = new Thread(() -> v1.add(v2));
        Thread t2 = new Thread(() -> v1.add(v3));
        try {
            t1.start();
            t2.start();
            t1.join();
            t2.join();
            assertEquals(15.0, v1.get(0));
            assertEquals(18.0, v1.get(1));
            assertEquals(21.0, v1.get(2));
            assertEquals(24.0, v1.get(3));
            assertEquals(27.0, v1.get(4));
            assertEquals(5.0, v2.get(0));
            assertEquals(6.0, v2.get(1));
            assertEquals(7.0, v2.get(2));
            assertEquals(8.0, v2.get(3));
            assertEquals(9.0, v2.get(4));
            assertEquals(10.0, v3.get(0));
            assertEquals(11.0, v3.get(1));
            assertEquals(12.0, v3.get(2));
            assertEquals(13.0, v3.get(3));
            assertEquals(14.0, v3.get(4));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
    }

    @Test
    public void testConcurrentAddDeadlock() {
        double[] a1 = {1, 2, 3};
        double[] a2 = {5, 8, 12};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, ROW_MAJOR);
        boolean deadlockDetected = false;
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 5000; i++) v1.add(v2);
        });
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 5000; i++) v2.add(v1);
        });
        t1.start();
        t2.start();
        try {
            t1.join(5000);
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        if (t1.isAlive() || t2.isAlive()) {
            deadlockDetected = true;
            t1.interrupt();
            t2.interrupt();
        }
        assertEquals(false, deadlockDetected);
    }

    @Test
    public void testDot() {
        double[] a1 = {1, 2, 3};
        double[] a2 = {5, 8, 12};
        double[] a3 = {5, 8};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, COLUMN_MAJOR);
        SharedVector v3 = new SharedVector(a1, COLUMN_MAJOR);
        SharedVector v4 = new SharedVector(a3, ROW_MAJOR);
        // basic test
        double result = v1.dot(v2);
        assertEquals(57, result);
        // same orientation exception test
        assertThrows(IllegalArgumentException.class, () -> v3.dot(v2));
        // different length exception test
        assertThrows(IllegalArgumentException.class, () -> v4.dot(v2));
        // null exception
        assertThrows(NullPointerException.class, () -> v4.dot(null));
    }

    @Test
    public void testConcurrentDotDeadlock() {
        double[] a1 = {1, 2, 3};
        double[] a2 = {5, 8, 12};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, COLUMN_MAJOR);
        boolean deadlockDetected = false;
        Thread t1 = new Thread(() -> {
            for (int i = 0; i < 5000; i++) v1.dot(v2);
        });
        Thread t2 = new Thread(() -> {
            for (int i = 0; i < 5000; i++) v2.dot(v1);
        });
        t1.start();
        t2.start();
        try {
            t1.join(5000);
            t2.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        if (t1.isAlive() || t2.isAlive()) {
            deadlockDetected = true;
            t1.interrupt();
            t2.interrupt();
        }
        assertEquals(false, deadlockDetected);
    }

    @Test
    public void testVecMatMul() {
        double[] a1 = {17, 53, 8};
        double[] a2 = {3, 2, 1};
        double[] a3 = {2, 10};
        double[] a4 = {3, 0};
        double[] a5 = {20, 1};
        double[] a6 = {10, 20, 30};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, ROW_MAJOR);
        SharedMatrix m1 = new SharedMatrix();
        SharedMatrix m2 = new SharedMatrix(new double[][]{a3, a4, a5});
        SharedVector v6 = new SharedVector(a6, COLUMN_MAJOR);
        SharedMatrix m6 = new SharedMatrix(new double[][]{a5});
        // multiply vector with null
        assertThrows(NullPointerException.class, () -> v1.vecMatMul(null));
        // multiply vector with an empty matrix
        assertThrows(IllegalStateException.class, () -> v1.vecMatMul(m1));
        // ROM MAJOR multiplication
        v2.vecMatMul(m2);
        assertEquals(32.0, v2.get(0));
        assertEquals(31.0, v2.get(1));
        assertThrows(IndexOutOfBoundsException.class, () -> v2.get(2));   // v2's dimensions should change as it is the result vector
        assertThrows(IndexOutOfBoundsException.class, () -> v2.get(-1));
        // COLUMN MAJOR multiplication
        m1.loadColumnMajor(new double[][]{a3, a4, a5});
        v2.vecMatMul(m1);
        assertEquals(374.0, v2.get(0));
        assertEquals(96.0, v2.get(1));
        assertEquals(671.0, v2.get(2));
        assertThrows(IndexOutOfBoundsException.class, () -> v2.get(3));
        assertThrows(IndexOutOfBoundsException.class, () -> v2.get(-1));
        // multiply column vector with a legit matrix
        assertThrows(IllegalArgumentException.class, () -> v6.vecMatMul(m6));
        // multiply mismatched dimensions, ROW MAJOR, 1x2 * 3x3
        SharedVector v3 = new SharedVector(a3, ROW_MAJOR);
        double[][] matrix = new double[][]{a1, a2, a6};
        SharedMatrix m3 = new SharedMatrix(matrix);
        assertThrows(IllegalArgumentException.class, () -> v3.vecMatMul(m3));
        // multiply mismatched dimensions, COLUMN MAJOR, 1x2 * 3x3
        m3.loadColumnMajor(matrix);
        assertThrows(IllegalArgumentException.class, () -> v3.vecMatMul(m3));
        // matrix shouldn't change after multiplication
        assertEquals(2.0, m1.get(0).get(0));
        assertEquals(10.0, m2.get(0).get(1));
        assertEquals(3.0, m2.get(1).get(0));
        assertEquals(0.0, m2.get(1).get(1));
        assertEquals(20.0, m2.get(2).get(0));
        assertEquals(1.0, m2.get(2).get(1));
    }

    @Test
    public void testConcurrentVecMatMul() {
        double[] a1 = {2, 10, 1};
        double[] a2 = {3, 0, 1};
        double[] a3 = {20, 1, 1};
        double[] a4 = {3, 2, 1};
        SharedMatrix m1 = new SharedMatrix(new double[][]{a1, a2, a3});
        SharedVector v1 = new SharedVector(a4, ROW_MAJOR);
        Thread t1 = new Thread(() -> v1.vecMatMul(m1));
        Thread t2 = new Thread(() -> v1.vecMatMul(m1));
        t1.start();
        t2.start();
        try{
            t1.join();
            t2.join();
            assertEquals(277.0, v1.get(0));
            assertEquals(326.0, v1.get(1));
            assertEquals(69.0, v1.get(2));
        }
        catch (InterruptedException e){
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
    }
    @Test
    public void testReadWriteInteraction() {
        double[] a1 = {1, 1, 1};
        double[] a2 = {2, 2, 2};
        SharedVector v1 = new SharedVector(a1, ROW_MAJOR);
        SharedVector v2 = new SharedVector(a2, COLUMN_MAJOR);
        AtomicBoolean error = new AtomicBoolean(false);
        Thread reader = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                double res = v1.dot(v2);
                if (Math.abs(res) != 6.0) {
                    error.set(true);
                }
            }
        });
        Thread writer = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                v1.negate();
            }
        });
        reader.start();
        writer.start();
        try {
            reader.join();
            writer.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Test thread got interrupted");
        }
        assertEquals(false, error.get());
    }
}
