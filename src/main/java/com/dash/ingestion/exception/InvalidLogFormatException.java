package com.dash.ingestion.exception;

public class InvalidLogFormatException extends RuntimeException{
    public InvalidLogFormatException(String msg){
        super(msg);
    }
}
