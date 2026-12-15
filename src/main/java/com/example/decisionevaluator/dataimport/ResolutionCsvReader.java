package com.example.decisionevaluator.dataimport;

import java.io.Reader;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Reads and validates resolutions.csv (format in doc/data-import.txt). */
public final class ResolutionCsvReader {

    static final List<String> HEADER = List.of("id", "description", "keywords", "date");
    static final int MAX_DESCRIPTION_LENGTH = 4000;
    static final int MAX_KEYWORDS_LENGTH = 255;

    /** {@code keywords} is a phrase that appears word for word in {@code description}. */
    public record ResolutionRow(long id, String description, String keywords, LocalDate date) {
    }

    private ResolutionCsvReader() {
    }

    public static List<ResolutionRow> read(Reader reader, String source) {
        Set<Long> ids = new HashSet<>();
        return CsvRows.read(reader, source, HEADER, row -> {
            long id = row.id("id");
            String description = row.requiredText("description", MAX_DESCRIPTION_LENGTH);
            String keywords = row.requiredText("keywords", MAX_KEYWORDS_LENGTH);
            if (!description.contains(keywords)) {
                throw row.error("keywords '" + keywords + "' do not appear in the description");
            }
            ResolutionRow resolution = new ResolutionRow(id, description, keywords, row.date("date"));
            row.unique(ids, id, "id " + id);
            return resolution;
        });
    }
}
