package com.fortal.server.exception;

public class InviteNotFoundException extends RuntimeException {
    public InviteNotFoundException(){
        super("Invite not found or expired");
    }
}
