package memory;

import java.util.concurrent.locks.ReadWriteLock;

import static memory.VectorOrientation.COLUMN_MAJOR;
import static memory.VectorOrientation.ROW_MAJOR;

public class SharedVector {

    private double[] vector;
    private VectorOrientation orientation;
    private ReadWriteLock lock = new java.util.concurrent.locks.ReentrantReadWriteLock();

    public SharedVector(double[] vector, VectorOrientation orientation) {
        if(vector == null)
            throw new IllegalArgumentException("IllegalArgumentException: param vector of the  constructor of SharedVector must be initialized");
        this.vector = vector;
        this.orientation = orientation;
    }

    // @PRE: this.vector != null && @param index <= length() && @param index >= 0
    // @POST: Returns the element at this.vector[index]
    public double get(int index) {
        readLock();
        try {
            if(vector == null)
                throw new NullPointerException("NullPointerException: vector field in SharedVector must be initialized");
            if (index >= vector.length || index < 0)
                throw new IndexOutOfBoundsException("IndexOutOfBoundsException: param index of get(index) in SharedVector must be between 0 and " + vector.length);
            return vector[index];
        }
        finally {
            readUnlock();
        }
    }

    // @PRE: vector != null
    // @POST: Returns the number of elements in the vector.
    public int length() {
        readLock();
        try {
            if (vector == null)
                throw new NullPointerException("NullPointerException: vector field in SharedVector must be initialized");
            return vector.length;
        }
        finally {
            readUnlock();
        }
    }

    // @PRE: none
    // @POST: Returns the vector orientation.
    public VectorOrientation getOrientation() {
        readLock();
        try{
            return orientation;
        }
        finally {
            readUnlock();
        }
    }

    // @PRE: none
    // @POST: The current thread holds the write lock.
    public void writeLock() {
        lock.writeLock().lock();
    }

    // @PRE: The current thread holds the write lock.
    // @POST: The write lock is released.
    public void writeUnlock() {
        lock.writeLock().unlock();
    }

    // @PRE: None
    // @POST: The current thread holds the read lock.
    public void readLock() {
        lock.readLock().lock();
    }

    // @PRE: The current thread holds the read lock.
    // @POST: The read lock is released.
    public void readUnlock() {
        lock.readLock().unlock();
    }

    // @PRE: none
    // @POST: getOrientation() != @PRE(getOrientation()).
    public void transpose() {
        writeLock();
        try{
            if (orientation == ROW_MAJOR)
                orientation = COLUMN_MAJOR;
            else
                orientation = ROW_MAJOR;
        }
        finally {
            writeUnlock();
        }
    }

    // @PRE: @param other != null && getOrientation() == @param other.getOrientation() && length() == @param other.length()
    // @POST: for all i, get(i) = @PRE(get(i)) + @param other.get(i)
    public void add(SharedVector other) {
        if(other == null)
            throw new NullPointerException("NullPointerException: param other of add(other) in SharedVector must be initialized");
        if (System.identityHashCode(this) < System.identityHashCode(other)){
            writeLock();
            other.readLock();
        }
        else if(System.identityHashCode(this) > System.identityHashCode(other)){
            other.readLock();
            writeLock();
        }
        else
            writeLock();
        try {
            if (orientation != other.orientation || vector.length != other.vector.length)
                throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
            for (int i = 0; i < vector.length; i++) {
                vector[i] = vector[i] + other.vector[i];
            }
        } finally{
            if (System.identityHashCode(this) != System.identityHashCode(other))
                other.readUnlock();
            writeUnlock();
        }
    }

    // @PRE: none
    // @POST: for all i, vector[i] == -@PRE(vector[i]).
    public void negate() {
        writeLock();
        try {
            for (int i = 0; i < vector.length; i++)
                vector[i] = -vector[i];
        }finally {
            writeUnlock();
        }
    }

    // @PRE: @param other != null && ((length() == 1 || (length() > 1 && getOrientation() != @param other.getOrientation())) && length() == @param other.length())
    // @POST: Returns Sum(i=0 to length()-1) of (get(i) * @param other.get(i))
    public double dot(SharedVector other) {
        if(other == null)
            throw new NullPointerException("NullPointerException: param other of dot(other) in SharedVector must be initialized");
        if (System.identityHashCode(this) < System.identityHashCode(other)){
            readLock();
            other.readLock();
        }
        else if(System.identityHashCode(this) > System.identityHashCode(other)){
            other.readLock();
            readLock();
        }
        else
            readLock();
        double ret = 0;
        try {
            if (vector.length != other.vector.length || (orientation == other.orientation && length() > 1))
                throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
            for (int i = 0; i < vector.length; i++)
                ret += vector[i] * other.vector[i];
        }
        finally {
            if (System.identityHashCode(this) != System.identityHashCode(other))
                other.readUnlock();
            readUnlock();
        }
        return ret;
    }

    // @PRE: matrix != null && getOrientation() == ROW_MAJOR && length() == matrix.rowCount (number of rows in matrix)
    // @POST: this becomes the result of (this * matrix).
    public void vecMatMul(SharedMatrix matrix) {
        if (matrix == null)
            throw new NullPointerException("NullPointerException: param matrix of vecMAtMul(matrix) in SharedVector must be initialized");
        int row_size;
        int column_size;
        VectorOrientation matrix_state = matrix.getOrientation();
        if (matrix_state == ROW_MAJOR) {
            row_size = matrix.length();
            column_size = matrix.get(0).length();
        }
        else{
            row_size = matrix.get(0).length();
            column_size = matrix.length();
        }
        writeLock();
        try{
            if ((orientation == ROW_MAJOR && vector.length != row_size) || orientation == COLUMN_MAJOR )
                throw new IllegalArgumentException("Illegal operation: dimensions mismatch");
            double[] newvector = new double[column_size];
            for (int i = 0; i < column_size; i++){
                double temp = 0;
                SharedVector tempvector = null;
                if (matrix_state == COLUMN_MAJOR)
                    tempvector = matrix.get(i);
                for (int j = 0; j < row_size; j++) {
                    if (matrix_state == COLUMN_MAJOR)
                        temp += vector[j] * tempvector.get(j);
                    else
                        temp += vector[j] * matrix.get(j).get(i);
                }
                newvector[i] = temp;
            }
            vector = newvector;
        }
        finally {
            writeUnlock();
        }
    }
}
