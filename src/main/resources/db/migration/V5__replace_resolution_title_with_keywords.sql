-- Resolutions no longer have a separate title. The description is the only text, and its keywords
-- (a phrase that appears in the description, shown in bold) stand in for the title.
-- Runs before the startup import, so the table is empty here. Portable SQL: H2 and PostgreSQL.

ALTER TABLE resolution DROP COLUMN title;
ALTER TABLE resolution ADD COLUMN keywords VARCHAR(255) NOT NULL;
ALTER TABLE resolution ALTER COLUMN description SET NOT NULL;
