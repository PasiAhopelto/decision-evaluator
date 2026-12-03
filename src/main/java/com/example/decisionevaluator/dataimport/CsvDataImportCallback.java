package com.example.decisionevaluator.dataimport;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiFunction;

import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ParameterizedPreparedStatementSetter;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/**
 * Loads the CSV files in {@code classpath:data/} into the database right after Flyway has created the
 * schema. Spring Boot registers this bean with Flyway, and JPA starts only after Flyway, so the data is
 * in place before the application serves anything. Any problem with a file stops startup.
 *
 * <p>Files are imported in dependency order (parties, representatives, resolutions, votes, then party memberships; votes
 * and memberships refer to rows imported before them). Writes go through a
 * {@link JdbcTemplate} bound to Flyway's own connection, so the import runs in the same transaction as
 * the migration callback.
 *
 * <p>A table that already contains rows is left untouched, so the import also behaves safely on a
 * persistent database. With the in-memory H2 database the tables are always empty at startup.
 */
@Slf4j
@Component
public class CsvDataImportCallback implements Callback {

    static final String PARTIES_CSV = "data/parties.csv";
    static final String REPRESENTATIVES_CSV = "data/representatives.csv";
    static final String RESOLUTIONS_CSV = "data/resolutions.csv";
    static final String VOTES_CSV = "data/votes.csv";
    static final String PARTY_MEMBERSHIPS_CSV = "data/party_memberships.csv";

    @Override
    public boolean supports(Event event, Context context) {
        return event == Event.AFTER_MIGRATE;
    }

    @Override
    public boolean canHandleInTransaction(Event event, Context context) {
        return true;
    }

    @Override
    public void handle(Event event, Context context) {
        // suppressClose = true: the connection belongs to Flyway, which closes it itself.
        JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(context.getConnection(), true));

        importTable(jdbc, "party", PARTIES_CSV, PartyCsvReader::read,
                "INSERT INTO party (id, name) VALUES (?, ?)",
                (ps, row) -> {
                    ps.setLong(1, row.id());
                    ps.setString(2, row.name());
                });

        importTable(jdbc, "representative", REPRESENTATIVES_CSV, RepresentativeCsvReader::read,
                "INSERT INTO representative (id, name) VALUES (?, ?)",
                (ps, row) -> {
                    ps.setLong(1, row.id());
                    ps.setString(2, row.name());
                });

        importTable(jdbc, "resolution", RESOLUTIONS_CSV, ResolutionCsvReader::read,
                "INSERT INTO resolution (id, title, description, resolution_date) VALUES (?, ?, ?, ?)",
                (ps, row) -> {
                    ps.setLong(1, row.id());
                    ps.setString(2, row.title());
                    ps.setString(3, row.description());
                    ps.setDate(4, Date.valueOf(row.date()));
                });

        Set<Long> resolutionIds = ids(jdbc, "resolution");
        Set<Long> representativeIds = ids(jdbc, "representative");
        importTable(jdbc, "vote", VOTES_CSV,
                (reader, source) -> VoteCsvReader.read(reader, source, resolutionIds, representativeIds),
                "INSERT INTO vote (id, resolution_id, representative_id, vote_value) VALUES (?, ?, ?, ?)",
                (ps, row) -> {
                    ps.setLong(1, row.id());
                    ps.setLong(2, row.resolutionId());
                    ps.setLong(3, row.representativeId());
                    ps.setString(4, row.value().name());
                });

        Set<Long> partyIds = ids(jdbc, "party");
        importTable(jdbc, "party_membership", PARTY_MEMBERSHIPS_CSV,
                (reader, source) -> PartyMembershipCsvReader.read(reader, source, representativeIds, partyIds),
                "INSERT INTO party_membership (id, representative_id, party_id, start_date, end_date) VALUES (?, ?, ?, ?, ?)",
                (ps, row) -> {
                    ps.setLong(1, row.id());
                    ps.setLong(2, row.representativeId());
                    ps.setLong(3, row.partyId());
                    ps.setDate(4, Date.valueOf(row.startDate()));
                    ps.setDate(5, row.endDate() == null ? null : Date.valueOf(row.endDate()));
                });
    }

    @Override
    public String getCallbackName() {
        return "csv-data-import";
    }

    private static <T> void importTable(JdbcTemplate jdbc, String table, String resource,
            BiFunction<Reader, String, List<T>> csvReader, String insertSql,
            ParameterizedPreparedStatementSetter<T> setter) {
        try {
            if (hasRows(jdbc, table)) {
                log.info("Table {} already has rows, skipping import of {}", table, resource);
                return;
            }
            List<T> rows;
            try (Reader reader = open(resource)) {
                rows = csvReader.apply(reader, resource);
            } catch (IOException e) {
                throw new CsvImportException(resource + ": could not be read: " + e.getMessage(), e);
            }
            jdbc.batchUpdate(insertSql, rows, Math.max(rows.size(), 1), setter);
            log.info("Imported {} rows into {} from {}", rows.size(), table, resource);
        } catch (DataAccessException e) {
            throw new CsvImportException("Importing " + resource + " failed: " + e.getMessage(), e);
        }
    }

    private static boolean hasRows(JdbcTemplate jdbc, String table) {
        return !jdbc.queryForList("SELECT 1 FROM " + table + " FETCH FIRST 1 ROWS ONLY").isEmpty();
    }

    private static Set<Long> ids(JdbcTemplate jdbc, String table) {
        return new HashSet<>(jdbc.queryForList("SELECT id FROM " + table, Long.class));
    }

    private static Reader open(String resource) {
        InputStream in = CsvDataImportCallback.class.getClassLoader().getResourceAsStream(resource);
        if (in == null) {
            throw new CsvImportException(resource + " not found on the classpath");
        }
        return new InputStreamReader(in, StandardCharsets.UTF_8);
    }
}
