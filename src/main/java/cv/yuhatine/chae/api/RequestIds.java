package cv.yuhatine.chae.api;

import jakarta.servlet.http.HttpServletRequest;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Request identity shared by the filters, error handlers and metadata endpoint. */
public final class RequestIds {

    public static final String HEADER = "X-Request-ID";
    public static final String ATTRIBUTE = "chae.requestId";

    private static final SecureRandom RANDOM = new SecureRandom();

    private RequestIds() {
    }

    public static String newId() {
        byte[] bytes = new byte[8];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    public static String of(HttpServletRequest request) {
        Object value = request == null ? null : request.getAttribute(ATTRIBUTE);
        return value instanceof String text ? text : "";
    }

    public static String current() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return of(attributes.getRequest());
        }
        return "";
    }
}
