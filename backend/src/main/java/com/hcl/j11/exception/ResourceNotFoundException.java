package com.hcl.j11.exception;

import org.springframework.http.HttpStatus;

/** HTTP 404: entity does not exist or is not visible to the caller. */
public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
