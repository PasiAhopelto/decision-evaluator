-- Test fixture loaded with SQL. All ids start at 101 to stay clear of the data imported
-- from data/*.csv at startup.
INSERT INTO party (id, name) VALUES (101, 'First Party'), (102, 'Second Party');

INSERT INTO representative (id, name) VALUES (101, 'Alice'), (102, 'Bob'), (103, 'Carol');

-- Alice switched from First to Second Party on 2025-06-30; Bob is in First Party; Carol in none.
INSERT INTO party_membership (id, representative_id, party_id, start_date, end_date) VALUES
    (101, 101, 101, DATE '2025-01-01', DATE '2025-06-30'),
    (102, 101, 102, DATE '2025-07-01', NULL),
    (103, 102, 101, DATE '2024-01-01', NULL);

INSERT INTO resolution (id, title, description, resolution_date) VALUES
    (101, 'Budget 2026', 'Approve the budget', DATE '2026-01-15');

INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES
    (101, 101, 101, 'YES'),
    (102, 101, 102, 'NO'),
    (103, 101, 103, 'ABSTAIN');
