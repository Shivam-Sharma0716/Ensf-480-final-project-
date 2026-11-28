// Member 3
package flightres.data;

/** Unchecked boundary for JDBC failures; controllers/views can report the cause. */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
