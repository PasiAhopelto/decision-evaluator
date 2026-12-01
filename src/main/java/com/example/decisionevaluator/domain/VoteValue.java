package com.example.decisionevaluator.domain;

/** Stored as its name in {@code vote.vote_value}; must match the ck_vote_value check constraint. */
public enum VoteValue {
    YES,
    NO,
    ABSTAIN
}
