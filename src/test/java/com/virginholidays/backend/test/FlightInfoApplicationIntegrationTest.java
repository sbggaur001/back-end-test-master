package com.virginholidays.backend.test;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * End-to-end test: starts the application on a random port and calls it over HTTP, reading the real flights.csv
 *
 * @author Suraj Bhan Gaur
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class FlightInfoApplicationIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    private JsonNode getFlights(String date) {
        ResponseEntity<JsonNode> response = restTemplate.getForEntity("/{date}/results", JsonNode.class, date);
        assertThat(response.getStatusCode(), equalTo(HttpStatus.OK));
        return response.getBody();
    }

    // 4-10 January 2026 is Sunday to Saturday; the counts are the number of 'x' marks per day in flights.csv
    @ParameterizedTest(name = "{0} has {1} flights")
    @CsvSource({
            "2026-01-04, 9",
            "2026-01-05, 9",
            "2026-01-06, 8",
            "2026-01-07, 7",
            "2026-01-08, 7",
            "2026-01-09, 7",
            "2026-01-10, 6"})
    void returnsTheExpectedNumberOfFlightsForEachWeekday(String date, int expectedFlightCount) {

        assertThat(getFlights(date).size(), equalTo(expectedFlightCount));
    }

    @Test
    void returnsFlightsInChronologicalOrder() {
        // 2026-01-05 is a Monday, the busiest day with 9 flights across several departure times

        JsonNode flights = getFlights("2026-01-05");

        LocalTime previousDeparture = LocalTime.MIN;
        for (JsonNode flight : flights) {
            LocalTime departure = LocalTime.parse(flight.get("departureTime").asText());
            assertThat(departure.isBefore(previousDeparture), equalTo(false));
            previousDeparture = departure;
        }
    }

    @Test
    void returnsTheExactTuesdayFlightsInOrder() {
        // 2026-01-06 is a Tuesday: the 8 flights with an x under Tue in flights.csv, in time order (VS033 ... VS044)

        List<String> flightNumbers = new ArrayList<>();
        getFlights("2026-01-06").forEach(flight -> flightNumbers.add(flight.get("flightNo").asText()));

        assertThat(flightNumbers, equalTo(List.of(
                "VS033", "VS063", "VS043", "VS029", "VS027", "VS093", "VS015", "VS044")));
    }
}
