package com.example.decisionevaluator.query;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import lombok.extern.slf4j.Slf4j;

/**
 * Creates the exceptions thrown for invalid requests, writing each one to the error log first. The UI
 * turns them into an HTML error fragment ({@code HomeController#error}).
 */
@Slf4j
final class RequestErrors {

    private RequestErrors() {
    }

    static ResponseStatusException badRequest(String message) {
        return logged(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException logged(HttpStatus status, String message) {
        log.error("{} {}: {}", status.value(), status.getReasonPhrase(), message);
        return new ResponseStatusException(status, message);
    }
}
