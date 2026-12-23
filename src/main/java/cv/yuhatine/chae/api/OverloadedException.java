package cv.yuhatine.chae.api;

/** Raised when a concurrency semaphore is exhausted. */
public class OverloadedException extends RuntimeException {
    public OverloadedException() {
        super("server overloaded");
    }
}
