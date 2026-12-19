package com.virginholidays.backend.test.resource;

import java.io.UncheckedIOException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingPathVariableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Maps failures to clean error responses
 *
 * @author Suraj Bhan Gaur
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles a path variable that could not be converted, i.e. an invalid date
     *
     * @return the error message
     */
    // a blank date is converted to null and reported as a missing variable, which Spring maps to a 500
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingPathVariableException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleInvalidDate() {
        return "Invalid date, expected yyyy-MM-dd";
    }

    /**
     * Handles failures reading the flight data
     *
     * @return the error message
     */
    @ExceptionHandler(UncheckedIOException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleUncheckedIoException() {
        return "Flight data is unavailable";
    }
}
