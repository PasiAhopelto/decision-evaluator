package com.example.decisionevaluator.domain;

import java.time.LocalDate;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A representative's membership in a party for a period of time. A {@code null} end date means the
 * membership is current. Created via {@link Representative#joinParty} and ended via
 * {@link Representative#resignFromParty}.
 */
@Entity
@Table(name = "party_membership")
public class PartyMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "representative_id", nullable = false)
    private Representative representative;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "party_id", nullable = false)
    private Party party;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    protected PartyMembership() {
    }

    PartyMembership(Representative representative, Party party, LocalDate startDate) {
        this.representative = representative;
        this.party = party;
        this.startDate = startDate;
    }

    void end(LocalDate endDate) {
        Objects.requireNonNull(endDate, "endDate");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("End date " + endDate + " is before start date " + startDate);
        }
        this.endDate = endDate;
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
        return this == o || (o instanceof PartyMembership other && id != null && id.equals(other.id));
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
