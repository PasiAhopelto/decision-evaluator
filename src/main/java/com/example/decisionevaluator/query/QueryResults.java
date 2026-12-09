package com.example.decisionevaluator.query;

import java.time.LocalDate;
import java.util.List;

/** Results of the queries in {@link VotingQueryService}, as shown by the htmx UI. */
public final class QueryResults {

    private QueryResults() {
    }

    /** A resolution as listed to the user. {@code name} is the resolution's title. */
    public record ResolutionSummary(long id, String name, String description, LocalDate date) {
    }

    /**
     * A party's overall score and vote counts over all resolutions in the preference, plus the same per
     * resolution (ordered by resolution date) so the user can see how the party actually voted.
     * {@code score} is 0 when the party had no members to compare on those resolutions.
     */
    public record PartyScore(long partyId, String partyName, double score, int yes, int no, int abstain, int absent,
            List<ResolutionScore> resolutions) {
    }

    /** How a party's members voted on one resolution. {@code resolutionName} is the resolution's title. */
    public record ResolutionScore(long resolutionId, String resolutionName, long partyId, double score, int yes,
            int no, int abstain, int absent) {
    }
}
