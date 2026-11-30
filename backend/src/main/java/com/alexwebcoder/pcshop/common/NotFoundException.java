package com.alexwebcoder.pcshop.common;

/** A requested resource does not exist. Its message is shown to the client, so it must not contain internals. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
