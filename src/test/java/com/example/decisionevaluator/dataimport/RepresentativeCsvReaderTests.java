package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.RepresentativeCsvReader.RepresentativeRow;

class RepresentativeCsvReaderTests {

    @Test
    void readsRowsAndAllowsSharedNames() {
        assertThat(RepresentativeCsvReader.read(new StringReader("id,name\n1,Anna Smith\n2,Anna Smith\n"), "r.csv"))
                .containsExactly(new RepresentativeRow(1, "Anna Smith"), new RepresentativeRow(2, "Anna Smith"));
    }

    @Test
    void rejectsDuplicateIdAndEmptyName() {
        assertThatThrownBy(() -> RepresentativeCsvReader.read(new StringReader("id,name\n1,A\n1,B\n"), "r.csv"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("duplicate id 1");
        assertThatThrownBy(() -> RepresentativeCsvReader.read(new StringReader("id,name\n1,\n"), "r.csv"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("name is empty");
    }
}
