package com.hcl.j11.exception;

import org.springframework.http.HttpStatus;

/** HTTP 403: authenticated but not the owner of the resource. */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
