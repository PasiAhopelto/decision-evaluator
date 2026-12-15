package com.example.decisionevaluator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Checks the constraints of the Flyway-created schema (V2, and V4 for party_vote). */
@SpringBootTest
@Transactional
class DataModelSchemaTests {

    private static final String INSERT_PARTY_VOTE = "INSERT INTO party_vote "
            + "(id, resolution_id, party_id, yes_votes, no_votes, abstain_votes, absent_votes) VALUES (?, ?, ?, ?, ?, ?, ?)";

    @Autowired
    private JdbcTemplate jdbc;

    private long partyId;
    private long resolutionId;

    @BeforeEach
    void insertBaseData() {
        // Ids well above the imported data (data/*.csv), which is loaded at startup.
        partyId = 1001;
        resolutionId = 1001;
        jdbc.update("INSERT INTO party (id, name) VALUES (?, 'Test Party')", partyId);
        jdbc.update("INSERT INTO resolution (id, description, keywords, resolution_date) "
                + "VALUES (?, 'Test resolution description', 'Test resolution', DATE '2026-01-15')", resolutionId);
    }

    @Test
    void partyVoteCountsAreStored() {
        jdbc.update(INSERT_PARTY_VOTE, 1001, resolutionId, partyId, 12, 3, 1, 2);

        assertThat(jdbc.queryForList(
                "SELECT yes_votes, no_votes, abstain_votes, absent_votes FROM party_vote WHERE id = 1001").get(0))
                .containsValues(12, 3, 1, 2);
    }

    @Test
    void partyHasOnlyOneSetOfCountsPerResolution() {
        jdbc.update(INSERT_PARTY_VOTE, 1001, resolutionId, partyId, 1, 0, 0, 0);
        assertThatThrownBy(() -> jdbc.update(INSERT_PARTY_VOTE, 1002, resolutionId, partyId, 0, 1, 0, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void countsCannotBeNegative() {
        assertThatThrownBy(() -> jdbc.update(INSERT_PARTY_VOTE, 1003, resolutionId, partyId, 1, -1, 0, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void partyVoteMustReferenceExistingResolutionAndParty() {
        assertThatThrownBy(() -> jdbc.update(INSERT_PARTY_VOTE, 1004, -1L, partyId, 1, 0, 0, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update(INSERT_PARTY_VOTE, 1005, resolutionId, -1L, 1, 0, 0, 0))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void representativesMembershipsAndIndividualVotesAreGone() {
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE UPPER(TABLE_NAME) "
                + "IN ('REPRESENTATIVE', 'PARTY_MEMBERSHIP', 'VOTE')", Integer.class)).isZero();
    }

    @Test
    void resolutionNeedsDescriptionAndKeywordsButNoTitle() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO resolution (id, description, keywords, resolution_date) "
                + "VALUES (1002, NULL, 'x', DATE '2026-01-15')"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO resolution (id, description, keywords, resolution_date) "
                + "VALUES (1003, 'x', NULL, DATE '2026-01-15')"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE UPPER(TABLE_NAME) = 'RESOLUTION' AND UPPER(COLUMN_NAME) = 'TITLE'", Integer.class)).isZero();
    }

    @Test
    void partyNamesAreUnique() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO party (id, name) VALUES (1002, 'Test Party')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
