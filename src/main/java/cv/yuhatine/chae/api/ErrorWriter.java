package cv.yuhatine.chae.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/** Serializes safe JSON error envelopes for filters and controllers. */
@Component
public class ErrorWriter {

    private final ObjectMapper mapper;

    public ErrorWriter(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public void write(HttpServletRequest request, HttpServletResponse response, int status,
            String code, String message) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        String requestId = RequestIds.of(request);
        ApiEnvelope.ErrorResponse body = new ApiEnvelope.ErrorResponse(false,
                requestId.isEmpty() ? null : requestId,
                new ApiEnvelope.ErrorPayload(code, message));
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(response.getOutputStream(), body);
    }

    public void writeJson(HttpServletRequest request, HttpServletResponse response, int status,
            Object body) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        mapper.writeValue(response.getOutputStream(), body);
    }

    public byte[] bytes(Object body) {
        return mapper.writeValueAsBytes(body);
    }
}
