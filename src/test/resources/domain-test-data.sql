-- Test fixture loaded with SQL. All ids start at 101 to stay clear of the data imported
-- from data/*.csv at startup.
INSERT INTO party (id, name) VALUES (101, 'First Party'), (102, 'Second Party'), (103, 'Third Party');

INSERT INTO resolution (id, description, keywords, resolution_date) VALUES
    (101, 'Approve the budget for 2026', 'budget for 2026', DATE '2026-01-15');

-- Third Party has no recorded counts on the resolution.
INSERT INTO party_vote (id, resolution_id, party_id, yes_votes, no_votes, abstain_votes, absent_votes) VALUES
    (101, 101, 101, 12, 3, 1, 0),
    (102, 101, 102, 2, 9, 0, 1);
