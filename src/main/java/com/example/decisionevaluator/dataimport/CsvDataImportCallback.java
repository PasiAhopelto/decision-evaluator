package com.example.decisionevaluator.dataimport;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Component;

import com.example.decisionevaluator.dataimport.PartyCsvReader.PartyRow;

import lombok.extern.slf4j.Slf4j;

/**
 * Loads the CSV files in {@code classpath:data/} into the database right after Flyway has created the
 * schema. Spring Boot registers this bean with Flyway, and JPA starts only after Flyway, so the data is
 * in place before the application serves anything. Any problem with a file stops startup.
 *
 * <p>Writes go through a {@link JdbcTemplate} bound to Flyway's own connection, so the import runs in
 * the same transaction as the migration callback.
 *
 * <p>A table that already contains rows is left untouched, so the import also behaves safely on a
 * persistent database. With the in-memory H2 database the tables are always empty at startup.
 */
@Slf4j
@Component
public class CsvDataImportCallback implements Callback {

    static final String PARTIES_CSV = "data/parties.csv";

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
        try {
            importParties(jdbc);
        } catch (DataAccessException e) {
            throw new CsvImportException("Importing " + PARTIES_CSV + " failed: " + e.getMessage(), e);
        }
    }

    @Override
    public String getCallbackName() {
        return "csv-data-import";
    }

    private void importParties(JdbcTemplate jdbc) {
        if (hasRows(jdbc, "party")) {
            log.info("Table party already has rows, skipping import of {}", PARTIES_CSV);
            return;
        }
        List<PartyRow> parties;
        try (Reader reader = open(PARTIES_CSV)) {
            parties = PartyCsvReader.read(reader, PARTIES_CSV);
        } catch (IOException e) {
            throw new CsvImportException(PARTIES_CSV + ": could not be read: " + e.getMessage(), e);
        }
        jdbc.batchUpdate("INSERT INTO party (id, name) VALUES (?, ?)", parties, parties.size(),
                (statement, party) -> {
                    statement.setLong(1, party.id());
                    statement.setString(2, party.name());
                });
        log.info("Imported {} parties from {}", parties.size(), PARTIES_CSV);
    }

    private static boolean hasRows(JdbcTemplate jdbc, String table) {
        return !jdbc.queryForList("SELECT 1 FROM " + table + " FETCH FIRST 1 ROWS ONLY").isEmpty();
    }

    private static Reader open(String resource) {
        InputStream in = CsvDataImportCallback.class.getClassLoader().getResourceAsStream(resource);
        if (in == null) {
            throw new CsvImportException(resource + " not found on the classpath");
        }
        return new InputStreamReader(in, StandardCharsets.UTF_8);
    }
}
