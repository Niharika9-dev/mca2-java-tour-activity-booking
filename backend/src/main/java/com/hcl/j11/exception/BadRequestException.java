package com.hcl.j11.exception;

import org.springframework.http.HttpStatus;

/** HTTP 400: business-rule validation failure. */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
