package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and validates resolutions.csv (format in doc/data-import.txt). */
public final class ResolutionCsvReader {

    static final List<String> HEADER = List.of("id", "title", "description", "date");
    static final int MAX_TITLE_LENGTH = 255;
    static final int MAX_DESCRIPTION_LENGTH = 4000;

    /** {@code description} is {@code null} when the CSV value is empty. */
    public record ResolutionRow(long id, String title, String description, LocalDate date) {
    }

    private ResolutionCsvReader() {
    }

    public static List<ResolutionRow> read(Reader reader, String source) {
        Set<Long> ids = new HashSet<>();
        return CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            ResolutionRow resolution = new ResolutionRow(
                    id,
                    row.requiredText("title", MAX_TITLE_LENGTH),
                    row.optionalText("description", MAX_DESCRIPTION_LENGTH),
                    row.date("date"));
            row.unique(ids, id, "id " + id);
            return resolution;
        });
    }
}
