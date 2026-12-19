package com.virginholidays.backend.test.repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.is;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;

/**
 * Checks the flights CSV that the application ships with, so a bad data file fails the build.
 *
 * @author Suraj Bhan Gaur
 */
class FlightsCsvFileTest {

    // flights.csv has 11 columns: time, destination, IATA, flight no, then Sun to Sat
    private static final int COLUMN_COUNT = 11;
    private static final int FIRST_DAY_COLUMN = 4;

    @Test
    void everyRowOfTheShippedCsvIsValid() throws IOException {
        // the file the app loads by default, taken from application.properties
        String csvLocation = PropertiesLoaderUtils.loadAllProperties("application.properties")
                .getProperty("backend-test.data-source.csv-location");

        List<String> lines;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ClassPathResource(csvLocation).getInputStream(), StandardCharsets.UTF_8))) {
            lines = reader.lines().toList();
        }

        List<String> problems = new ArrayList<>();

        if (lines.size() < 2) {
            problems.add("expected a header row followed by at least one flight");
        }

        // index 0 is the header; line numbers are 1-based, as in an editor
        for (int index = 1; index < lines.size(); index++) {
            checkRow(index + 1, lines.get(index), problems);
        }

        assertThat(csvLocation + " has invalid rows", problems, is(empty()));
    }

    private void checkRow(int lineNumber, String line, List<String> problems) {
        String where = "line " + lineNumber + ": ";

        // -1 keeps trailing empty cells, so a row ending in ",,," still has 11 columns
        String[] cells = line.split(",", -1);

        if (cells.length != COLUMN_COUNT) {
            problems.add(where + "expected " + COLUMN_COUNT + " columns but found " + cells.length + " in '" + line + "'");
            return;
        }

        try {
            LocalTime.parse(cells[0]);
        } catch (DateTimeParseException exception) {
            problems.add(where + "departure time '" + cells[0] + "' is not HH:mm");
        }

        if (cells[1].isBlank()) {
            problems.add(where + "destination is blank");
        }

        if (!cells[2].matches("[A-Z]{3}")) {
            problems.add(where + "airport code '" + cells[2] + "' is not three capital letters");
        }

        if (cells[3].isBlank()) {
            problems.add(where + "flight number is blank");
        }

        int operatingDays = 0;
        for (int column = FIRST_DAY_COLUMN; column < COLUMN_COUNT; column++) {
            if ("x".equals(cells[column])) {
                operatingDays++;
            } else if (!cells[column].isBlank()) {
                DayOfWeek day = DayOfWeek.SUNDAY.plus(column - FIRST_DAY_COLUMN);
                problems.add(where + day + " column has '" + cells[column] + "', expected x or blank");
            }
        }

        if (operatingDays == 0) {
            problems.add(where + "flight operates on no day");
        }
    }
}
