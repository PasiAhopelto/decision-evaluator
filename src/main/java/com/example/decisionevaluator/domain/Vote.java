package com.example.decisionevaluator.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.Immutable;

/**
 * One representative's vote on one resolution. Created via {@link Resolution#castVote}.
 *
 * <p>Votes are final once cast: there are no setters, and the entity is {@link Immutable}, so
 * Hibernate never issues an UPDATE for it.
 */
@Entity
@Immutable
@Table(name = "vote", uniqueConstraints = @UniqueConstraint(
        name = "uq_vote_resolution_representative", columnNames = {"resolution_id", "representative_id"}))
public class Vote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resolution_id", nullable = false, updatable = false)
    private Resolution resolution;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "representative_id", nullable = false, updatable = false)
    private Representative representative;

    @Enumerated(EnumType.STRING)
    @Column(name = "vote_value", nullable = false, length = 10, updatable = false)
    private VoteValue value;

    protected Vote() {
    }

    Vote(Resolution resolution, Representative representative, VoteValue value) {
        this.resolution = resolution;
        this.representative = representative;
        this.value = value;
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
        return this == o || (o instanceof Vote other && id != null && id.equals(other.id));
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
