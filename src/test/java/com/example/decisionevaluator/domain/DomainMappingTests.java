package com.example.decisionevaluator.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.jdbc.Sql;

/**
 * Reads SQL-loaded data through the entities. The context only starts if Hibernate's
 * ddl-auto=validate finds the mappings consistent with the Flyway-created tables.
 */
@DataJpaTest
@Sql("/domain-test-data.sql")
class DomainMappingTests {

    @Autowired
    private EntityManager em;

    @Test
    void partyVoteCountsAreReadFromDatabase() {
        Resolution budget = em.find(Resolution.class, 101L);

        assertThat(budget.getDescription()).isEqualTo("Approve the budget for 2026");
        assertThat(budget.getKeywords()).isEqualTo("budget for 2026");
        assertThat(budget.getDate()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(budget.getPartyVotes()).hasSize(2);

        PartyVote first = budget.partyVoteOf(em.find(Party.class, 101L)).orElseThrow();
        assertThat(first.getParty().getName()).isEqualTo("First Party");
        assertThat(first.getResolution()).isEqualTo(budget);
        assertThat(new int[] {first.getYes(), first.getNo(), first.getAbstain(), first.getAbsent()})
                .containsExactly(12, 3, 1, 0);
        assertThat(budget.partyVoteOf(em.find(Party.class, 102L))).map(PartyVote::getAbsent).hasValue(1);
    }

    @Test
    void partyWithoutRecordedCountsHasNoPartyVote() {
        assertThat(em.find(Resolution.class, 101L).partyVoteOf(em.find(Party.class, 103L))).isEmpty();
    }

    @Test
    void collectionsCannotBeModified() {
        Resolution budget = em.find(Resolution.class, 101L);
        assertThatThrownBy(() -> budget.getPartyVotes().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void bulkUpdatesThroughJpaAreRejected() {
        assertThatThrownBy(() -> em.createQuery("UPDATE PartyVote v SET v.yes = 0").executeUpdate())
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> em.createQuery("UPDATE Party p SET p.name = 'Renamed'").executeUpdate())
                .isInstanceOf(RuntimeException.class);
    }
}
