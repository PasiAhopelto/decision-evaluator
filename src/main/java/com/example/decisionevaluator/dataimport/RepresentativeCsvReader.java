package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and validates representatives.csv (format in doc/data-import.txt). */
public final class RepresentativeCsvReader {

    static final List<String> HEADER = List.of("id", "name");
    static final int MAX_NAME_LENGTH = 255;

    public record RepresentativeRow(long id, String name) {
    }

    private RepresentativeCsvReader() {
    }

    /** Names need not be unique: two representatives can share a name. */
    public static List<RepresentativeRow> read(Reader reader, String source) {
        Set<Long> ids = new HashSet<>();
        return CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            String name = row.requiredText("name", MAX_NAME_LENGTH);
            row.unique(ids, id, "id " + id);
            return new RepresentativeRow(id, name);
        });
    }
}
