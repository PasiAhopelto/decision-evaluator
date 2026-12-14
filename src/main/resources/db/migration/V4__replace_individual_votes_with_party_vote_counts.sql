-- Representatives, their party memberships and their individual votes are replaced by the number
-- of YES, NO, ABSTAIN and ABSENT votes each party gave on each resolution (doc/data-model.txt).
-- Portable SQL: runs on H2 and PostgreSQL.

DROP TABLE vote;
DROP TABLE party_membership;
DROP TABLE representative;

CREATE TABLE party_vote (
    id             BIGINT  NOT NULL PRIMARY KEY,
    resolution_id  BIGINT  NOT NULL,
    party_id       BIGINT  NOT NULL,
    yes_votes      INTEGER NOT NULL,
    no_votes       INTEGER NOT NULL,
    abstain_votes  INTEGER NOT NULL,
    absent_votes   INTEGER NOT NULL,
    CONSTRAINT fk_party_vote_resolution FOREIGN KEY (resolution_id) REFERENCES resolution (id),
    CONSTRAINT fk_party_vote_party      FOREIGN KEY (party_id)      REFERENCES party (id),
    CONSTRAINT uq_party_vote_resolution_party UNIQUE (resolution_id, party_id),
    CONSTRAINT ck_party_vote_counts CHECK (yes_votes >= 0 AND no_votes >= 0 AND abstain_votes >= 0 AND absent_votes >= 0)
);

CREATE INDEX ix_party_vote_party ON party_vote (party_id);
