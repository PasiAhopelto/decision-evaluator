package com.example.decisionevaluator.query;

import java.time.LocalDate;
import java.util.List;

/** Results of the queries in {@link VotingQueryService}, as shown by the htmx UI. */
public final class QueryResults {

    private QueryResults() {
    }

    /**
     * A resolution as listed to the user: its description, with {@code keywords} (a phrase in the
     * description that stands in for a title) shown in bold.
     */
    public record ResolutionSummary(long id, String description, String keywords, LocalDate date) {

        /** The description before the first occurrence of the keywords. */
        public String beforeKeywords() {
            return description.substring(0, keywordsStart());
        }

        /** The description after the first occurrence of the keywords. */
        public String afterKeywords() {
            return description.substring(keywordsStart() + keywords.length());
        }

        private int keywordsStart() {
            // The import guarantees the keywords appear in the description.
            return description.indexOf(keywords);
        }
    }

    /**
     * A party's overall score over all resolutions in the preference, plus its members' votes per
     * resolution (ordered by resolution date) so the user can see how the party actually voted.
     * {@code score} is 0 when the party had no members to compare on those resolutions.
     */
    public record PartyScore(long partyId, String partyName, double score, List<ResolutionScore> resolutions) {
    }

    /** How a party voted on one resolution. {@code resolutionKeywords} name the resolution in short. */
    public record ResolutionScore(long resolutionId, String resolutionKeywords, long partyId, double score, int yes,
            int no, int abstain, int absent) {
    }
}
