package cv.yuhatine.chae.api;

import cv.yuhatine.chae.infrastructure.images.ImageError;
import cv.yuhatine.chae.infrastructure.images.ImageException;
import cv.yuhatine.chae.infrastructure.proxy.ProxyException;
import cv.yuhatine.chae.infrastructure.security.InvalidClientAddressException;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamError;
import cv.yuhatine.chae.infrastructure.upstream.UpstreamException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Converts internal errors to safe JSON responses without leaking upstream
 * bodies, credentials, hosts or internal paths.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static ResponseEntity<ApiEnvelope.ErrorResponse> error(HttpServletRequest request,
            int status, String code, String message) {
        String requestId = RequestIds.of(request);
        return ResponseEntity.status(status).body(new ApiEnvelope.ErrorResponse(false,
                requestId.isEmpty() ? null : requestId,
                new ApiEnvelope.ErrorPayload(code, message)));
    }

    @ExceptionHandler(UpstreamException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleUpstream(UpstreamException ex,
            HttpServletRequest request) {
        UpstreamError kind = ex.kind();
        return switch (kind) {
            case INVALID_QUERY, INVALID_ID ->
                    error(request, 400, "invalid_request", ex.getMessage());
            case NOT_FOUND -> error(request, 404, "not_found", "The requested resource was not found.");
            case CIRCUIT_OPEN ->
                    error(request, 503, "upstream_unavailable", "Upstream data is temporarily unavailable.");
            case UPSTREAM, SCHEMA -> {
                log.warn("upstream failure error={}", ex.getMessage());
                yield error(request, 502, "upstream_error", "Upstream data is temporarily unavailable.");
            }
        };
    }

    @ExceptionHandler(ImageException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleImage(ImageException ex,
            HttpServletRequest request) {
        ImageError kind = ex.kind();
        return switch (kind) {
            case UNKNOWN_HASH -> error(request, 404, "not_found", "The requested resource was not found.");
            case MALFORMED_HASH ->
                    error(request, 400, "invalid_image_reference", "The image reference is invalid.");
            case TOO_LARGE ->
                    error(request, 502, "image_too_large", "The upstream image exceeds the size limit.");
            case CONTENT_TYPE, INVALID_SOURCE ->
                    error(request, 502, "invalid_image_content", "The upstream response is not a supported image.");
            case UPSTREAM_STATUS ->
                    error(request, 502, "image_fetch_failed", "The image could not be loaded.");
        };
    }

    @ExceptionHandler(ProxyException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleProxy(ProxyException ex,
            HttpServletRequest request) {
        return error(request, 503, "upstream_unavailable", "Upstream data is temporarily unavailable.");
    }

    @ExceptionHandler(InvalidClientAddressException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleClientAddress(
            InvalidClientAddressException ex, HttpServletRequest request) {
        return error(request, 400, "invalid_client_address",
                "The client address could not be determined.");
    }

    @ExceptionHandler(OverloadedException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleOverloaded(OverloadedException ex,
            HttpServletRequest request) {
        return error(request, 503, "overloaded", "The service is handling too many concurrent requests.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return error(request, 405, "method_not_allowed", "The requested method is not allowed.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleNotFound(NoResourceFoundException ex,
            HttpServletRequest request) {
        return error(request, 404, "not_found", "The requested route was not found.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleTooLarge(MaxUploadSizeExceededException ex,
            HttpServletRequest request) {
        return error(request, 413, "request_too_large", "The request is too large.");
    }

    @ExceptionHandler(org.springframework.web.context.request.async.AsyncRequestNotUsableException.class)
    public void handleAsyncNotUsable(
            org.springframework.web.context.request.async.AsyncRequestNotUsableException ex) {
        log.debug("client connection closed while writing response");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiEnvelope.ErrorResponse> handleUnexpected(Exception ex,
            HttpServletRequest request) {
        log.error("unhandled handler error type={} message={}", ex.getClass().getSimpleName(),
                ex.getMessage() == null ? "" : ex.getMessage().replaceAll("[\\r\\n]", " "));
        return error(request, 500, "internal_error", "An internal error occurred.");
    }
}
