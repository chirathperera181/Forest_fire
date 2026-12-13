package com.wildfire.exception;

/**
 * Thrown when user input or state is invalid for the requested operation.
 */
public class InvalidUserDataException extends RuntimeException {

    public InvalidUserDataException(String message) {
        super(message);
    }
}
