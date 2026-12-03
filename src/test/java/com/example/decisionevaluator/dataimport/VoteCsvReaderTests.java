package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.VoteCsvReader.VoteRow;
import com.example.decisionevaluator.domain.VoteValue;

class VoteCsvReaderTests {

    private static final String HEADER = "id,resolution_id,representative_id,value\n";
    private static final Set<Long> RESOLUTIONS = Set.of(1L, 2L);
    private static final Set<Long> REPRESENTATIVES = Set.of(1L, 2L, 3L);

    private static List<VoteRow> read(String rows) {
        return VoteCsvReader.read(new StringReader(HEADER + rows), "votes.csv", RESOLUTIONS, REPRESENTATIVES);
    }

    @Test
    void readsRowsWithCaseInsensitiveValues() {
        assertThat(read("1,1,1,YES\n2,1,2,no\n3,2,1,Abstain\n")).containsExactly(
                new VoteRow(1, 1, 1, VoteValue.YES),
                new VoteRow(2, 1, 2, VoteValue.NO),
                new VoteRow(3, 2, 1, VoteValue.ABSTAIN));
    }

    @Test
    void rejectsUnknownValue() {
        assertThatThrownBy(() -> read("1,1,1,MAYBE\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("votes.csv line 2")
                .hasMessageContaining("value must be one of [YES, NO, ABSTAIN] but was 'MAYBE'");
    }

    @Test
    void rejectsSecondVoteBySameRepresentativeOnSameResolution() {
        assertThatThrownBy(() -> read("1,1,1,YES\n2,1,1,NO\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("line 3")
                .hasMessageContaining("duplicate vote by representative 1 on resolution 1");
    }

    @Test
    void rejectsUnknownResolution() {
        assertThatThrownBy(() -> read("1,9,1,YES\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("resolution_id 9 does not exist in resolutions");
    }

    @Test
    void rejectsUnknownRepresentative() {
        assertThatThrownBy(() -> read("1,1,9,YES\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("representative_id 9 does not exist in representatives");
    }

    @Test
    void rejectsDuplicateId() {
        assertThatThrownBy(() -> read("1,1,1,YES\n1,1,2,NO\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("duplicate id 1");
    }
}
