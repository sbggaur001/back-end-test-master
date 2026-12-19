package com.virginholidays.backend.test.resource;

import com.virginholidays.backend.test.api.Flight;
import com.virginholidays.backend.test.service.FlightInfoService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import static java.util.concurrent.CompletableFuture.completedFuture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The FlightInfoResource unit tests
 *
 * @author Geoff Perks
 * @author Suraj Bhan Gaur
 */
@WebMvcTest(FlightInfoResource.class)
class FlightInfoResourceTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlightInfoService flightInfoService;

    private ResultActions performAsyncGet(String path) throws Exception {
        MvcResult asyncStartedResult = mockMvc.perform(get(path))
                .andExpect(request().asyncStarted())
                .andReturn();
        return mockMvc.perform(asyncDispatch(asyncStartedResult));
    }

    @Test
    void returnsOkWithFlightsAsJson() throws Exception {
        // any valid date works; the two flights are real rows (VS033 Antigua, VS063 Havana) and cover every JSON field

        Flight first = new Flight(LocalTime.of(9, 0), "Antigua", "ANU", "VS033", List.of(DayOfWeek.TUESDAY));
        Flight second = new Flight(LocalTime.of(10, 15), "Havana", "HAV", "VS063",
                List.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY));
        when(flightInfoService.findFlightByDate(LocalDate.of(2026, 1, 6)))
                .thenReturn(completedFuture(Optional.of(List.of(first, second))));

        performAsyncGet("/2026-01-06/results")
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-cache"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].flightNo").value("VS033"))
                .andExpect(jsonPath("$[1].flightNo").value("VS063"))
                .andExpect(jsonPath("$[1].departureTime").value("10:15"))
                .andExpect(jsonPath("$[1].destination").value("Havana"))
                .andExpect(jsonPath("$[1].iata").value("HAV"))
                .andExpect(jsonPath("$[1].days[0]").value("MONDAY"))
                .andExpect(jsonPath("$[1].days[1]").value("THURSDAY"));
    }

    @Test
    void returnsNoContentWhenNoFlightsOnThatDay() throws Exception {
        // 2026-01-05 is a Monday; an empty Optional from the service stands for a day with no flights

        when(flightInfoService.findFlightByDate(LocalDate.of(2026, 1, 5)))
                .thenReturn(completedFuture(Optional.empty()));

        performAsyncGet("/2026-01-05/results")
                .andExpect(status().isNoContent())
                .andExpect(header().string("Cache-Control", "no-cache"));
    }

    @Test
    void acceptsAValidLeapDay() throws Exception {
        // 2024 was a leap year, so 2024-02-29 exists (a Thursday, in the past); the empty Optional just means 204

        when(flightInfoService.findFlightByDate(LocalDate.of(2024, 2, 29)))
                .thenReturn(completedFuture(Optional.empty()));

        performAsyncGet("/2024-02-29/results").andExpect(status().isNoContent());
    }

    @Test
    void returnsBadRequestForLeapDayInANonLeapYear() throws Exception {
        // 2026 is not a leap year, so 2026-02-29 does not exist and must be rejected

        mockMvc.perform(get("/2026-02-29/results"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(flightInfoService);
    }

    @Test
    void returnsBadRequestForUnparseableDate() throws Exception {
        // 'not-a-date' is not in yyyy-MM-dd format, so Spring rejects it before the controller runs

        mockMvc.perform(get("/not-a-date/results"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid date, expected yyyy-MM-dd"));

        verifyNoInteractions(flightInfoService);
    }

    @Test
    void returnsBadRequestForDateThatDoesNotExist() throws Exception {
        // 30 February never exists, so ISO date parsing rejects it

        mockMvc.perform(get("/2026-02-30/results"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(flightInfoService);
    }

    @Test
    void returnsBadRequestForBlankDate() throws Exception {
        // %20 is a URL-encoded space, i.e. a blank date

        mockMvc.perform(get("/%20/results"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Invalid date, expected yyyy-MM-dd"));

        verifyNoInteractions(flightInfoService);
    }

    @Test
    void returnsInternalServerErrorWhenFlightDataIsUnavailable() throws Exception {
        // 2026-01-06 is just a valid date; the failure comes from the mocked service, not from the date

        when(flightInfoService.findFlightByDate(LocalDate.of(2026, 1, 6)))
                .thenThrow(new UncheckedIOException(new IOException("cannot read csv")));

        mockMvc.perform(get("/2026-01-06/results"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Flight data is unavailable"));
    }
}
