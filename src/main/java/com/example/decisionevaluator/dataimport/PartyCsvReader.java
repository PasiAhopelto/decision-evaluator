package com.example.decisionevaluator.dataimport;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

/** Reads and validates parties.csv (format in doc/data-import.txt). */
public final class PartyCsvReader {

    static final List<String> HEADER = List.of("id", "name");
    static final int MAX_NAME_LENGTH = 255;

    private static final CSVFormat FORMAT = CSVFormat.RFC4180.builder()
            .setHeader()
            .setSkipHeaderRecord(true)
            .setIgnoreEmptyLines(true)
            .get();

    public record PartyRow(long id, String name) {
    }

    private PartyCsvReader() {
    }

    /**
     * @param source file name used in error messages
     * @throws CsvImportException if the content does not follow the format; the message names the line
     */
    public static List<PartyRow> read(Reader reader, String source) {
        try (CSVParser parser = CSVParser.parse(reader, FORMAT)) {
            if (!HEADER.equals(parser.getHeaderNames())) {
                throw new CsvImportException(
                        source + ": header must be " + String.join(",", HEADER) + " but was " + parser.getHeaderNames());
            }
            List<PartyRow> rows = new ArrayList<>();
            Set<Long> ids = new HashSet<>();
            Set<String> names = new HashSet<>();
            for (CSVRecord record : parser) {
                String where = source + " line " + parser.getCurrentLineNumber();
                if (record.size() != HEADER.size()) {
                    throw new CsvImportException(where + ": expected " + HEADER.size() + " values but found " + record.size());
                }
                long id = parseId(record.get("id"), where);
                String name = record.get("name").strip();
                if (name.isEmpty()) {
                    throw new CsvImportException(where + ": name is empty");
                }
                if (name.length() > MAX_NAME_LENGTH) {
                    throw new CsvImportException(where + ": name is longer than " + MAX_NAME_LENGTH + " characters");
                }
                if (!ids.add(id)) {
                    throw new CsvImportException(where + ": duplicate id " + id);
                }
                if (!names.add(name)) {
                    throw new CsvImportException(where + ": duplicate name '" + name + "'");
                }
                rows.add(new PartyRow(id, name));
            }
            return rows;
        } catch (IOException | UncheckedIOException e) {
            throw new CsvImportException(source + ": could not be read: " + e.getMessage(), e);
        }
    }

    private static long parseId(String value, String where) {
        try {
            long id = Long.parseLong(value.strip());
            if (id <= 0) {
                throw new CsvImportException(where + ": id must be a positive integer but was " + value);
            }
            return id;
        } catch (NumberFormatException e) {
            throw new CsvImportException(where + ": id must be a positive integer but was '" + value + "'", e);
        }
    }
}
