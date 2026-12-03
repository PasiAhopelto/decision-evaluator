package com.example.decisionevaluator.dataimport;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/**
 * Shared reading and validation for the import CSV files (format in doc/data-import.txt). Every
 * problem is reported as a {@link CsvImportException} naming the file and line.
 */
final class CsvRows {

    private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .get();

    @FunctionalInterface
    interface RowMapper<T> {
        T map(Row row);
    }

    private CsvRows() {
    }

    /** Parses all rows, checking that the header is exactly {@code header}. */
    static <T> List<T> read(Reader reader, String source, List<String> header, RowMapper<T> mapper) {
        try (CSVParser parser = CSVParser.parse(reader, FORMAT)) {
            if (!header.equals(parser.getHeaderNames())) {
                throw new CsvImportException(
                        source + ": header must be " + String.join(",", header) + " but was " + parser.getHeaderNames());
            }
            List<T> rows = new ArrayList<>();
            for (CSVRecord record : parser) {
                Row row = new Row(record, source + " line " + parser.getCurrentLineNumber());
                if (record.size() != header.size()) {
                    throw row.error("expected " + header.size() + " values but found " + record.size());
                }
                rows.add(mapper.map(row));
            }
            return rows;
        } catch (IOException | UncheckedIOException e) {
            throw new CsvImportException(source + ": could not be read: " + e.getMessage(), e);
        }
    }

    /** One CSV record with typed, validated access to its columns. */
    static final class Row {

        private final CSVRecord record;
        private final String where;

        private Row(CSVRecord record, String where) {
            this.record = record;
            this.where = where;
        }

        /** File and line of this row, e.g. "data/votes.csv line 3", for error messages. */
        String location() {
            return where;
        }

        CsvImportException error(String message) {
            return new CsvImportException(where + ": " + message);
        }

        /** A positive integer id (also used for references to other files' ids). */
        long id(String column) {
            String value = record.get(column).strip();
            try {
                long id = Long.parseLong(value);
                if (id > 0) {
                    return id;
                }
            } catch (NumberFormatException e) {
                // reported below
            }
            throw error(column + " must be a positive integer but was '" + value + "'");
        }

        String requiredText(String column, int maxLength) {
            String value = optionalText(column, maxLength);
            if (value == null) {
                throw error(column + " is empty");
            }
            return value;
        }

        /** The stripped value, or {@code null} if it is empty. */
        String optionalText(String column, int maxLength) {
            String value = record.get(column).strip();
            if (value.length() > maxLength) {
                throw error(column + " is longer than " + maxLength + " characters");
            }
            return value.isEmpty() ? null : value;
        }

        /** An ISO-8601 date (yyyy-MM-dd). */
        LocalDate date(String column) {
            LocalDate date = optionalDate(column);
            if (date == null) {
                throw error(column + " is empty");
            }
            return date;
        }

        /** An ISO-8601 date (yyyy-MM-dd), or {@code null} if the value is empty. */
        LocalDate optionalDate(String column) {
            String value = record.get(column).strip();
            if (value.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                throw error(column + " must be a date in yyyy-MM-dd format but was '" + value + "'");
            }
        }

        /** An enum constant, matched case-insensitively by name. */
        <E extends Enum<E>> E enumValue(String column, Class<E> type) {
            String value = record.get(column).strip();
            try {
                return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                List<String> allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name).toList();
                throw error(column + " must be one of " + allowed + " but was '" + value + "'");
            }
        }

        /** Fails if {@code key} was already seen in this file. */
        <K> void unique(Set<K> seen, K key, String description) {
            if (!seen.add(key)) {
                throw error("duplicate " + description);
            }
        }

        /** Fails if {@code id} is not among the ids that exist in the referenced table. */
        void references(Set<Long> existingIds, long id, String column, String table) {
            if (!existingIds.contains(id)) {
                throw error(column + " " + id + " does not exist in " + table);
            }
        }
    }
}
