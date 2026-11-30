package com.alexwebcoder.pcshop.common;

/** Thrown on purpose for the demo email address, so the checkout's error path can be shown. */
public class SimulatedOrderFailureException extends RuntimeException {

    public SimulatedOrderFailureException() {
        super("Simulated order failure");
    }
}
