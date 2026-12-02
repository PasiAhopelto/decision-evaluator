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
    void membershipHistoryIsReadFromDatabase() {
        Representative alice = em.find(Representative.class, 101L);

        assertThat(alice.getMemberships()).extracting(m -> m.getParty().getName())
                .containsExactly("First Party", "Second Party");
        assertThat(alice.getMemberships().get(0).getEndDate()).isEqualTo(LocalDate.of(2025, 6, 30));
        assertThat(alice.currentParty()).map(Party::getName).hasValue("Second Party");
        assertThat(alice.partyOn(LocalDate.of(2025, 3, 1))).map(Party::getName).hasValue("First Party");
        assertThat(alice.partyOn(LocalDate.of(2024, 12, 31))).isEmpty();

        assertThat(em.find(Representative.class, 103L).currentParty()).isEmpty();
        assertThat(em.find(Party.class, 101L).getMemberships()).extracting(m -> m.getRepresentative().getName())
                .containsExactlyInAnyOrder("Alice", "Bob");
    }

    @Test
    void votesAreReadFromDatabase() {
        Resolution budget = em.find(Resolution.class, 101L);

        assertThat(budget.getTitle()).isEqualTo("Budget 2026");
        assertThat(budget.getDate()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(budget.getVotes()).hasSize(3);
        assertThat(budget.countVotes(VoteValue.YES)).isEqualTo(1);
        assertThat(budget.countVotes(VoteValue.ABSTAIN)).isEqualTo(1);
        assertThat(budget.voteOf(em.find(Representative.class, 102L))).map(Vote::getValue).hasValue(VoteValue.NO);
    }

    @Test
    void collectionsCannotBeModified() {
        Resolution budget = em.find(Resolution.class, 101L);
        assertThatThrownBy(() -> budget.getVotes().clear()).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void bulkUpdatesThroughJpaAreRejected() {
        assertThatThrownBy(() -> em.createQuery("UPDATE Vote v SET v.value = :value")
                .setParameter("value", VoteValue.NO).executeUpdate())
                .isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> em.createQuery("UPDATE Party p SET p.name = 'Renamed'").executeUpdate())
                .isInstanceOf(RuntimeException.class);
    }
}
