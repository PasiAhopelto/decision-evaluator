package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.PartyCsvReader.PartyRow;

class PartyCsvReaderTests {

    private static List<PartyRow> read(String csv) {
        return PartyCsvReader.read(new StringReader(csv), "test.csv");
    }

    @Test
    void readsRowsIncludingQuotedValues() {
        assertThat(read("""
                id,name
                1,Plain Party
                2,"Comma, Party"
                3,"The ""Quoted"" Party"

                """)).containsExactly(
                new PartyRow(1, "Plain Party"),
                new PartyRow(2, "Comma, Party"),
                new PartyRow(3, "The \"Quoted\" Party"));
    }

    @Test
    void rejectsWrongHeader() {
        assertThatThrownBy(() -> read("id,title\n1,A\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("header must be id,name");
    }

    @Test
    void rejectsNonNumericId() {
        assertThatThrownBy(() -> read("id,name\n1,A\nx,B\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("test.csv line 3")
                .hasMessageContaining("positive integer");
    }

    @Test
    void rejectsNonPositiveId() {
        assertThatThrownBy(() -> read("id,name\n0,A\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("positive integer");
    }

    @Test
    void rejectsEmptyName() {
        assertThatThrownBy(() -> read("id,name\n1,  \n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("name is empty");
    }

    @Test
    void rejectsTooLongName() {
        assertThatThrownBy(() -> read("id,name\n1," + "x".repeat(256) + "\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("longer than 255");
    }

    @Test
    void rejectsDuplicateIdsAndNames() {
        assertThatThrownBy(() -> read("id,name\n1,A\n1,B\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("duplicate id 1");
        assertThatThrownBy(() -> read("id,name\n1,A\n2,A\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("duplicate name 'A'");
    }

    @Test
    void rejectsWrongNumberOfValues() {
        assertThatThrownBy(() -> read("id,name\n1,A,extra\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("expected 2 values but found 3");
    }
}
