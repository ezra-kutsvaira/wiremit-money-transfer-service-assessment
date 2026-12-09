package com.ezra.wiremit.exception;

public class InvalidTransferStateException extends RuntimeException {

    public InvalidTransferStateException(String message){
        super(message);
    }
}
