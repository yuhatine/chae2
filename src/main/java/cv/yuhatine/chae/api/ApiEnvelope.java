package cv.yuhatine.chae.api;

/** Stable JSON envelopes shared by every REST response. */
public final class ApiEnvelope {

    public record Success(boolean ok, Object data) {
    }

    public record ErrorPayload(String code, String message) {
    }

    public record ErrorResponse(boolean ok, String requestId, ErrorPayload error) {
    }

    private ApiEnvelope() {
    }

    public static Success success(Object data) {
        return new Success(true, data);
    }
}
