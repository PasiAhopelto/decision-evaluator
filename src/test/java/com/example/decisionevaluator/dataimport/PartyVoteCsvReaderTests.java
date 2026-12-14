package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.PartyVoteCsvReader.PartyVoteRow;

class PartyVoteCsvReaderTests {

    private static final String HEADER = "id,resolution_id,party_id,yes,no,abstain,absent\n";
    private static final Set<Long> RESOLUTIONS = Set.of(1L, 2L);
    private static final Set<Long> PARTIES = Set.of(1L, 2L, 3L);

    private static List<PartyVoteRow> read(String rows) {
        return PartyVoteCsvReader.read(new StringReader(HEADER + rows), "party_votes.csv", RESOLUTIONS, PARTIES);
    }

    @Test
    void readsCountsIncludingZeros() {
        assertThat(read("1,1,1,12,3,1,0\n2,1,2,0,0,0,0\n3,2,1,5,5,0,2\n")).containsExactly(
                new PartyVoteRow(1, 1, 1, 12, 3, 1, 0),
                new PartyVoteRow(2, 1, 2, 0, 0, 0, 0),
                new PartyVoteRow(3, 2, 1, 5, 5, 0, 2));
    }

    @Test
    void rejectsWrongHeader() {
        assertThatThrownBy(() -> PartyVoteCsvReader.read(new StringReader("id,resolution_id,party_id,yes,no\n"),
                "party_votes.csv", RESOLUTIONS, PARTIES))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("header must be id,resolution_id,party_id,yes,no,abstain,absent");
    }

    @Test
    void rejectsNegativeOrNonNumericCounts() {
        assertThatThrownBy(() -> read("1,1,1,1,-2,0,0\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("party_votes.csv line 2")
                .hasMessageContaining("no must be a non-negative integer but was '-2'");
        assertThatThrownBy(() -> read("1,1,1,1,0,x,0\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("abstain must be a non-negative integer but was 'x'");
    }

    @Test
    void rejectsSecondRowForSamePartyAndResolution() {
        assertThatThrownBy(() -> read("1,1,1,1,0,0,0\n2,1,1,0,1,0,0\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("line 3")
                .hasMessageContaining("duplicate votes of party 1 on resolution 1");
    }

    @Test
    void rejectsUnknownResolutionOrParty() {
        assertThatThrownBy(() -> read("1,9,1,1,0,0,0\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("resolution_id 9 does not exist in resolutions");
        assertThatThrownBy(() -> read("1,1,9,1,0,0,0\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("party_id 9 does not exist in parties");
    }

    @Test
    void rejectsDuplicateId() {
        assertThatThrownBy(() -> read("1,1,1,1,0,0,0\n1,1,2,1,0,0,0\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("duplicate id 1");
    }
}
