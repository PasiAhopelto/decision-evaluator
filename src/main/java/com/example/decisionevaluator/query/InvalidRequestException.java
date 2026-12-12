package com.example.decisionevaluator.query;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * An invalid request. {@link #getReason()} is the English text for the log; {@link #getMessageCode()}
 * and {@link #getMessageArguments()} let the UI show the message in the user's language
 * (messages*.properties).
 */
public class InvalidRequestException extends ResponseStatusException {

    private final String messageCode;
    private final Object[] messageArguments;

    InvalidRequestException(String messageCode, String englishMessage, Object... messageArguments) {
        super(HttpStatus.BAD_REQUEST, englishMessage);
        this.messageCode = messageCode;
        this.messageArguments = messageArguments.clone();
    }

    public String getMessageCode() {
        return messageCode;
    }

    public Object[] getMessageArguments() {
        return messageArguments.clone();
    }
}
