package com.example.decisionevaluator.domain;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/** Read-only: data is loaded into the database at startup, never written through JPA. */
@Entity
@Immutable
@Table(name = "representative")
public class Representative {

    @Id
    private Long id;

    private String name;

    /** All memberships, past and current, oldest first. */
    @OneToMany(mappedBy = "representative")
    @OrderBy("startDate")
    private List<PartyMembership> memberships;

    protected Representative() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<PartyMembership> getMemberships() {
        return Collections.unmodifiableList(memberships);
    }

    /** The membership with no end date, if any. */
    public Optional<PartyMembership> currentMembership() {
        return memberships.stream().filter(PartyMembership::isCurrent).findFirst();
    }

    public Optional<Party> currentParty() {
        return currentMembership().map(PartyMembership::getParty);
    }

    /** The party the representative belonged to on {@code date}, if any. */
    public Optional<Party> partyOn(LocalDate date) {
        return memberships.stream().filter(m -> m.isActiveOn(date)).map(PartyMembership::getParty).findFirst();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Representative other && getId() != null && getId().equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return Representative.class.hashCode();
    }

    @Override
    public String toString() {
        return "Representative[id=" + id + ", name=" + name + "]";
    }
}
