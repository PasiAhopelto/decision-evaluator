package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.example.decisionevaluator.dataimport.PartyMembershipCsvReader.PartyMembershipRow;

class PartyMembershipCsvReaderTests {

    private static final String HEADER = "id,representative_id,party_id,start_date,end_date\n";
    private static final Set<Long> REPRESENTATIVES = Set.of(1L, 2L);
    private static final Set<Long> PARTIES = Set.of(1L, 2L, 3L);

    private static List<PartyMembershipRow> read(String rows) {
        return PartyMembershipCsvReader.read(new StringReader(HEADER + rows), "memberships.csv", REPRESENTATIVES, PARTIES);
    }

    @Test
    void readsPastAndCurrentMemberships() {
        assertThat(read("1,1,1,2022-01-01,2024-12-31\n2,1,2,2025-01-01,\n3,2,1,2023-05-01,\n")).containsExactly(
                new PartyMembershipRow(1, 1, 1, LocalDate.of(2022, 1, 1), LocalDate.of(2024, 12, 31)),
                new PartyMembershipRow(2, 1, 2, LocalDate.of(2025, 1, 1), null),
                new PartyMembershipRow(3, 2, 1, LocalDate.of(2023, 5, 1), null));
    }

    @Test
    void allowsSwitchingPartyOnTheSameDay() {
        assertThat(read("1,1,1,2022-01-01,2025-06-30\n2,1,2,2025-06-30,\n")).hasSize(2);
    }

    @Test
    void checksOverlapsRegardlessOfRowOrder() {
        assertThat(read("2,1,2,2025-01-01,\n1,1,1,2022-01-01,2024-12-31\n")).hasSize(2);
    }

    @Test
    void rejectsMembershipWhileAnotherIsCurrent() {
        assertThatThrownBy(() -> read("1,1,1,2022-01-01,\n2,1,2,2025-01-01,\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("memberships.csv line 3")
                .hasMessageContaining("membership 2 starting 2025-01-01 overlaps membership 1 of representative 1 (2022-01-01 to current)");
    }

    @Test
    void rejectsMembershipStartingBeforePreviousEnded() {
        assertThatThrownBy(() -> read("1,1,1,2022-01-01,2024-12-31\n2,1,2,2024-06-01,\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("line 3")
                .hasMessageContaining("overlaps membership 1");
    }

    @Test
    void rejectsEndBeforeStart() {
        assertThatThrownBy(() -> read("1,1,1,2024-01-01,2023-12-31\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("end_date 2023-12-31 is before start_date 2024-01-01");
    }

    @Test
    void rejectsMissingStartDate() {
        assertThatThrownBy(() -> read("1,1,1,,\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("start_date is empty");
    }

    @Test
    void rejectsUnknownRepresentativeOrParty() {
        assertThatThrownBy(() -> read("1,9,1,2022-01-01,\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("representative_id 9 does not exist in representatives");
        assertThatThrownBy(() -> read("1,1,9,2022-01-01,\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("party_id 9 does not exist in parties");
    }

    @Test
    void rejectsDuplicateId() {
        assertThatThrownBy(() -> read("1,1,1,2022-01-01,\n1,2,1,2022-01-01,\n"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageContaining("duplicate id 1");
    }
}
