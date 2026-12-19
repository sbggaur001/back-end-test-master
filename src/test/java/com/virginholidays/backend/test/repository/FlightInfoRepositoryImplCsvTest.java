package com.virginholidays.backend.test.repository;

import com.virginholidays.backend.test.api.Flight;
import com.virginholidays.backend.test.configuration.DataSourceConfiguration;
import java.io.FileNotFoundException;
import java.io.UncheckedIOException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.instanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

/**
 * The FlightInfoRepositoryImpl tests against small CSV files in src/test/resources/csv
 *
 * @author Suraj Bhan Gaur
 */
class FlightInfoRepositoryImplCsvTest {

    private FlightInfoRepositoryImpl repositoryFor(String csvLocation) {
        DataSourceConfiguration configuration = new DataSourceConfiguration();
        configuration.setCsvLocation(csvLocation);
        return new FlightInfoRepositoryImpl(new DefaultResourceLoader(), configuration);
    }

    private List<Flight> load(String csvLocation) throws Exception {
        return repositoryFor(csvLocation).findAll().toCompletableFuture().get().orElseThrow();
    }

    @Test
    void loadsFlightsFromADifferentCsvFile() throws Exception {
        // alternative-flights.csv: Paris 08:30 (Sun, Sat) and Rome 07:15 (Mon); the expected values come from that file

        List<Flight> flights = load("csv/alternative-flights.csv");

        assertThat(flights.size(), equalTo(2));

        assertThat(flights.get(0).departureTime(), equalTo(LocalTime.of(8, 30)));
        assertThat(flights.get(0).destination(), equalTo("Paris"));
        assertThat(flights.get(0).iata(), equalTo("CDG"));
        assertThat(flights.get(0).flightNo(), equalTo("VS100"));
        assertThat(flights.get(0).days(), equalTo(List.of(DayOfWeek.SUNDAY, DayOfWeek.SATURDAY)));

        assertThat(flights.get(1).destination(), equalTo("Rome"));
        assertThat(flights.get(1).days(), equalTo(List.of(DayOfWeek.MONDAY)));
    }

    @Test
    void mapsEachDayColumnToTheCorrectWeekday() throws Exception {
        // one-flight-per-day.csv: one flight per day column, Sun to Sat, so flight number i must map to weekday i

        List<Flight> flights = load("csv/one-flight-per-day.csv");

        assertThat(flights.size(), equalTo(7));

        List<DayOfWeek> expectedDays = List.of(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY);

        for (int i = 0; i < expectedDays.size(); i++) {
            assertThat(flights.get(i).days(), equalTo(List.of(expectedDays.get(i))));
        }
    }

    @Test
    void throwsUncheckedIOExceptionWhenTheCsvFileIsMissing() {
        // csv/does-not-exist.csv is deliberately not on the classpath

        FlightInfoRepositoryImpl repository = repositoryFor("csv/does-not-exist.csv");

        UncheckedIOException exception = assertThrows(UncheckedIOException.class, repository::findAll);

        assertThat(exception.getCause(), instanceOf(FileNotFoundException.class));
    }
}
