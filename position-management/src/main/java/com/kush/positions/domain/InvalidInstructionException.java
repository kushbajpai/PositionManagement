package com.kush.positions.domain;

/** A transaction that breaks a business rule, as opposed to a malformed request. */
public class InvalidInstructionException extends RuntimeException {

    public InvalidInstructionException(String message) {
        super(message);
    }
}
