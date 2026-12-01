package com.example.decisionevaluator.dataimport;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.decisionevaluator.dataimport.PartyCsvReader.PartyRow;

/** The real data/parties.csv is valid and is in the database once the application has started. */
@SpringBootTest
class CsvDataImportTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void partiesCsvIsImportedAtStartup() throws Exception {
        List<PartyRow> expected;
        try (var reader = new InputStreamReader(
                getClass().getClassLoader().getResourceAsStream(CsvDataImportCallback.PARTIES_CSV), StandardCharsets.UTF_8)) {
            expected = PartyCsvReader.read(reader, CsvDataImportCallback.PARTIES_CSV);
        }

        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id, name FROM party WHERE id < 1000 ORDER BY id");
        assertThat(rows).extracting(r -> new PartyRow(((Number) r.get("ID")).longValue(), (String) r.get("NAME")))
                .containsExactlyElementsOf(expected);
        assertThat(expected).extracting(PartyRow::name).contains("Workers, Farmers and Families");
    }
}
