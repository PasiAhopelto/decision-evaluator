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
import com.example.decisionevaluator.dataimport.ResolutionCsvReader.ResolutionRow;
import com.example.decisionevaluator.dataimport.PartyVoteCsvReader.PartyVoteRow;
import com.example.decisionevaluator.domain.Party;
import com.example.decisionevaluator.domain.PartyVote;
import com.example.decisionevaluator.domain.Resolution;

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
    void resolutionsAreImported() throws Exception {
        List<ResolutionRow> expected = readFile(CsvDataImportCallback.RESOLUTIONS_CSV, ResolutionCsvReader::read);
        assertThat(jdbc.query("SELECT id, description, keywords, resolution_date FROM resolution" + IMPORTED,
                (rs, i) -> new ResolutionRow(rs.getLong("id"), rs.getString("description"), rs.getString("keywords"),
                        rs.getObject("resolution_date", LocalDate.class))))
                .containsExactlyElementsOf(expected);
        assertThat(expected).allMatch(r -> r.description().contains(r.keywords()));
    }

    @Test
    void partyVotesAreImported() throws Exception {
        List<Long> resolutionIds = jdbc.queryForList("SELECT id FROM resolution", Long.class);
        List<Long> partyIds = jdbc.queryForList("SELECT id FROM party", Long.class);
        List<PartyVoteRow> expected = readFile(CsvDataImportCallback.PARTY_VOTES_CSV, (reader, source) ->
                PartyVoteCsvReader.read(reader, source, new HashSet<>(resolutionIds), new HashSet<>(partyIds)));

        assertThat(jdbc.query("SELECT id, resolution_id, party_id, yes_votes, no_votes, abstain_votes, absent_votes"
                + " FROM party_vote" + IMPORTED,
                (rs, i) -> new PartyVoteRow(rs.getLong("id"), rs.getLong("resolution_id"), rs.getLong("party_id"),
                        rs.getInt("yes_votes"), rs.getInt("no_votes"), rs.getInt("abstain_votes"), rs.getInt("absent_votes"))))
                .containsExactlyElementsOf(expected);
    }

    @Test
    @Transactional
    void importedPartyVotesAreReadableThroughEntities() {
        // party_votes.csv: Green Horizon (party 2) on resolution 1: 1 YES, 1 ABSTAIN.
        Resolution budget = entityManager.find(Resolution.class, 1L);
        PartyVote greenHorizon = budget.partyVoteOf(entityManager.find(Party.class, 2L)).orElseThrow();

        assertThat(new int[] {greenHorizon.getYes(), greenHorizon.getNo(), greenHorizon.getAbstain(), greenHorizon.getAbsent()})
                .containsExactly(1, 0, 1, 0);
    }
}
