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

/** Checks the constraints of the Flyway-created schema (V2__create_data_model.sql). */
@SpringBootTest
@Transactional
class DataModelSchemaTests {

    @Autowired
    private JdbcTemplate jdbc;

    private long partyId;
    private long representativeId;
    private long resolutionId;

    @BeforeEach
    void insertBaseData() {
        jdbc.update("INSERT INTO party (name) VALUES ('Test Party')");
        partyId = jdbc.queryForObject("SELECT id FROM party WHERE name = 'Test Party'", Long.class);
        jdbc.update("INSERT INTO representative (name) VALUES ('Test Representative')");
        representativeId = jdbc.queryForObject(
                "SELECT id FROM representative WHERE name = 'Test Representative'", Long.class);
        jdbc.update("INSERT INTO resolution (title, description, resolution_date) "
                + "VALUES ('Test Resolution', 'Description', DATE '2026-01-15')");
        resolutionId = jdbc.queryForObject("SELECT id FROM resolution WHERE title = 'Test Resolution'", Long.class);
    }

    @Test
    void membershipCanBeJoinedAndResigned() {
        jdbc.update("INSERT INTO party_membership (representative_id, party_id, start_date) VALUES (?, ?, DATE '2025-01-01')",
                representativeId, partyId);
        jdbc.update("UPDATE party_membership SET end_date = DATE '2025-12-31' WHERE representative_id = ?",
                representativeId);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM party_membership WHERE end_date IS NOT NULL", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void membershipCannotEndBeforeItStarts() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO party_membership (representative_id, party_id, start_date, end_date) "
                        + "VALUES (?, ?, DATE '2025-06-01', DATE '2025-05-31')",
                representativeId, partyId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void representativeHasOnlyOneVotePerResolution() {
        jdbc.update("INSERT INTO vote (resolution_id, representative_id, vote_value) VALUES (?, ?, 'YES')",
                resolutionId, representativeId);
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO vote (resolution_id, representative_id, vote_value) VALUES (?, ?, 'NO')",
                resolutionId, representativeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void voteValueMustBeYesNoOrAbstain() {
        jdbc.update("INSERT INTO vote (resolution_id, representative_id, vote_value) VALUES (?, ?, 'ABSTAIN')",
                resolutionId, representativeId);
        jdbc.update("DELETE FROM vote");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO vote (resolution_id, representative_id, vote_value) VALUES (?, ?, 'MAYBE')",
                resolutionId, representativeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void voteMustReferenceExistingResolutionAndRepresentative() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO vote (resolution_id, representative_id, vote_value) VALUES (?, ?, 'YES')",
                -1L, representativeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void partyNamesAreUnique() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO party (name) VALUES ('Test Party')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
