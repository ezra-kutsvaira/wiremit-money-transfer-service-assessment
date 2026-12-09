package com.ezra.wiremit.exception;

public class TransferNotFoundException extends RuntimeException {

    public TransferNotFoundException(Long id) {
        super("Transfer " + id + " was not found");
    }
}
