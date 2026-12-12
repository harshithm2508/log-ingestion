package com.dash.ingestion.exception;

public class InsufficientInputException extends RuntimeException{
    public InsufficientInputException(String msg){
        super(msg);
    }
}
