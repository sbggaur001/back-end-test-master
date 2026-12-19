# Virgin Atlantic ~ Flight Information Display

A Spring Boot REST API that returns the flights operating on any date, in chronological order. The flight
data is read from a CSV file, so it can be replaced with another file.

## Quick start

**Docker** (builds the jar, runs the tests, then starts the app):

```bash
docker build -t flight-info .
docker run --rm -p 8080:8080 flight-info
```

**Maven** (JDK 16, matching `java.version` in the pom):

```bash
mvn spring-boot:run
```

Then ask for any date:

```bash
curl http://localhost:8080/back-end-test/2026-01-06/results
```

## API

`GET /back-end-test/{date}/results`, where `{date}` is an ISO date, normally `yyyy-MM-dd`.

| Status | When | Body |
| :--- | :--- | :--- |
| 200 | One or more flights operate on that weekday | JSON array, earliest departure first |
| 204 | No flights operate on that weekday | empty |
| 400 | `{date}` is not a valid `yyyy-MM-dd` date (`abc`, `2026-02-30`, blank) | `Invalid date, expected yyyy-MM-dd` |
| 500 | The CSV file is missing or cannot be read | `Flight data is unavailable` |

Past dates are allowed on purpose. The data holds weekdays, not calendar dates, and the brief asks for any date of
any year, so a past date returns that weekday's usual schedule.

```json
[
  {"departureTime": "09:00", "destination": "Antigua", "iata": "ANU", "flightNo": "VS033", "days": ["TUESDAY"]},
  {"departureTime": "10:15", "destination": "Havana", "iata": "HAV", "flightNo": "VS063", "days": ["TUESDAY"]}
]
```

`days` lists the weekdays that CSV row operates, not only the requested one. A flight number can span several
rows with different times. Successful (200 and 204) responses carry `Cache-Control: no-cache`, so a client
re-checks with the server before reusing a copy.

## How it works

The CSV holds weekdays, not calendar dates, so one file answers any date of any year:

1. `FlightInfoResource` converts `{date}` to a `LocalDate` (Spring's `@DateTimeFormat`) and calls the service.
2. `FlightInfoServiceImpl` takes the date's day of the week, keeps the flights that operate on it, and sorts them by
   departure time. Flights with the same time keep their order in the CSV.
3. `FlightInfoRepositoryImpl` reads `flights.csv` and maps each row to a `Flight` record.
4. `GlobalExceptionHandler` turns an invalid date into a 400 and an unreadable data file into a 500.

```
src/main/java/com/virginholidays/backend/test
├── api            Flight record
├── configuration  DataSourceConfiguration (CSV location)
├── repository     FlightInfoRepository, FlightInfoRepositoryImpl
├── service        FlightInfoService, FlightInfoServiceImpl
└── resource       FlightInfoResource, GlobalExceptionHandler
```

## Flight data

[`flights.csv`](./src/main/resources/flights.csv) has a header row, then one flight per row:

`Departure Time, Destination, IATA, Flight No, Sunday, Monday, Tuesday, Wednesday, Thursday, Friday, Saturday`

An `x` in a day column means the flight operates on that day (any non-blank text counts, see Known limitations).
To use another file, set `backend-test.data-source.csv-location` (in `application.properties`, or the environment
variable `BACKEND_TEST_DATA_SOURCE_CSV_LOCATION`) to its location on the classpath. The file needs the same columns.

## Tests

```bash
mvn test
```

- **Service:** weekday filtering, ordering, ties, any year (including leap days and century years), empty results.
- **Resource** (`@WebMvcTest`): the 200, 204, 400 and 500 responses, JSON shape, invalid, blank and leap-day dates.
- **Repository:** the real CSV and small fixture files in `src/test/resources/csv`, including a missing file.
- **CSV file:** `flights.csv` is validated on every build, so a malformed row fails `mvn package` (and `docker build`)
  before the app can start.
- **End to end** (`@SpringBootTest`): the real app over HTTP, the number of flights on each weekday, their order, and a missing CSV.

The pinned Byte Buddy in Spring Boot 2.4.1 does not recognise JDK 17 or newer, so on those versions the tests need
`mvn test -DargLine="-Dnet.bytebuddy.experimental=true"`. On JDK 16, and in Docker, no flag is needed.

## Known limitations

- There is a REST endpoint only, with no browser page for picking a date.
- The CSV is read and parsed on every request. Nothing is cached.
- `findAll()` returns a `CompletionStage`, but the work is synchronous.
- The CSV is assumed to be valid. An unparseable time or a row with too few columns fails the load with a 500, and
  any non-blank text in a day column counts as "operates". A build-time test rejects these in the shipped CSV.
