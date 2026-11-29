package com.example.decisionevaluator.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "representative")
public class Representative {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @OneToMany(mappedBy = "representative", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("startDate")
    private List<PartyMembership> memberships = new ArrayList<>();

    protected Representative() {
    }

    public Representative(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /**
     * Starts a membership in {@code party} on {@code startDate}.
     *
     * <p>Memberships must not overlap: the representative must not have a current membership, and
     * {@code startDate} must not be before the end date of any earlier membership. Joining on the
     * same day as resigning from another party is allowed.
     *
     * @throws IllegalStateException if the new membership would overlap an existing one
     */
    public PartyMembership joinParty(Party party, LocalDate startDate) {
        Objects.requireNonNull(party, "party");
        Objects.requireNonNull(startDate, "startDate");
        for (PartyMembership existing : memberships) {
            if (existing.isCurrent()) {
                throw new IllegalStateException(name + " is already a member of " + existing.getParty().getName());
            }
            if (startDate.isBefore(existing.getEndDate())) {
                throw new IllegalStateException(
                        "Membership starting " + startDate + " overlaps a membership that ended " + existing.getEndDate());
            }
        }
        PartyMembership membership = new PartyMembership(this, party, startDate);
        memberships.add(membership);
        party.addMembership(membership);
        return membership;
    }

    /**
     * Ends the current membership on {@code endDate}.
     *
     * @throws IllegalStateException if the representative is not currently a member of any party
     */
    public PartyMembership resignFromParty(LocalDate endDate) {
        PartyMembership current = currentMembership()
                .orElseThrow(() -> new IllegalStateException(name + " is not a member of any party"));
        current.end(endDate);
        return current;
    }

    public Optional<PartyMembership> currentMembership() {
        return memberships.stream().filter(PartyMembership::isCurrent).findFirst();
    }

    public Optional<Party> currentParty() {
        return currentMembership().map(PartyMembership::getParty);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    /** All memberships, past and current, oldest first. */
    public List<PartyMembership> getMemberships() {
        return Collections.unmodifiableList(memberships);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Representative other && id != null && id.equals(other.id));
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
