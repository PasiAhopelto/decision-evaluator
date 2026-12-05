package com.example.decisionevaluator.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import lombok.extern.slf4j.Slf4j;

/**
 * Creates the exceptions the REST interface throws for invalid requests, writing each one to the
 * error log first. Spring turns them into RFC 9457 problem details.
 */
@Slf4j
final class ApiErrors {

    private ApiErrors() {
    }

    static ResponseStatusException badRequest(String message) {
        return logged(HttpStatus.BAD_REQUEST, message);
    }

    static ResponseStatusException notFound(String message) {
        return logged(HttpStatus.NOT_FOUND, message);
    }

    private static ResponseStatusException logged(HttpStatus status, String message) {
        log.error("{} {}: {}", status.value(), status.getReasonPhrase(), message);
        return new ResponseStatusException(status, message);
    }
}
