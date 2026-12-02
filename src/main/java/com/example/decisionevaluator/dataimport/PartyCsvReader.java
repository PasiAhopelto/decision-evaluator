package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and validates parties.csv (format in doc/data-import.txt). */
public final class PartyCsvReader {

    static final List<String> HEADER = List.of("id", "name");
    static final int MAX_NAME_LENGTH = 255;

    public record PartyRow(long id, String name) {
    }

    private PartyCsvReader() {
    }

    /**
     * @param source file name used in error messages
     * @throws CsvImportException if the content does not follow the format; the message names the line
     */
    public static List<PartyRow> read(Reader reader, String source) {
        Set<Long> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        return CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            String name = row.requiredText("name", MAX_NAME_LENGTH);
            row.unique(ids, id, "id " + id);
            row.unique(names, name, "name '" + name + "'");
            return new PartyRow(id, name);
        });
    }
}
