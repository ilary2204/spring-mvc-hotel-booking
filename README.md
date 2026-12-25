# HotelBookingApp
 
[![CI](https://github.com/ilary2204/spring-mvc-hotel-booking/actions/workflows/ci.yml/badge.svg)](https://github.com/ilary2204/spring-mvc-hotel-booking/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/ilary2204/spring-mvc-hotel-booking/graph/badge.svg)](https://codecov.io/gh/ilary2204/spring-mvc-hotel-booking)
[![Mutation Testing](https://github.com/ilary2204/spring-mvc-hotel-booking/actions/workflows/mutation.yml/badge.svg)](https://github.com/ilary2204/spring-mvc-hotel-booking/actions/workflows/mutation.yml)
[![Docker Build](https://github.com/ilary2204/spring-mvc-hotel-booking/actions/workflows/docker-build.yml/badge.svg)](https://github.com/ilary2204/spring-mvc-hotel-booking/actions/workflows/docker-build.yml)
 
`HotelBookingApp` is a minimalistic web application designed to simplify the hotel reservation process for both customers and hotel managers. It is crafted with Java and Spring Boot in backend, and Thymeleaf in frontend. The system adheres to the Model-View-Controller (MVC) architectural pattern.
 
## Features
 
- **User Registration & Management**: Users can register, login, and manage their profiles. Various data validations (e.g. strong password requirement) have been implemented.
- **Hotel Management**: Hotel managers can add/edit hotels, specifying details (e.g. name, address, room counts, prices) in a single interface.
- **Hotel Search**: Enables customers to search for available hotels based on location and check-in/check-out dates.
- **Hotel Listing**: Displays a list of available hotels with relevant details such as name, available room counts, and prices.
- **Hotel Details**: Provides in-depth information on hotels, including name, address, room availability, pricing, and an interactive map leveraging the Nominatim geocoding API and Leaflet library.
- **Room Booking**: Customers can select the desired number of rooms and get redirected to payment for finalizing the reservation.
- **Payment Processing**: Secure credit card payment with validations like Luhn checks and custom validators for expiry dates and CVV. (No third-party payment gateways are implemented.)
- **Booking Management**: Customers and hotel managers can view their bookings through the dashboard.
- **Admin Panel**: Allows administrators to manage users, hotels, rooms, and bookings.
- **Responsive Design**: The app is optimized for various devices including desktops, tablets, and smartphones.
 
## Technology Stack
 
- **Backend**:
  - Java 17
  - Spring Boot 3.1.1
  - MVC Architecture (Spring Web MVC 6.0.10)
- **Frontend**:
  - Thymeleaf 3.1.1
  - Bootstrap 5.3.0
  - Bootstrap Icons 1.10.5
  - jQuery 3.7.0
  - jQuery-UI 1.13.2
  - Leaflet 1.9.4 (interactive maps)
- **Database**:
  - MySQL
- **Security**:
  - Spring Security 6.1.1 (authentication and authorization)
- **Other Tools**:
  - Lombok (boilerplate code reduction)
  - Thymeleaf extras and layout dialect (enhanced UI functionality)
 
## Prerequisites
 
- Java JDK 17
- Maven
- MySQL
 
## Installation & Running
 
1. Clone the repository:
```sh
git clone https://github.com/kayaalpkoker/HotelBookingApp.git
```
   
2. Navigate to the project directory::
```sh
cd HotelBookingApp
```
   
3. Install the dependencies::
```sh
mvn install
```
   
4. Update application.properties with your MySQL database configurations.
   
6. Run the application:
```sh
mvn spring-boot:run
```
   
7. Access the application via your browser at http://localhost:8080/.
 
 
## CI/CD
 
The project is built and tested automatically with GitHub Actions on every push and pull request to `main`/`master`.
See [CICD.md](CICD.md) for a description of the pipeline.
 
## Docker
 
The application is containerized with Docker and orchestrated with Docker Compose (app + MySQL).
The image is published on DockerHub: `ily04/hotel-booking`.
See [Docker.md](Docker.md) for details.
 
## Testing
 
The core business logic (booking, availability, hotel search, users, hotels, payments
and card validation) is covered by 166 unit tests written with JUnit 5 and Mockito.
Repositories are mocked, so the tests run without a database, and they follow the
FIRST principles. Tests run automatically in the CI pipeline, and the Surefire reports
are uploaded as a build artifact.
See [testing.md](testing.md) for the full testing strategy, the bugs found and fixed
with TDD, and the known limitations.
 
## Coverage and Mutation Testing
 
Code coverage is measured with JaCoCo and published on CodeCov. A quality gate
(lines ≥ 80%, branches ≥ 75%) is applied to the business-logic packages
(`service.impl`, `validation.validator`) and fails the build if coverage drops.
Mutation testing is performed with PiTest in a separate workflow, with an 80% mutation threshold.
 
- [coverage.md](coverage.md): 99.6% line coverage on `service.impl`, 57.86% on the whole project
- [mutation.md](mutation.md): 169/171 mutants killed, mutation score 99%, test strength 100%

## Formal Verification (JML + OpenJML)

Business rules (stay dates, card expiry, room availability) are specified with JML
preconditions, postconditions and class invariants, and verified with OpenJML:
statically with ESC and at runtime with RAC. ESC also found a real defect in the
Lombok-generated constructor of `Availability`, which has been fixed.
See [verification.md](verification.md) for setup, results and lessons learned.

## Microbenchmarking (JMH, JU2JMH, AMBER)

Performance-critical methods (card expiry validation, password hashing, overbooking check)
are measured with JMH microbenchmarks in `src/jmh/java`, run locally with the `jmh` Maven
profile. Benchmarking found a regex recompiled on every call in `CardExpiryValidator`
(now precompiled: 2.4x–5.8x faster). Tests were converted to benchmarks with JU2JMH and
warm-up was configured dynamically with AMBER.
See [benchmarking.md](benchmarking.md) for configuration, results and analysis.

## Code Security Analysis (CodeQL, Secret Scanning, Dependabot)

Security is checked on every push with CodeQL (with a quality gate on high/critical
alerts), Secret Scanning with push protection, and Dependabot with automatic dependency
submission. All 24 code scanning alerts and 133 Dependabot alerts were fixed or justified.
See [security.md](security.md) for configuration, policy and metrics.


## Secret Scanning, Vulnerability Management and Code Quality (GitGuardian, Snyk, SonarQube Cloud)

Every push runs GitGuardian secret scanning, Snyk dependency scanning (high severity threshold)
and SonarQube Cloud analysis with a blocking Quality Gate. Findings, fixes, accepted risks
and quality metrics are described in [Security_and_Quality.md](Security_and_Quality.md).

## Screenshots
 
tbd
 
## Contribution
 
Pull requests are welcome. For significant changes, kindly open an issue first to discuss the proposed modification.
 
## License
 
MIT License. Refer to `LICENSE` for more details.
 