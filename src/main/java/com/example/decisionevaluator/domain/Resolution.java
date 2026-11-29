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

    private String title;

    private String description;

    @Column(name = "resolution_date")
    private LocalDate date;

    @OneToMany(mappedBy = "resolution")
    private List<Vote> votes;

    protected Resolution() {
    }

    public Optional<Vote> voteOf(Representative representative) {
        return votes.stream().filter(v -> v.getRepresentative().equals(representative)).findFirst();
    }

    public long countVotes(VoteValue value) {
        return votes.stream().filter(v -> v.getValue() == value).count();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<Vote> getVotes() {
        return Collections.unmodifiableList(votes);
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
        return "Resolution[id=" + id + ", title=" + title + ", date=" + date + "]";
    }
}
