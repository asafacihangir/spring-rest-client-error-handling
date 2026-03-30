package org.phoenix.demoapp.exception;

public class RateLimitException extends ApiException {

    public RateLimitException(String message) {
        super(message, 429);
    }
}
