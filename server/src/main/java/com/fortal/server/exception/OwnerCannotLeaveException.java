package com.fortal.server.exception;

public class OwnerCannotLeaveException extends RuntimeException {

    public OwnerCannotLeaveException() {
        super("Community owner cannot leave");
    }
}