package com.example.decisionevaluator.query;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.example.decisionevaluator.domain.VoteValue;
import com.example.decisionevaluator.query.QueryResults.PartyScore;
import com.example.decisionevaluator.query.QueryResults.ResolutionSummary;

/**
 * Runs the queries against the sample data imported from src/main/resources/data. Expected scores are
 * worked out by hand from those files; the comments show the relevant rows.
 */
@SpringBootTest
class VotingQueryServiceTests {

    @Autowired
    private VotingQueryService queries;

    private static Map<Long, VoteValue> preference(Object... idsAndValues) {
        Map<Long, VoteValue> preference = new LinkedHashMap<>();
        for (int i = 0; i < idsAndValues.length; i += 2) {
            preference.put(((Number) idsAndValues[i]).longValue(), (VoteValue) idsAndValues[i + 1]);
        }
        return preference;
    }

    @Test
    void listsResolutionsByDate() {
        List<ResolutionSummary> resolutions = queries.listResolutions();

        assertThat(resolutions).extracting(ResolutionSummary::id).containsExactly(1L, 2L, 3L);
        assertThat(resolutions.get(0).name()).isEqualTo("Municipal budget 2026");
        assertThat(resolutions.get(0).description()).contains("school renovation");
        assertThat(resolutions.get(0).date()).isEqualTo(LocalDate.of(2026, 1, 15));
        assertThat(resolutions.get(2).description()).isNull();
    }

    /*
     * Resolution 1 (2026-01-15), members on that date and their votes:
     * party 1: rep 2 YES | party 2: rep 1 YES (joined 2025-06-30), rep 5 ABSTAIN | party 3: rep 3 NO
     * (rep 7 left 2025-12-31) | party 4: nobody (rep 4 left 2024-03-15) | party 5: rep 4 YES | party 6: rep 6 NO
     */
    @Test
    void scoresPartiesForOneResolution() {
        List<PartyScore> scores = queries.scoreParties(preference(1, VoteValue.YES));

        assertThat(scores).extracting(PartyScore::partyId).containsExactly(1L, 5L, 2L, 3L, 4L, 6L);
        assertThat(scores).extracting(PartyScore::score).containsExactly(1.0, 1.0, 0.5, 0.0, 0.0, 0.0);
        PartyScore greenHorizon = scores.get(2);
        assertThat(greenHorizon.partyName()).isEqualTo("Green Horizon");
        assertThat(greenHorizon.resolutions().get(0).yes()).isEqualTo(1);
        assertThat(greenHorizon.resolutions().get(0).abstain()).isEqualTo(1);
    }

    /** Party 4 has no members on resolution 1's date: score 0, ordered among the other zero scores by id. */
    @Test
    void partyWithoutMembersScoresZero() {
        PartyScore party4 = queries.scoreParties(preference(1, VoteValue.YES)).get(4);

        assertThat(party4.partyId()).isEqualTo(4);
        assertThat(party4.score()).isZero();
        var votes = party4.resolutions().get(0);
        assertThat(votes.yes() + votes.no() + votes.abstain() + votes.absent()).isZero();
        assertThat(votes.score()).isZero();
    }

    /*
     * Adds resolution 2 (2026-02-03) with preference NO. Rep 6 (party 6) has no vote on it: ABSENT.
     * Party 1: rep 2 voted YES on resolution 2, so 1 match of 2.
     */
    @Test
    void scoresPartiesOverSeveralResolutionsCountingAbsentVotes() {
        List<PartyScore> scores = queries.scoreParties(preference(1, VoteValue.YES, 2, VoteValue.NO));

        assertThat(scores).extracting(PartyScore::partyId).containsExactly(5L, 1L, 2L, 3L, 4L, 6L);
        PartyScore party1 = scores.get(1);
        assertThat(party1.score()).isEqualTo(0.5);
        assertThat(party1.resolutions()).extracting(r -> r.resolutionId()).containsExactly(1L, 2L);
        assertThat(party1.resolutions()).extracting(r -> r.resolutionName())
                .containsExactly("Municipal budget 2026", "Extend tram line 4");
        assertThat(party1.resolutions()).extracting(r -> r.score()).containsExactly(1.0, 0.0);
        PartyScore party6 = scores.get(5);
        assertThat(party6.partyId()).isEqualTo(6);
        assertThat(party6.score()).isZero();
        assertThat(party6.resolutions().get(0).no()).isEqualTo(1);
        assertThat(party6.resolutions().get(1).absent()).isEqualTo(1);
    }

    /** Per-resolution results follow the resolutions' date order, not the order of the preference. */
    @Test
    void perResolutionVotesAreInDateOrder() {
        List<PartyScore> scores = queries.scoreParties(preference(3, VoteValue.YES, 1, VoteValue.NO));

        assertThat(scores.get(0).resolutions()).extracting(r -> r.resolutionId()).containsExactly(1L, 3L);
    }
}
