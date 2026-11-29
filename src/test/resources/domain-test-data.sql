-- Test fixture loaded with SQL, the same way real data is loaded at startup.
INSERT INTO party (id, name) VALUES (1, 'First Party'), (2, 'Second Party');

INSERT INTO representative (id, name) VALUES (1, 'Alice'), (2, 'Bob'), (3, 'Carol');

-- Alice switched from First to Second Party on 2025-06-30; Bob is in First Party; Carol in none.
INSERT INTO party_membership (id, representative_id, party_id, start_date, end_date) VALUES
    (1, 1, 1, DATE '2025-01-01', DATE '2025-06-30'),
    (2, 1, 2, DATE '2025-07-01', NULL),
    (3, 2, 1, DATE '2024-01-01', NULL);

INSERT INTO resolution (id, title, description, resolution_date) VALUES
    (1, 'Budget 2026', 'Approve the budget', DATE '2026-01-15');

INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES
    (1, 1, 1, 'YES'),
    (2, 1, 2, 'NO'),
    (3, 1, 3, 'ABSTAIN');
