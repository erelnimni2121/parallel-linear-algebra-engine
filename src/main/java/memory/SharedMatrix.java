package memory;

import static memory.VectorOrientation.COLUMN_MAJOR;
import static memory.VectorOrientation.ROW_MAJOR;

public class SharedMatrix {

    private volatile SharedVector[] vectors = {}; // underlying vectors

    public SharedMatrix() {
    }

    // @PRE: @param matrix != null && for all i, @param matrix[i] != null && @param matrix[i].length == @param matrix[0].length
    // @POST: this becomes Shared Matrix with the values of @param matrix in ROW_MAJOR orientation.
    public SharedMatrix(double[][] matrix) {
        if (matrix == null)
            throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
        int length = 0;
        if (matrix[0] != null)
            length = matrix[0].length;
        else
            throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
        for (int i = 1; i < matrix.length; i++){
            if (matrix[i] == null)
                throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
            else if (matrix[i].length != length)
                throw new IllegalArgumentException("IllegalArgumentException: param matrix of the constructor of SharedMatrix is invalid");
        }
        vectors = new SharedVector[matrix.length];
        for (int i = 0; i < vectors.length; i++){
            vectors[i] = new SharedVector(matrix[i], ROW_MAJOR);
        }
    }

    // @PRE: @param matrix != null && for all i, @param matrix[i] != null && @param matrix[i].length == @param matrix[0].length
    // @POST: this becomes Shared Matrix with the values of @param matrix in ROW_MAJOR orientation.
    public void loadRowMajor(double[][] matrix) {
        if (matrix == null)
            throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
        int length = 0;
        if (matrix[0] != null)
            length = matrix[0].length;
        else
            throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
        for (int i = 1; i < matrix.length; i++){
            if (matrix[i] == null)
                throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
            else if (matrix[i].length != length)
                throw new IllegalArgumentException("IllegalArgumentException: param matrix of the constructor of SharedMatrix is invalid");
        }
        vectors = new SharedVector[matrix.length];
        for(int i = 0; i < matrix.length; i++)
            vectors[i] = new SharedVector(matrix[i], ROW_MAJOR);
    }

    // @PRE: @param matrix != null && for all i, @param matrix[i] != null && @param matrix[i].length == @param matrix[0].length
    // @POST: this becomes Shared Matrix with the values of @param matrix in COLUMN_MAJOR orientation.
    public void loadColumnMajor(double[][] matrix) {
        if (matrix == null)
            throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
        int length = 0;
        if (matrix[0] != null)
            length = matrix[0].length;
        else
            throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
        for (int i = 1; i < matrix.length; i++){
            if (matrix[i] == null)
                throw new NullPointerException("NullPointerException: param matrix of the constructor of SharedMatrix must be initialized");
            else if (matrix[i].length != length)
                throw new IllegalArgumentException("IllegalArgumentException: param matrix of the constructor of SharedMatrix is invalid");
        }
        vectors = new SharedVector[matrix.length];
        for(int i = 0; i < matrix.length; i++)
            vectors[i] = new SharedVector(matrix[i], COLUMN_MAJOR);
    }

    // @PRE: none
    // @POST: Returns two-dimensional array that represents this
    public double[][] readRowMajor() {
        double[][] ret = {};
        int row_size;
        int column_size;
        SharedVector[] temp = vectors;
        if (temp.length == 0)
            return ret;
        acquireAllVectorReadLocks(temp);
        try{
            VectorOrientation matrix_state = temp[0].getOrientation();
            if(matrix_state == ROW_MAJOR){
                row_size = temp.length;
                column_size = temp[0].length();
            }
            else{
                row_size = temp[0].length();
                column_size = temp.length;
            }
            ret = new double[row_size][column_size];
            for (int i = 0; i < row_size; i++){
                for (int j = 0; j < column_size; j++){
                    if (matrix_state == ROW_MAJOR)
                        ret[i][j] = temp[i].get(j);
                    else
                        ret[i][j] = temp[j].get(i);
                }
            }
        }
        finally{
            releaseAllVectorReadLocks(temp);
        }
        return ret;
    }


    // @PRE: @param index <= length() && @param index >= 0
    // @POST: Returns the vector at vector[index]
    public SharedVector get(int index) {
        SharedVector[] temp = vectors;
        if(index >= temp.length || index < 0)
            throw new IndexOutOfBoundsException("IndexOutOfBoundsException: param index of get(index) in SharedMatrix is out of bounds");
        return temp[index];
    }

    // @PRE: none
    // @POST: Returns the number of elements in the vector.
    public int length() {
        return vectors.length;
    }

    // @PRE: vectors.length > 0
    // @POST: Returns the matrix orientation.
    public VectorOrientation getOrientation() {
        SharedVector[] temp = vectors;
        if (temp.length == 0)
            throw new IllegalStateException("IllegalStateException: getOrientation() in SharedMatrix can be used only if SharedMatrix is not empty");
        return temp[0].getOrientation();
    }

    // @PRE: vecs != null && for each element in @param vecs, element != null
    // @POST: The current thread holds the read lock for each element in @param vecs.
    private void acquireAllVectorReadLocks(SharedVector[] vecs) {
        for (int i = 0; i < vecs.length; i++)
            vecs[i].readLock();
    }

    // @PRE: vecs != null && for each element in @param vecs, element != null
             // The current thread holds the read lock for each element in @param vecs.
    // @POST: The read lock is released for each element in @param vecs.
    private void releaseAllVectorReadLocks(SharedVector[] vecs) {
        for (int i = 0; i < vecs.length; i++)
            vecs[i].readUnlock();
    }

    // @PRE: vecs != null && for each element in @param vecs, element != null
    // @POST: The current thread holds the write lock for each element in @param vecs.
    private void acquireAllVectorWriteLocks(SharedVector[] vecs) {
        for (int i = 0; i < vecs.length; i++)
            vecs[i].writeLock();
    }

    // @PRE: vecs != null && for each element in @param vecs, element != null
             // The current thread holds the write lock for each element in @param vecs.
    // @POST: The write lock is released for each element in @param vecs.
    private void releaseAllVectorWriteLocks(SharedVector[] vecs) {
        for (int i = 0; i < vecs.length; i++)
            vecs[i].writeUnlock();
    }
}
