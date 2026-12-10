package com.accessflow.exception;

public class CardAlreadyAssignedException extends RuntimeException {
    public CardAlreadyAssignedException(String message) {
        super(message);
    }
}