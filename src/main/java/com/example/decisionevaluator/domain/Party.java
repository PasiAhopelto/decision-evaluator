package com.example.decisionevaluator.domain;

import java.util.Collections;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import org.hibernate.annotations.Immutable;

/** Read-only: data is loaded into the database at startup, never written through JPA. */
@Entity
@Immutable
@Table(name = "party")
public class Party {

    @Id
    private Long id;

    private String name;

    /** All memberships, past and current, oldest first. */
    @OneToMany(mappedBy = "party")
    @OrderBy("startDate")
    private List<PartyMembership> memberships;

    protected Party() {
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

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Party other && getId() != null && getId().equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return Party.class.hashCode();
    }

    @Override
    public String toString() {
        return "Party[id=" + id + ", name=" + name + "]";
    }
}
