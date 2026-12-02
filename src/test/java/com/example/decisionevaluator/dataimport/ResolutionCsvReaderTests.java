package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.ResolutionCsvReader.ResolutionRow;

class ResolutionCsvReaderTests {

    private static final String HEADER = "id,title,description,date\n";

    private static List<ResolutionRow> read(String rows) {
        return ResolutionCsvReader.read(new StringReader(HEADER + rows), "resolutions.csv");
    }

    @Test
    void readsRowsWithOptionalDescription() {
        assertThat(read("1,Budget,\"Approve, with changes\",2026-01-15\n2,Library,,2026-03-12\n")).containsExactly(
                new ResolutionRow(1, "Budget", "Approve, with changes", LocalDate.of(2026, 1, 15)),
                new ResolutionRow(2, "Library", null, LocalDate.of(2026, 3, 12)));
    }

    @Test
    void rejectsWrongHeader() {
        assertThatThrownBy(() -> ResolutionCsvReader.read(new StringReader("id,title,date\n"), "resolutions.csv"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("header must be id,title,description,date");
    }

    @Test
    void rejectsEmptyTitle() {
        assertThatThrownBy(() -> read("1,,Something,2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("resolutions.csv line 2")
                .hasMessageContaining("title is empty");
    }

    @Test
    void rejectsInvalidDate() {
        assertThatThrownBy(() -> read("1,Budget,,15.1.2026\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("date must be a date in yyyy-MM-dd format but was '15.1.2026'");
    }

    @Test
    void rejectsTooLongDescription() {
        assertThatThrownBy(() -> read("1,Budget," + "x".repeat(4001) + ",2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("description is longer than 4000 characters");
    }

    @Test
    void rejectsDuplicateId() {
        assertThatThrownBy(() -> read("1,A,,2026-01-15\n1,B,,2026-01-16\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("line 3")
                .hasMessageContaining("duplicate id 1");
    }
}
