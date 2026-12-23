package cv.yuhatine.chae.infrastructure.security;

/** Raised when the client address cannot be determined safely. */
public class InvalidClientAddressException extends RuntimeException {
    public InvalidClientAddressException(String message) {
        super(message);
    }
}
