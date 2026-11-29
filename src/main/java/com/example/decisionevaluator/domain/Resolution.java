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
import jakarta.persistence.Table;

@Entity
@Table(name = "resolution")
public class Resolution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(name = "resolution_date", nullable = false)
    private LocalDate date;

    @OneToMany(mappedBy = "resolution", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Vote> votes = new ArrayList<>();

    protected Resolution() {
    }

    public Resolution(String title, String description, LocalDate date) {
        this.title = Objects.requireNonNull(title, "title");
        this.description = description;
        this.date = Objects.requireNonNull(date, "date");
    }

    /**
     * Records {@code representative}'s vote on this resolution.
     *
     * @throws IllegalStateException if the representative has already voted on it
     */
    public Vote castVote(Representative representative, VoteValue value) {
        Objects.requireNonNull(representative, "representative");
        Objects.requireNonNull(value, "value");
        if (voteOf(representative).isPresent()) {
            throw new IllegalStateException(representative.getName() + " has already voted on " + title);
        }
        Vote vote = new Vote(this, representative, value);
        votes.add(vote);
        return vote;
    }

    public Optional<Vote> voteOf(Representative representative) {
        return votes.stream()
                .filter(v -> v.getRepresentative() == representative || v.getRepresentative().equals(representative))
                .findFirst();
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

    public void setTitle(String title) {
        this.title = Objects.requireNonNull(title, "title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = Objects.requireNonNull(date, "date");
    }

    public List<Vote> getVotes() {
        return Collections.unmodifiableList(votes);
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Resolution other && id != null && id.equals(other.id));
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
