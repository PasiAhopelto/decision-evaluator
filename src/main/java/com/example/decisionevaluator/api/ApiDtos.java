package com.example.decisionevaluator.api;

import java.time.LocalDate;
import java.util.List;

/** JSON shapes of the REST interface described in doc/data-queries.txt. */
public final class ApiDtos {

    private ApiDtos() {
    }

    /** Element of GET /api/resolutions. {@code name} is the resolution's title. */
    public record ResolutionSummary(long id, String name, String description, LocalDate date) {
    }

    /**
     * Element of GET /api/parties/scores: a party's overall score and vote counts over all resolutions
     * in the preference, plus the same per resolution. {@code score} is {@code null} when the party had
     * no members to compare on those resolutions.
     */
    public record PartyScore(long partyId, String partyName, Double score, int yes, int no, int abstain, int absent,
            List<ResolutionScore> resolutions) {
    }

    public record ResolutionScore(long resolutionId, long partyId, Double score, int yes, int no, int abstain,
            int absent) {
    }

    /** GET /api/resolutions/{resolutionId}/parties/{partyId}. */
    public record PartyVoteDetails(ResolutionSummary resolution, PartyRef party, int yes, int no, int abstain,
            int absent, List<MemberVoteDetail> members) {
    }

    public record PartyRef(long id, String name) {
    }

    public record MemberVoteDetail(long representativeId, String name, MemberVote vote) {
    }
}
