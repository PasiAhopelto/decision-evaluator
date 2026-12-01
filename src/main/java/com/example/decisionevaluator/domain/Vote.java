package com.example.decisionevaluator.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/** One representative's vote on one resolution. Read-only: data is loaded into the database at startup. */
@Entity
@Immutable
@Table(name = "vote")
public class Vote {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolution_id")
    private Resolution resolution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "representative_id")
    private Representative representative;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote_value")
    private VoteValue value;

    protected Vote() {
    }

    public Long getId() {
        return id;
    }

    public Resolution getResolution() {
        return resolution;
    }

    public Representative getRepresentative() {
        return representative;
    }

    public VoteValue getValue() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Vote other && getId() != null && getId().equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return Vote.class.hashCode();
    }

    @Override
    public String toString() {
        return "Vote[id=" + id + ", value=" + value + "]";
    }
}
