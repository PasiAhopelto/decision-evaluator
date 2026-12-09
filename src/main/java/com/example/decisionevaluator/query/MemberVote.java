package com.example.decisionevaluator.query;

import java.util.Optional;

import com.example.decisionevaluator.domain.Vote;

/** How a party member voted on a resolution; ABSENT when the member has no vote on it. */
public enum MemberVote {
    YES,
    NO,
    ABSTAIN,
    ABSENT;

    static MemberVote of(Optional<Vote> vote) {
        return vote.map(v -> MemberVote.valueOf(v.getValue().name())).orElse(ABSENT);
    }
}
