package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.ResolutionCsvReader.ResolutionRow;

class ResolutionCsvReaderTests {

    private static final String HEADER = "id,description,keywords,date\n";

    private static List<ResolutionRow> read(String rows) {
        return ResolutionCsvReader.read(new StringReader(HEADER + rows), "resolutions.csv");
    }

    @Test
    void readsDescriptionsAndKeywords() {
        assertThat(read("1,\"Approve the budget, with changes\",budget,2026-01-15\n2,Open the library on Sundays,library,2026-03-12\n"))
                .containsExactly(
                        new ResolutionRow(1, "Approve the budget, with changes", "budget", LocalDate.of(2026, 1, 15)),
                        new ResolutionRow(2, "Open the library on Sundays", "library", LocalDate.of(2026, 3, 12)));
    }

    @Test
    void rejectsWrongHeader() {
        assertThatThrownBy(() -> ResolutionCsvReader.read(new StringReader("id,title,description,date\n"), "resolutions.csv"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("header must be id,description,keywords,date");
    }

    @Test
    void rejectsEmptyDescriptionOrKeywords() {
        assertThatThrownBy(() -> read("1,,budget,2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("resolutions.csv line 2")
                .hasMessageContaining("description is empty");
        assertThatThrownBy(() -> read("1,Approve the budget,,2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("keywords is empty");
    }

    @Test
    void rejectsKeywordsThatAreNotInTheDescription() {
        assertThatThrownBy(() -> read("1,Approve the budget,library,2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("keywords 'library' do not appear in the description");
        // Case-sensitive, word for word.
        assertThatThrownBy(() -> read("1,Approve the budget,Budget,2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("do not appear in the description");
    }

    @Test
    void rejectsInvalidDate() {
        assertThatThrownBy(() -> read("1,Approve the budget,budget,15.1.2026\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("date must be a date in yyyy-MM-dd format but was '15.1.2026'");
    }

    @Test
    void rejectsTooLongDescriptionOrKeywords() {
        assertThatThrownBy(() -> read("1," + "x".repeat(4001) + ",x,2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("description is longer than 4000 characters");
        assertThatThrownBy(() -> read("1," + "x".repeat(300) + "," + "x".repeat(256) + ",2026-01-15\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("keywords is longer than 255 characters");
    }

    @Test
    void rejectsDuplicateId() {
        assertThatThrownBy(() -> read("1,Approve A,A,2026-01-15\n1,Approve B,B,2026-01-16\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("line 3")
                .hasMessageContaining("duplicate id 1");
    }
}
