package com.example.decisionevaluator.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

@Entity
@Table(name = "party")
public class Party {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    /** All memberships, past and current. Managed through {@link Representative#joinParty}. */
    @OneToMany(mappedBy = "party")
    private List<PartyMembership> memberships = new ArrayList<>();

    protected Party() {
    }

    public Party(String name) {
        this.name = Objects.requireNonNull(name, "name");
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

    public List<PartyMembership> getMemberships() {
        return Collections.unmodifiableList(memberships);
    }

    void addMembership(PartyMembership membership) {
        memberships.add(membership);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Party other && id != null && id.equals(other.id));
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
