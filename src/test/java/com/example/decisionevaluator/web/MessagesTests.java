package com.example.decisionevaluator.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** Every UI text exists in Finnish, English and Swedish, and every key the templates use exists. */
class MessagesTests {

    private static Properties load(String name) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = MessagesTests.class.getResourceAsStream("/" + name)) {
            assertThat(in).as(name).isNotNull();
            properties.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        return properties;
    }

    @Test
    void allLanguagesHaveTheSameKeys() throws IOException {
        Set<String> finnish = load("messages.properties").stringPropertyNames();
        assertThat(load("messages_en.properties").stringPropertyNames()).as("English").isEqualTo(finnish);
        assertThat(load("messages_sv.properties").stringPropertyNames()).as("Swedish").isEqualTo(finnish);
    }

    @Test
    void everyKeyUsedInTemplatesExists() throws IOException {
        Pattern messageExpression = Pattern.compile("#\\{([a-zA-Z0-9.]+)");
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/resources/templates"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".html")).toList()) {
                Matcher matcher = messageExpression.matcher(Files.readString(file));
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
        }
        assertThat(used).isNotEmpty();
        assertThat(load("messages.properties").stringPropertyNames()).containsAll(used);
    }
}
