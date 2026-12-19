package com.virginholidays.backend.test.service;

import com.virginholidays.backend.test.api.Flight;
import com.virginholidays.backend.test.repository.FlightInfoRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionStage;
import org.springframework.stereotype.Service;

/**
 * The service implementation of FlightInfoService
 *
 * @author Geoff Perks
 * @author Suraj Bhan Gaur
 */
@Service
public class FlightInfoServiceImpl implements FlightInfoService {

    private final FlightInfoRepository flightInfoRepository;

    /**
     * The constructor
     *
     * @param flightInfoRepository the flightInfoRepository
     */
    public FlightInfoServiceImpl(FlightInfoRepository flightInfoRepository) {
        this.flightInfoRepository = flightInfoRepository;
    }

    @Override
    public CompletionStage<Optional<List<Flight>>> findFlightByDate(LocalDate outboundDate) {

        // the CSV lists weekdays, not dates, so match on the day of the week
        DayOfWeek outboundDayOfWeek = outboundDate.getDayOfWeek();

        return flightInfoRepository.findAll().thenApply(maybeFlights -> maybeFlights
                .map(flights -> flights.stream()
                        .filter(flight -> flight.days().contains(outboundDayOfWeek))
                        .sorted(Comparator.comparing(Flight::departureTime))
                        .toList())
                .filter(flightsOnDay -> !flightsOnDay.isEmpty()));
    }
}
