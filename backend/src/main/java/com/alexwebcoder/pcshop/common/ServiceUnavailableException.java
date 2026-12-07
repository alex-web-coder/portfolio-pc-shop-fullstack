package com.alexwebcoder.pcshop.common;

/** A feature is switched off or not configured. The message is sent to the client as the problem detail. */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
