package com.virginholidays.backend.test.resource;

import com.virginholidays.backend.test.api.Flight;
import com.virginholidays.backend.test.service.FlightInfoService;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CompletionStage;
import static org.springframework.http.CacheControl.noCache;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author Geoff Perks
 * @author Suraj Bhan Gaur
 *
 * The FlightInfoResource
 */
@RestController
public class FlightInfoResource {

    private final FlightInfoService flightInfoService;

    /**
     * The constructor
     *
     * @param flightInfoService the flightInfoService
     */
    public FlightInfoResource(FlightInfoService flightInfoService) {
        this.flightInfoService = flightInfoService;
    }

    /**
     * Resource method for returning flight results
     *
     * @param date the chosen date
     * @return flights for the day of the chosen date
     */
    @GetMapping("/{date}/results")
    public CompletionStage<ResponseEntity<List<Flight>>> getResults(
            @PathVariable("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        // past dates are allowed on purpose: the CSV holds weekdays, not dates, and any date of any year is valid

        return flightInfoService.findFlightByDate(date).thenApply(maybeFlights -> maybeFlights
                .map(flights -> ResponseEntity.ok().cacheControl(noCache()).body(flights))
                // no results, no content
                .orElseGet(() -> ResponseEntity.noContent().cacheControl(noCache()).build()));
    }
}
