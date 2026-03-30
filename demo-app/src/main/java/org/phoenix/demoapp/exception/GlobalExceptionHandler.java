package org.phoenix.demoapp.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpStatusCodeException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        log.warn("Not found: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(404), ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(UnauthorizedException ex) {
        log.warn("Unauthorized: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(401), ex.getMessage());
    }

    @ExceptionHandler(RateLimitException.class)
    public ProblemDetail handleRateLimit(RateLimitException ex) {
        log.warn("Rate limit exceeded: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(429), ex.getMessage());
    }

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiError(ApiException ex) {
        log.error("API error (status {}): {}", ex.getStatusCode(), ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(ex.getStatusCode()), ex.getMessage());
    }

    @ExceptionHandler(HttpStatusCodeException.class)
    public ProblemDetail handle(HttpStatusCodeException ex) {
        log.error("HTTP error (status {}): {}", ex.getStatusCode(), ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                ex.getStatusCode(), ex.getMessage());
    }
}
