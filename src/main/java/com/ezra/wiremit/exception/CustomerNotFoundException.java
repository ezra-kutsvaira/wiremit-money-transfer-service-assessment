package com.ezra.wiremit.exception;

import com.ezra.wiremit.entity.Transfer;

public class CustomerNotFoundException  extends RuntimeException{

    public CustomerNotFoundException(Long id){
        super("Customer" + id + " was not found");
    }
}
