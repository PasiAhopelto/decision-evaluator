package com.example.decisionevaluator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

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
        // Ids well above the imported data (data/*.csv), which is loaded at startup.
        partyId = 1001;
        representativeId = 1001;
        resolutionId = 1001;
        jdbc.update("INSERT INTO party (id, name) VALUES (?, 'Test Party')", partyId);
        jdbc.update("INSERT INTO representative (id, name) VALUES (?, 'Test Representative')", representativeId);
        jdbc.update("INSERT INTO resolution (id, title, description, resolution_date) "
                + "VALUES (?, 'Test Resolution', 'Description', DATE '2026-01-15')", resolutionId);
    }

    @Test
    void membershipCanBeJoinedAndResigned() {
        jdbc.update("INSERT INTO party_membership (id, representative_id, party_id, start_date) VALUES (1001, ?, ?, DATE '2025-01-01')",
                representativeId, partyId);
        jdbc.update("UPDATE party_membership SET end_date = DATE '2025-12-31' WHERE representative_id = ?",
                representativeId);
        assertThat(jdbc.queryForObject(
                "SELECT end_date FROM party_membership WHERE id = 1001", LocalDate.class))
                .isEqualTo(LocalDate.of(2025, 12, 31));
    }

    @Test
    void membershipCannotEndBeforeItStarts() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO party_membership (id, representative_id, party_id, start_date, end_date) "
                        + "VALUES (1002, ?, ?, DATE '2025-06-01', DATE '2025-05-31')",
                representativeId, partyId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void representativeHasOnlyOneVotePerResolution() {
        jdbc.update("INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES (1001, ?, ?, 'YES')",
                resolutionId, representativeId);
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES (1002, ?, ?, 'NO')",
                resolutionId, representativeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void voteValueMustBeYesNoOrAbstain() {
        jdbc.update("INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES (1003, ?, ?, 'ABSTAIN')",
                resolutionId, representativeId);
        jdbc.update("DELETE FROM vote");
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES (1004, ?, ?, 'MAYBE')",
                resolutionId, representativeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void voteMustReferenceExistingResolutionAndRepresentative() {
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES (1005, ?, ?, 'YES')",
                -1L, representativeId))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void partyNamesAreUnique() {
        assertThatThrownBy(() -> jdbc.update("INSERT INTO party (id, name) VALUES (1002, 'Test Party')"))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
