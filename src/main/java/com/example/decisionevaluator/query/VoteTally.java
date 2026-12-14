package com.example.decisionevaluator.query;

import com.example.decisionevaluator.domain.PartyVote;
import com.example.decisionevaluator.domain.VoteValue;

/** Adds up a party's vote counts and how many of those votes match the user's preference. */
final class VoteTally {

    int yes;
    int no;
    int abstain;
    int absent;
    int matches;

    /** Adds one party's counts on one resolution; the votes equal to {@code preference} match. */
    void add(PartyVote votes, VoteValue preference) {
        yes += votes.getYes();
        no += votes.getNo();
        abstain += votes.getAbstain();
        absent += votes.getAbsent();
        matches += preference == VoteValue.YES ? votes.getYes() : votes.getNo();
    }

    void addAll(VoteTally other) {
        yes += other.yes;
        no += other.no;
        abstain += other.abstain;
        absent += other.absent;
        matches += other.matches;
    }

    int total() {
        return yes + no + abstain + absent;
    }

    /**
     * Share of counted votes that match, between 0 and 1. ABSTAIN and ABSENT never match but are
     * counted. 0 when there were no votes to compare: for the user, a party that gave no votes gives no
     * support, the same as a party whose votes were all ABSENT.
     */
    double score() {
        return total() == 0 ? 0.0 : (double) matches / total();
    }
}
