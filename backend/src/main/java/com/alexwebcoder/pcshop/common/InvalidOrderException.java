package com.alexwebcoder.pcshop.common;

/** An order that passed validation but cannot be placed. Its message is shown to the client. */
public class InvalidOrderException extends RuntimeException {

    public InvalidOrderException(String message) {
        super(message);
    }
}
