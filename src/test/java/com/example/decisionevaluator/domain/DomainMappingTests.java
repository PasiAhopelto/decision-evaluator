package com.example.decisionevaluator.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

/**
 * Persists and reloads the entities against the Flyway-created schema. The context itself only
 * starts if Hibernate's ddl-auto=validate finds the mappings consistent with the tables.
 */
@DataJpaTest
class DomainMappingTests {

    private static final LocalDate JAN_1 = LocalDate.of(2025, 1, 1);
    private static final LocalDate JUN_30 = LocalDate.of(2025, 6, 30);

    @Autowired
    private TestEntityManager em;

    @Test
    void membershipHistoryIsPersisted() {
        Party first = em.persist(new Party("First Party"));
        Party second = em.persist(new Party("Second Party"));
        Representative rep = new Representative("Alice");
        rep.joinParty(first, JAN_1);
        rep.resignFromParty(JUN_30);
        rep.joinParty(second, JUN_30);
        Long repId = em.persistAndGetId(rep, Long.class);
        em.flush();
        em.clear();

        Representative reloaded = em.find(Representative.class, repId);
        assertThat(reloaded.getMemberships()).hasSize(2);
        assertThat(reloaded.getMemberships().get(0).getParty().getName()).isEqualTo("First Party");
        assertThat(reloaded.getMemberships().get(0).getEndDate()).isEqualTo(JUN_30);
        assertThat(reloaded.currentParty()).map(Party::getName).hasValue("Second Party");

        Party reloadedFirst = em.find(Party.class, first.getId());
        assertThat(reloadedFirst.getMemberships()).extracting(m -> m.getRepresentative().getName())
                .containsExactly("Alice");
        assertThat(reloadedFirst.getMemberships().get(0).isActiveOn(LocalDate.of(2025, 3, 1))).isTrue();
        assertThat(reloadedFirst.getMemberships().get(0).isActiveOn(LocalDate.of(2025, 7, 1))).isFalse();
    }

    @Test
    void cannotJoinSecondPartyWhileStillMember() {
        Representative rep = new Representative("Bob");
        rep.joinParty(new Party("A"), JAN_1);
        assertThatThrownBy(() -> rep.joinParty(new Party("B"), JUN_30))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already a member");
    }

    @Test
    void cannotJoinBeforePreviousMembershipEnded() {
        Representative rep = new Representative("Carol");
        rep.joinParty(new Party("A"), JAN_1);
        rep.resignFromParty(JUN_30);
        assertThatThrownBy(() -> rep.joinParty(new Party("B"), JUN_30.minusDays(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("overlaps");
    }

    @Test
    void cannotResignWithoutMembership() {
        assertThatThrownBy(() -> new Representative("Dave").resignFromParty(JAN_1))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotResignBeforeJoining() {
        Representative rep = new Representative("Erin");
        rep.joinParty(new Party("A"), JUN_30);
        assertThatThrownBy(() -> rep.resignFromParty(JAN_1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void votesArePersistedWithResolution() {
        Representative alice = em.persist(new Representative("Alice"));
        Representative bob = em.persist(new Representative("Bob"));
        Representative carol = em.persist(new Representative("Carol"));
        Resolution resolution = new Resolution("Budget 2026", "Approve the budget", LocalDate.of(2026, 1, 15));
        resolution.castVote(alice, VoteValue.YES);
        resolution.castVote(bob, VoteValue.NO);
        resolution.castVote(carol, VoteValue.ABSTAIN);
        Long resolutionId = em.persistAndGetId(resolution, Long.class);
        em.flush();
        em.clear();

        Resolution reloaded = em.find(Resolution.class, resolutionId);
        assertThat(reloaded.getVotes()).hasSize(3);
        assertThat(reloaded.countVotes(VoteValue.YES)).isEqualTo(1);
        assertThat(reloaded.voteOf(em.find(Representative.class, bob.getId())))
                .map(Vote::getValue).hasValue(VoteValue.NO);

        Object stored = em.getEntityManager()
                .createNativeQuery("SELECT vote_value FROM vote WHERE representative_id = " + alice.getId())
                .getSingleResult();
        assertThat(stored).isEqualTo("YES");
    }

    @Test
    void representativeCanVoteOnlyOncePerResolution() {
        Representative alice = em.persist(new Representative("Alice"));
        Resolution resolution = new Resolution("Budget 2026", null, LocalDate.of(2026, 1, 15));
        resolution.castVote(alice, VoteValue.YES);
        assertThatThrownBy(() -> resolution.castVote(alice, VoteValue.NO))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already voted");
    }

    @Test
    void votesCannotBeChanged() {
        assertThat(Vote.class.getMethods()).noneMatch(m -> m.getName().startsWith("set"));

        Representative alice = em.persist(new Representative("Alice"));
        Resolution resolution = new Resolution("Budget 2026", null, LocalDate.of(2026, 1, 15));
        Vote vote = resolution.castVote(alice, VoteValue.YES);
        em.persist(resolution);
        em.flush();

        assertThatThrownBy(() -> em.getEntityManager()
                .createQuery("UPDATE Vote v SET v.value = :value WHERE v.id = :id")
                .setParameter("value", VoteValue.NO)
                .setParameter("id", vote.getId())
                .executeUpdate())
                .isInstanceOf(RuntimeException.class);
    }
}
