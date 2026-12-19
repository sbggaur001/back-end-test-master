package com.virginholidays.backend.test.service;

import com.virginholidays.backend.test.api.Flight;
import com.virginholidays.backend.test.repository.FlightInfoRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import static java.util.concurrent.CompletableFuture.completedFuture;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * The FlightInfoServiceImpl unit tests
 *
 * @author Geoff Perks
 * @author Suraj Bhan Gaur
 */
@ExtendWith(MockitoExtension.class)
class FlightInfoServiceImplTest {

    @Mock
    private FlightInfoRepository flightInfoRepository;

    @InjectMocks
    private FlightInfoServiceImpl flightInfoService;

    private static Flight createFlight(String departureTime, String flightNo, DayOfWeek... operatingDays) {
        return new Flight(LocalTime.parse(departureTime), "Antigua", "ANU", flightNo, List.of(operatingDays));
    }

    private void givenRepositoryContains(Flight... flights) {
        when(flightInfoRepository.findAll()).thenReturn(completedFuture(Optional.of(List.of(flights))));
    }

    private Optional<List<Flight>> findFlights(LocalDate date) throws Exception {
        return flightInfoService.findFlightByDate(date).toCompletableFuture().get();
    }

    @Test
    void returnsOnlyFlightsForThatWeekdaySortedByDepartureTime() throws Exception {
        // 2026-01-06 is a Tuesday: VS1 and VS2 run (listed out of time order); VS3 runs Wednesday, so it is excluded

        givenRepositoryContains(
                createFlight("11:00", "VS2", DayOfWeek.TUESDAY),
                createFlight("09:00", "VS1", DayOfWeek.TUESDAY),
                createFlight("10:00", "VS3", DayOfWeek.WEDNESDAY));

        LocalDate tuesday = LocalDate.of(2026, 1, 6);

        List<Flight> flights = findFlights(tuesday).orElseThrow();

        assertThat(flights.stream().map(Flight::flightNo).toList(), equalTo(List.of("VS1", "VS2")));
    }

    @Test
    void worksForDatesInAnyYear() throws Exception {
        // 2030-01-01 is also a Tuesday; the CSV holds weekdays only, so a date years away must still match

        givenRepositoryContains(createFlight("09:00", "VS1", DayOfWeek.TUESDAY));

        LocalDate tuesdayInFutureYear = LocalDate.of(2030, 1, 1);

        assertThat(findFlights(tuesdayInFutureYear).isPresent(), equalTo(true));
    }

    @ParameterizedTest(name = "{0} is a {1}")
    @CsvSource({
            "2000-02-29, TUESDAY",
            "2024-02-29, THURSDAY",
            "1900-01-01, MONDAY",
            "2100-01-01, FRIDAY"})
    void matchesFlightsOnUnusualDates(String date, DayOfWeek weekday) throws Exception {
        // date and its weekday: 29 Feb in 2000 and 2024, century years 1900 and 2100 (2100 is not a leap year)

        givenRepositoryContains(createFlight("09:00", "VS1", weekday));

        assertThat(findFlights(LocalDate.parse(date)).isPresent(), equalTo(true));
    }

    @Test
    void returnsEmptyWhenNoFlightsOnThatWeekday() throws Exception {
        // 2026-01-05 is a Monday and the only flight runs on Tuesday, so nothing matches

        givenRepositoryContains(createFlight("09:00", "VS1", DayOfWeek.TUESDAY));

        LocalDate monday = LocalDate.of(2026, 1, 5);

        assertThat(findFlights(monday).isEmpty(), equalTo(true));
    }

    @Test
    void keepsRepositoryOrderForFlightsWithTheSameDepartureTime() throws Exception {
        // 2026-01-05 is a Monday; FIRST and SECOND both leave at 09:00, as two real Monday flights do, so order is kept

        givenRepositoryContains(
                createFlight("09:00", "FIRST", DayOfWeek.MONDAY),
                createFlight("10:00", "LATER", DayOfWeek.MONDAY),
                createFlight("09:00", "SECOND", DayOfWeek.MONDAY));

        List<Flight> flights = findFlights(LocalDate.of(2026, 1, 5)).orElseThrow();

        assertThat(flights.stream().map(Flight::flightNo).toList(),
                equalTo(List.of("FIRST", "SECOND", "LATER")));
    }

    @Test
    void showsAFlightOnEveryDayItOperates() throws Exception {
        // 2026-01-05 is a Monday, 2026-01-09 a Friday, 2026-01-07 a Wednesday; the flight runs Monday and Friday only

        givenRepositoryContains(createFlight("09:00", "VS1", DayOfWeek.MONDAY, DayOfWeek.FRIDAY));

        assertThat(findFlights(LocalDate.of(2026, 1, 5)).isPresent(), equalTo(true));
        assertThat(findFlights(LocalDate.of(2026, 1, 9)).isPresent(), equalTo(true));
        assertThat(findFlights(LocalDate.of(2026, 1, 7)).isEmpty(), equalTo(true));
    }

    @Test
    void returnsEmptyWhenTheRepositoryHasNoFlights() throws Exception {
        // an empty list (like a header-only CSV) must give an empty Optional, so the resource answers 204
        // 2026-01-06 is just a Tuesday; any date works

        when(flightInfoRepository.findAll()).thenReturn(completedFuture(Optional.of(List.of())));

        assertThat(findFlights(LocalDate.of(2026, 1, 6)).isEmpty(), equalTo(true));
    }
}
