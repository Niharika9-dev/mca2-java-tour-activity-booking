package com.hcl.j11.exception;

import org.springframework.http.HttpStatus;

/** Base for business exceptions that map directly to an HTTP status. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
