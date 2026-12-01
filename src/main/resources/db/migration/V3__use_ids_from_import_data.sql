-- All rows are loaded at startup from CSV files that carry their own stable ids
-- (see doc/data-import.txt), so the database no longer generates ids.
-- Same syntax works on H2 and PostgreSQL.
ALTER TABLE party            ALTER COLUMN id DROP IDENTITY;
ALTER TABLE representative   ALTER COLUMN id DROP IDENTITY;
ALTER TABLE party_membership ALTER COLUMN id DROP IDENTITY;
ALTER TABLE resolution       ALTER COLUMN id DROP IDENTITY;
ALTER TABLE vote             ALTER COLUMN id DROP IDENTITY;
