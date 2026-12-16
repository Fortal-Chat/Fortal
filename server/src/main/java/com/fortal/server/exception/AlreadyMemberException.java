package com.fortal.server.exception;

public class AlreadyMemberException extends RuntimeException {

    public AlreadyMemberException() {
        super("User is already a community member");
    }
}
