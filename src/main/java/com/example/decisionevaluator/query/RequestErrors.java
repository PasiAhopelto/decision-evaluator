package com.example.decisionevaluator.query;

import lombok.extern.slf4j.Slf4j;

/**
 * Creates the exceptions thrown for invalid requests, writing each one to the error log (in English)
 * first. The UI turns them into an HTML error fragment in the user's language
 * ({@code HomeController#error}).
 */
@Slf4j
final class RequestErrors {

    private RequestErrors() {
    }

    /**
     * @param messageCode key in messages*.properties; its arguments are {@code messageArguments}
     * @param englishMessage the same message in English, for the log
     */
    static InvalidRequestException badRequest(String messageCode, String englishMessage, Object... messageArguments) {
        log.error("400 Bad Request: {}", englishMessage);
        return new InvalidRequestException(messageCode, englishMessage, messageArguments);
    }
}
