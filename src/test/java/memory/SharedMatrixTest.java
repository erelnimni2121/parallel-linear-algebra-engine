package memory;

import org.junit.jupiter.api.Test;

import static memory.VectorOrientation.COLUMN_MAJOR;
import static memory.VectorOrientation.ROW_MAJOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

public class SharedMatrixTest {
    @Test
    public void testConstructorAndSimpleGetters(){
        double[][] a1 = {{1,2,3},{4,5,6},{7,8,9}};
        double[][] a2 = {{1,2},null};
        double[][] a3 = {{1,2},{3}};
        SharedMatrix matrix = new SharedMatrix(a1);
        assertEquals(ROW_MAJOR ,matrix.getOrientation());
        assertEquals(3, matrix.length());
        for (int i = 0; i < a1.length; i++){
            for (int j = 0; j < a1[0].length; j++){
                assertEquals(a1[i][j], matrix.get(i).get(j));
            }
        }
        // null exception in constructor
        assertThrows(NullPointerException.class,() -> new SharedMatrix(null));
        assertThrows(NullPointerException.class,() -> new SharedMatrix(a2));
        // illegal matrix exception
        assertThrows(IllegalArgumentException.class,() -> new SharedMatrix(a3));
    }
    @Test
    public void testLoadRowMajor(){
        double[][] a1 = {{1,2,3},{4,5,6},{7,8,9}};
        double[][] a2 = {{1,2},null};
        double[][] a3 = {{1,2},{3}};
        SharedMatrix matrix = new SharedMatrix();
        matrix.loadRowMajor(a1);
        assertEquals(ROW_MAJOR ,matrix.getOrientation());
        assertEquals(3, matrix.length());
        for (int i = 0; i < a1.length; i++){
            for (int j = 0; j < a1[0].length; j++){
                assertEquals(a1[i][j], matrix.get(i).get(j));
            }
        }
        // null exception
        assertThrows(NullPointerException.class,() -> matrix.loadRowMajor(null));
        assertThrows(NullPointerException.class,() -> matrix.loadRowMajor(a2));
        // illegal matrix exception
        assertThrows(IllegalArgumentException.class,() -> matrix.loadRowMajor(a3));
    }
    @Test
    public void testLoadColumnMajor(){
        double[][] a1 = {{1,2,3},{4,5,6},{7,8,9}};
        double[][] a2 = {{1,2},null};
        double[][] a3 = {{1,2},{3}};
        SharedMatrix matrix = new SharedMatrix();
        matrix.loadColumnMajor(a1);
        assertEquals(COLUMN_MAJOR ,matrix.getOrientation());
        assertEquals(3, matrix.length());
        for (int i = 0; i < a1.length; i++){
            for (int j = 0; j < a1[0].length; j++){
                assertEquals(a1[i][j], matrix.get(i).get(j));
            }
        }
        // null exception
        assertThrows(NullPointerException.class,() -> matrix.loadColumnMajor(null));
        assertThrows(NullPointerException.class,() -> matrix.loadColumnMajor(a2));
        // illegal matrix exception
        assertThrows(IllegalArgumentException.class,() -> matrix.loadColumnMajor(a3));
    }
    @Test
    public void testReadRowMajor(){
        // empty matrix test
        SharedMatrix m1 = new SharedMatrix();
        double[][] a = {};
        assertArrayEquals(a, m1.readRowMajor());
        // row oriented matrix test
        double[] a1 = new double[]{1, 2, 3};
        double[] a2 = new double[]{4, 5, 6};
        double[][] matrix = new double[][]{a1, a2};
        m1.loadRowMajor(matrix);
        double[][] out = m1.readRowMajor();
        assertArrayEquals(matrix[0], out[0]);
        assertArrayEquals(matrix[1], out[1]);
        assertEquals(2, out.length);
        assertEquals(3, out[0].length);
        assertEquals(3, out[1].length);
        // column oriented matrix test
        m1.loadColumnMajor(matrix);
        double[][] expected = new double[][] { {1, 4}, {2, 5}, {3, 6} };
        out = m1.readRowMajor();
        assertArrayEquals(expected[0], out[0]);
        assertArrayEquals(expected[1], out[1]);
        assertArrayEquals(expected[2], out[2]);
        assertEquals(3, out.length);
        assertEquals(2, out[0].length);
        assertEquals(2, out[1].length);
        assertEquals(2, out[2].length);
    }
}
