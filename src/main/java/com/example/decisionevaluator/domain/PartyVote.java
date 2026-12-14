package com.example.decisionevaluator.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * How many YES, NO, ABSTAIN and ABSENT votes one party gave on one resolution. Read-only: data is
 * loaded into the database at startup.
 */
@Entity
@Immutable
@Table(name = "party_vote")
public class PartyVote {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolution_id")
    private Resolution resolution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "party_id")
    private Party party;

    @Column(name = "yes_votes")
    private int yes;

    @Column(name = "no_votes")
    private int no;

    @Column(name = "abstain_votes")
    private int abstain;

    @Column(name = "absent_votes")
    private int absent;

    protected PartyVote() {
    }

    public Long getId() {
        return id;
    }

    public Resolution getResolution() {
        return resolution;
    }

    public Party getParty() {
        return party;
    }

    public int getYes() {
        return yes;
    }

    public int getNo() {
        return no;
    }

    public int getAbstain() {
        return abstain;
    }

    public int getAbsent() {
        return absent;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof PartyVote other && getId() != null && getId().equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return PartyVote.class.hashCode();
    }

    @Override
    public String toString() {
        return "PartyVote[id=" + id + ", yes=" + yes + ", no=" + no + ", abstain=" + abstain + ", absent=" + absent + "]";
    }
}
