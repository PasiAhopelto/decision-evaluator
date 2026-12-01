package com.example.decisionevaluator.dataimport;

/** A CSV import file is missing or malformed. Thrown at startup, so the application does not start. */
public class CsvImportException extends RuntimeException {

    public CsvImportException(String message) {
        super(message);
    }

    public CsvImportException(String message, Throwable cause) {
        super(message, cause);
    }
}
