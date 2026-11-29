package com.example.decisionevaluator.domain;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/**
 * A representative's membership in a party for a period of time. A {@code null} end date means the
 * membership is current. Read-only: data is loaded into the database at startup.
 */
@Entity
@Immutable
@Table(name = "party_membership")
public class PartyMembership {

    @Id
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "representative_id")
    private Representative representative;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "party_id")
    private Party party;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    protected PartyMembership() {
    }

    public boolean isCurrent() {
        return endDate == null;
    }

    /** Whether the membership was in effect on {@code date} (start and end dates inclusive). */
    public boolean isActiveOn(LocalDate date) {
        return !date.isBefore(startDate) && (endDate == null || !date.isAfter(endDate));
    }

    public Long getId() {
        return id;
    }

    public Representative getRepresentative() {
        return representative;
    }

    public Party getParty() {
        return party;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof PartyMembership other && getId() != null && getId().equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return PartyMembership.class.hashCode();
    }

    @Override
    public String toString() {
        return "PartyMembership[id=" + id + ", startDate=" + startDate + ", endDate=" + endDate + "]";
    }
}
