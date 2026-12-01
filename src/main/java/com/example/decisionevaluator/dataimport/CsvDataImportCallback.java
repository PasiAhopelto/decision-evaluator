package com.example.decisionevaluator.dataimport;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import org.flywaydb.core.api.callback.Callback;
import org.flywaydb.core.api.callback.Context;
import org.flywaydb.core.api.callback.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.example.decisionevaluator.dataimport.PartyCsvReader.PartyRow;

/**
 * Loads the CSV files in {@code classpath:data/} into the database right after Flyway has created the
 * schema. Spring Boot registers this bean with Flyway, and JPA starts only after Flyway, so the data is
 * in place before the application serves anything. Any problem with a file stops startup.
 *
 * <p>A table that already contains rows is left untouched, so the import also behaves safely on a
 * persistent database. With the in-memory H2 database the tables are always empty at startup.
 */
@Component
public class CsvDataImportCallback implements Callback {

    static final String PARTIES_CSV = "data/parties.csv";

    private static final Logger log = LoggerFactory.getLogger(CsvDataImportCallback.class);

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
        try {
            importParties(context.getConnection());
        } catch (SQLException e) {
            throw new CsvImportException("Importing " + PARTIES_CSV + " failed: " + e.getMessage(), e);
        }
    }

    @Override
    public String getCallbackName() {
        return "csv-data-import";
    }

    private void importParties(Connection connection) throws SQLException {
        if (hasRows(connection, "party")) {
            log.info("Table party already has rows, skipping import of {}", PARTIES_CSV);
            return;
        }
        List<PartyRow> parties;
        try (Reader reader = open(PARTIES_CSV)) {
            parties = PartyCsvReader.read(reader, PARTIES_CSV);
        } catch (IOException e) {
            throw new CsvImportException(PARTIES_CSV + ": could not be read: " + e.getMessage(), e);
        }
        try (PreparedStatement insert = connection.prepareStatement("INSERT INTO party (id, name) VALUES (?, ?)")) {
            for (PartyRow party : parties) {
                insert.setLong(1, party.id());
                insert.setString(2, party.name());
                insert.addBatch();
            }
            insert.executeBatch();
        }
        log.info("Imported {} parties from {}", parties.size(), PARTIES_CSV);
    }

    private static boolean hasRows(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery("SELECT 1 FROM " + table + " FETCH FIRST 1 ROWS ONLY")) {
            return rs.next();
        }
    }

    private static Reader open(String resource) {
        InputStream in = CsvDataImportCallback.class.getClassLoader().getResourceAsStream(resource);
        if (in == null) {
            throw new CsvImportException(resource + " not found on the classpath");
        }
        return new InputStreamReader(in, StandardCharsets.UTF_8);
    }
}
