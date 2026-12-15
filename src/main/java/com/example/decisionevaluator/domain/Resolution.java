package com.example.decisionevaluator.domain;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/** Read-only: data is loaded into the database at startup, never written through JPA. */
@Entity
@Immutable
@Table(name = "resolution")
public class Resolution {

    @Id
    private Long id;

    private String description;

    /** A phrase in the description that stands in for a title; shown in bold. */
    private String keywords;

    @Column(name = "resolution_date")
    private LocalDate date;

    /** Each party's vote counts on this resolution (at most one per party). */
    @OneToMany(mappedBy = "resolution")
    private List<PartyVote> partyVotes;

    protected Resolution() {
    }

    /** {@code party}'s vote counts on this resolution, if any were recorded. */
    public Optional<PartyVote> partyVoteOf(Party party) {
        return partyVotes.stream().filter(v -> v.getParty().equals(party)).findFirst();
    }

    public Long getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public String getKeywords() {
        return keywords;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<PartyVote> getPartyVotes() {
        return Collections.unmodifiableList(partyVotes);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Resolution other && getId() != null && getId().equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return Resolution.class.hashCode();
    }

    @Override
    public String toString() {
        return "Resolution[id=" + id + ", keywords=" + keywords + ", date=" + date + "]";
    }
}
