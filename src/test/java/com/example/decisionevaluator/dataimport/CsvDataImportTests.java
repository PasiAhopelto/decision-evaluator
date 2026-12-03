package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.function.BiFunction;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.example.decisionevaluator.dataimport.PartyCsvReader.PartyRow;
import com.example.decisionevaluator.dataimport.PartyMembershipCsvReader.PartyMembershipRow;
import com.example.decisionevaluator.dataimport.RepresentativeCsvReader.RepresentativeRow;
import com.example.decisionevaluator.dataimport.ResolutionCsvReader.ResolutionRow;
import com.example.decisionevaluator.dataimport.VoteCsvReader.VoteRow;
import com.example.decisionevaluator.domain.Party;
import com.example.decisionevaluator.domain.Representative;
import com.example.decisionevaluator.domain.VoteValue;

/** The real CSV files in data/ are valid and are in the database once the application has started. */
@SpringBootTest
class CsvDataImportTests {

    // Other tests insert their own rows with ids >= 101; imported sample data stays below that.
    private static final String IMPORTED = " WHERE id < 100 ORDER BY id";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManager entityManager;

    private static <T> List<T> readFile(String resource, BiFunction<Reader, String, List<T>> reader) throws Exception {
        try (Reader in = new InputStreamReader(
                CsvDataImportTests.class.getClassLoader().getResourceAsStream(resource), StandardCharsets.UTF_8)) {
            return reader.apply(in, resource);
        }
    }

    @Test
    void partiesAreImported() throws Exception {
        assertThat(jdbc.query("SELECT id, name FROM party" + IMPORTED,
                (rs, i) -> new PartyRow(rs.getLong("id"), rs.getString("name"))))
                .containsExactlyElementsOf(readFile(CsvDataImportCallback.PARTIES_CSV, PartyCsvReader::read));
    }

    @Test
    void representativesAreImported() throws Exception {
        assertThat(jdbc.query("SELECT id, name FROM representative" + IMPORTED,
                (rs, i) -> new RepresentativeRow(rs.getLong("id"), rs.getString("name"))))
                .containsExactlyElementsOf(readFile(CsvDataImportCallback.REPRESENTATIVES_CSV, RepresentativeCsvReader::read));
    }

    @Test
    void resolutionsAreImported() throws Exception {
        List<ResolutionRow> expected = readFile(CsvDataImportCallback.RESOLUTIONS_CSV, ResolutionCsvReader::read);
        assertThat(jdbc.query("SELECT id, title, description, resolution_date FROM resolution" + IMPORTED,
                (rs, i) -> new ResolutionRow(rs.getLong("id"), rs.getString("title"), rs.getString("description"),
                        rs.getObject("resolution_date", LocalDate.class))))
                .containsExactlyElementsOf(expected);
        assertThat(expected).anyMatch(r -> r.description() == null);
    }

    @Test
    void votesAreImported() throws Exception {
        List<Long> resolutionIds = jdbc.queryForList("SELECT id FROM resolution", Long.class);
        List<Long> representativeIds = jdbc.queryForList("SELECT id FROM representative", Long.class);
        List<VoteRow> expected = readFile(CsvDataImportCallback.VOTES_CSV, (reader, source) ->
                VoteCsvReader.read(reader, source, new HashSet<>(resolutionIds), new HashSet<>(representativeIds)));

        assertThat(jdbc.query("SELECT id, resolution_id, representative_id, vote_value FROM vote" + IMPORTED,
                (rs, i) -> new VoteRow(rs.getLong("id"), rs.getLong("resolution_id"), rs.getLong("representative_id"),
                        VoteValue.valueOf(rs.getString("vote_value")))))
                .containsExactlyElementsOf(expected);
    }

    @Test
    void partyMembershipsAreImported() throws Exception {
        List<Long> representativeIds = jdbc.queryForList("SELECT id FROM representative", Long.class);
        List<Long> partyIds = jdbc.queryForList("SELECT id FROM party", Long.class);
        List<PartyMembershipRow> expected = readFile(CsvDataImportCallback.PARTY_MEMBERSHIPS_CSV, (reader, source) ->
                PartyMembershipCsvReader.read(reader, source, new HashSet<>(representativeIds), new HashSet<>(partyIds)));

        assertThat(jdbc.query("SELECT id, representative_id, party_id, start_date, end_date FROM party_membership" + IMPORTED,
                (rs, i) -> new PartyMembershipRow(rs.getLong("id"), rs.getLong("representative_id"), rs.getLong("party_id"),
                        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class))))
                .containsExactlyElementsOf(expected);
        assertThat(expected).anyMatch(m -> m.endDate() == null).anyMatch(m -> m.endDate() != null);
    }

    @Test
    @Transactional
    void importedMembershipsAreReadableThroughEntities() {
        // representatives.csv / party_memberships.csv: representative 1 moved from party 1 to party 2 on 2025-06-30.
        Representative representative = entityManager.find(Representative.class, 1L);
        assertThat(representative.currentParty()).map(Party::getId).hasValue(2L);
        assertThat(representative.partyOn(LocalDate.of(2024, 1, 1))).map(Party::getId).hasValue(1L);
        assertThat(entityManager.find(Representative.class, 8L).currentParty()).isEmpty();
    }
}
