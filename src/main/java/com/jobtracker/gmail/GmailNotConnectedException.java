package com.jobtracker.gmail;

public class GmailNotConnectedException extends RuntimeException {
    public GmailNotConnectedException(String message) {
        super(message);
    }
}
