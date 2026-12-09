package com.example.decisionevaluator.query;

/** Counts member votes and how many of them match the user's preference. */
final class VoteTally {

    int yes;
    int no;
    int abstain;
    int absent;
    int matches;

    void add(MemberVote vote, boolean matchesPreference) {
        switch (vote) {
            case YES -> yes++;
            case NO -> no++;
            case ABSTAIN -> abstain++;
            case ABSENT -> absent++;
        }
        if (matchesPreference) {
            matches++;
        }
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
     * counted. 0 when there were no votes to compare: for the user, a party with no members gives
     * no support, the same as a party whose members were all absent.
     */
    double score() {
        return total() == 0 ? 0.0 : (double) matches / total();
    }
}
