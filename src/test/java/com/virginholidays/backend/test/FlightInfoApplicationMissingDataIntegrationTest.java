package com.virginholidays.backend.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * End-to-end test for a configured CSV file that does not exist
 *
 * @author Suraj Bhan Gaur
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "backend-test.data-source.csv-location=does-not-exist.csv")
class FlightInfoApplicationMissingDataIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void returnsInternalServerErrorWhenTheCsvFileIsMissing() {
        // any valid date works: the 500 comes from the missing does-not-exist.csv set above, not the date

        ResponseEntity<String> response = restTemplate.getForEntity("/{date}/results", String.class, "2026-01-06");

        assertThat(response.getStatusCode(), equalTo(HttpStatus.INTERNAL_SERVER_ERROR));
        assertThat(response.getBody(), equalTo("Flight data is unavailable"));
    }
}
