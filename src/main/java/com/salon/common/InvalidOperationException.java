package com.salon.common;

/** The request is well-formed but not allowed (e.g. removing more stock than exists). Mapped to HTTP 400. */
public class InvalidOperationException extends RuntimeException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
