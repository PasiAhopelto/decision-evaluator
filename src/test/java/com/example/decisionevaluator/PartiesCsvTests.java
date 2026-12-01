package com.example.decisionevaluator;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Checks that data/parties.csv follows the format in doc/data-import.txt and fits the party table. */
class PartiesCsvTests {

    @Test
    void partiesCsvMatchesFormatAndSchema() throws IOException {
        List<String> lines;
        try (InputStream in = getClass().getResourceAsStream("/data/parties.csv")) {
            assertThat(in).as("data/parties.csv on classpath").isNotNull();
            lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank()).toList();
        }

        assertThat(lines.get(0)).isEqualTo("id,name");
        List<List<String>> rows = lines.stream().skip(1).map(PartiesCsvTests::parseLine).toList();
        assertThat(rows).isNotEmpty().allSatisfy(row -> {
            assertThat(row).hasSize(2);
            assertThat(Long.parseLong(row.get(0))).isPositive();
            assertThat(row.get(1)).isNotBlank().hasSizeLessThanOrEqualTo(255);
        });
        assertThat(rows).extracting(r -> r.get(0)).doesNotHaveDuplicates();
        assertThat(rows).extracting(r -> r.get(1)).doesNotHaveDuplicates();
        assertThat(rows).extracting(r -> r.get(1)).contains("Workers, Farmers and Families");
    }

    /** Minimal RFC 4180 line parser: quoted fields may contain commas and doubled quotes. */
    private static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString());
        return fields;
    }
}
