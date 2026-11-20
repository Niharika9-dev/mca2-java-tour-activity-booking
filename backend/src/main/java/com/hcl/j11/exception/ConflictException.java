package com.hcl.j11.exception;

import org.springframework.http.HttpStatus;

/** HTTP 409: state conflict such as duplicate email, full slot or invalid status change. */
public class ConflictException extends ApiException {

    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
