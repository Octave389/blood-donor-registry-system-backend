# Blood Donor Registry System – Backend API

| | |
|---|---|
| **Project** | Blood Donor Registry System (`blood-donor-registry-system`) |
| **Student** | Byiringiro Octave |
| **Student ID** | 27493 |

A Spring Boot REST API that keeps track of voluntary blood donors and their donations. A donor pledges a
donation handled by a collection officer, who works at one collection site and is certified for one or more
donation types. A donation moves from `PLEDGED` to `SCREENED` and ends `COLLECTED` or `DEFERRED`; the blood
units of a collected donation are then labelled and stored.

**Stack:** Java 17 · Spring Boot 3.5 (Spring Web, Spring Data JPA, Validation) · PostgreSQL · Lombok · Maven
(wrapper included) · JUnit 5 + MockMvc for the tests.

---

## Steps to run the API

### 1. What you need

- JDK 17 or newer (`java -version`)
- PostgreSQL running on `localhost:5432`
- Maven is not needed: the project ships with the Maven wrapper (`mvnw` / `mvnw.cmd`)

### 2. Get the code

```bash
git clone https://github.com/Octave389/blood-donor-registry-system-backend.git
cd blood-donor-registry-system-backend
```

### 3. Create the database

```bash
psql -U postgres -c "CREATE DATABASE blood_db;"
```

The tables are created by Hibernate on the first start (`spring.jpa.hibernate.ddl-auto=update`).

### 4. Database credentials

The defaults are `jdbc:postgresql://localhost:5432/blood_db`, user `postgres`, password `Admin`.
If your PostgreSQL uses something else, set the environment variables `DB_URL`, `DB_USERNAME` and
`DB_PASSWORD` before starting the API, for example:

```bash
DB_PASSWORD=yourPassword ./mvnw spring-boot:run
```

### 5. Start the API

```bash
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd spring-boot:run`. The API listens on **http://localhost:8081** (port 8080 is often
held by a local Apache/XAMPP; set the `SERVER_PORT` environment variable to use another port).

### 6. Load the Step 0 data

The demo database was filled through the API endpoints while Part A was being built, exactly as Step 0 asks.
Since D1 now refuses donation dates in the past (and the Step 0 data has donations on 2026-10-20), a fresh
database is filled with the `seed` profile instead. It loads the same Step 0 dataset, plus three blood units,
and only runs when the database is empty:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed
```

After that first start, run the API normally (step 5).

### 7. Try it with Postman

Import [`blood-donor-registry-system-midterm.postman_collection.json`](blood-donor-registry-system-midterm.postman_collection.json)
and run the whole collection in order (Collection Runner), or from a terminal:

```bash
npx newman run blood-donor-registry-system-midterm.postman_collection.json
```

There is one request per requirement, named by its ID (A1, A2, B1 … F2, Bonus). Error cases carry the
expected status in brackets, and every request checks its status code and message. The **0 - Setup** folder
reads the existing Step 0 data and keeps the records the checks need (no names are assumed), the parts work
on records created for the run, and **Cleanup** deletes them again, so the collection can be run any number
of times without changing the data. The `baseUrl` variable is `http://localhost:8081`.

### 8. Run the automated tests

```bash
./mvnw test
```

68 integration tests call every endpoint through MockMvc on an in-memory H2 database, so no PostgreSQL is
needed for them.

### 9. Run it in production

Build the jar once, then start it with the `prod` profile, which turns off the SQL logging the
development setup prints:

```bash
./mvnw clean package
java -jar target/blood-donor-registry-system-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

| Setting | Environment variable | Default |
|---|---|---|
| Database URL | `DB_URL` | `jdbc:postgresql://localhost:5432/blood_db` |
| Database user | `DB_USERNAME` | `postgres` |
| Database password | `DB_PASSWORD` | `Admin` |
| HTTP port | `SERVER_PORT` | `8081` |
| Profile | `SPRING_PROFILES_ACTIVE` | none (development) |

Health checks for a load balancer or container platform: `GET /actuator/health` (includes the database),
`/actuator/health/liveness` and `/actuator/health/readiness`. No other actuator endpoint is exposed. On
shutdown the API finishes the requests in progress before it stops.

---

## Endpoints

Every message is returned as JSON: `{"message": "..."}`.

### Part A – Domain model and CRUD

`{path}` is `donation-types`, `collection-sites`, `collection-officers`, `donors` or `donations`.

| ID | Method | Endpoint | Result |
|---|---|---|---|
| A2 | POST | `/api/{path}/save` | 201 `"[Entity] saved successfully"` |
| A2 | GET | `/api/{path}/all` | 200 |
| A2 | GET | `/api/{path}/{id}` | 200, or 404 `"The [entity] with that id does not exist"` |
| A2 | PUT | `/api/{path}/update/{id}` | 200 `"[Entity] updated successfully"`, or 404 |
| A2 | DELETE | `/api/{path}/delete/{id}` | 200 `"[Entity] deleted successfully"`, or 404 |

Request bodies point at other records by id, for example a collection officer:

```json
{
  "firstName": "Aline",
  "lastName": "Mukamana",
  "phone": "0788123401",
  "collectionSite": { "id": "<collection site id>" },
  "donationTypes": [{ "id": "<donation type id>" }]
}
```

### Parts B–F and bonus

| ID | Method | Endpoint | Query type | Result |
|---|---|---|---|---|
| B1 | GET | `/api/donors/by-blood-group?bloodGroup=O+` | DERIVED | donors of that blood group (any case), sorted by last name |
| B2 | GET | `/api/donations/by-status?status=PLEDGED` | DERIVED | donations with that status, earliest first |
| B3 | GET | `/api/donations/between?start=2026-10-01&end=2026-10-31` | DERIVED | donations in the range, both dates included |
| C1 | GET | `/api/collection-officers/by-donation-type?name=plasma` | JPQL | officers holding that type (JOIN, LOWER) |
| C2 | GET | `/api/collection-sites/free` | JPQL | sites no officer works at, by site number (NOT EXISTS) |
| C3 | GET | `/api/donation-types/unused` | JPQL | types held by no officer (IS EMPTY) |
| C4 | GET | `/api/donors/of-collection-officer/{collectionOfficerId}` | JPQL | distinct donors of the officer; 404 `"The collection officer with that id does not exist"` |
| D1 | POST | `/api/donations/save` | | 400 `"Donation date cannot be in the past"`, 409 `"Collection officer already has a donation on that date"`; new donations start `PLEDGED` |
| D2 | PATCH | `/api/donations/{id}/status?status=SCREENED` | | 200 `"Donation status updated successfully"`, 400 `"Cannot change status from X to Y"`, 404 |
| D3 | PUT | `/api/collection-officers/{collectionOfficerId}/donation-types/{donationTypeId}` | | 200 `"Donation type added to the collection officer"`, 409 `"The collection officer already has that donation type"`, 404 |
| D4 | PATCH | `/api/collection-officers/{collectionOfficerId}/collection-site?siteNumber=4` | | 200 `"Collection site changed successfully"`, 409 `"That collection site is taken by another collection officer"`, 404 |
| E1 | POST | `/api/blood-units/save?donationId=...` | | 201 `"Blood unit saved successfully"`, 400 `"Blood units are only for COLLECTED donations"`, 404 |
| E2 | GET | `/api/blood-units/donor/{donorNumber}` | JPQL | the donor's blood units, newest `labelledDate` first (path navigation) |
| E3 | DELETE | `/api/blood-units/delete/{id}` | | 200 / 404; deleting a donation that has units gives 409 `"That donation has blood units, delete them first"` |
| F1 | GET | `/api/donations/stats/by-status` | JPQL | `[["PLEDGED", 4], ["COLLECTED", 3], …]` (GROUP BY, COUNT) |
| F2 | PATCH | `/api/donations/cancel-day?collectionOfficerId=...&date=2026-10-20` | JPQL | `"N donations cancelled"` (one `@Modifying` UPDATE) |
| Bonus | GET | `/api/dashboard/summary` | | `donors`, `collectionOfficers`, `freeCollectionSites`, `donationsToday`, `pledged`, `bloodUnits` |
| Bonus | GET | `/api/donations/page?page=0&size=5&sort=donationDate,desc` | | `Page<Donation>` |

Donation status flow (D2): `PLEDGED → SCREENED | DEFERRED`, `SCREENED → COLLECTED | DEFERRED`;
`COLLECTED` and `DEFERRED` are final. `PUT /api/donations/update/{id}` never changes the status.

---

## Step 0 dataset

| | |
|---|---|
| Donation types | Whole Blood, Plasma, Platelets, Double Red Cells (held by no officer) |
| Collection sites | 1 Kigali Central, 2 Huye Regional, 3 Musanze Regional, 4 Rubavu Regional (unassigned) |
| Collection officers | Aline Mukamana (site 1; Whole Blood, Plasma), Eric Niyonzima (site 2; Whole Blood), Grace Uwimana (site 3; Platelets) |
| Donors | DN-00917 Jean Paul Ndayisaba (O+), DN-00918 Divine Ingabire (O+), DN-00919 Patrick Mugisha (A+), DN-00920 Claudine Uwera (B-), DN-00921 Samuel Habimana (O+) |
| Donations | 10 donations from 2026-10-05 to 2026-11-24 in all four statuses (3 COLLECTED); DN-00917 has three; Aline has two on 2026-10-20, one of them DEFERRED |
| Blood units | 3, from the COLLECTED donations; two of them belong to DN-00917 |

---

## How the project rules are met

- **Entities are the request and response bodies**: there are no DTOs. `DonationType.officers` is `@JsonIgnore`
  and `Donation` keeps no list of blood units, so no JSON can loop.
- **Services return messages, controllers pick the status**: services return a `String` message, an
  `Optional`, a `List` (plus the dashboard `Map`, the `Page` and F1's `List<Object[]>`). Each controller
  compares the message with the service's constants in `if / else` and chooses the HTTP status.
- **No try/catch**: input Spring cannot bind (a malformed UUID, an unknown enum value, a badly written date,
  unreadable JSON) is answered once in `ApiExceptionHandler` (`@RestControllerAdvice`). An id that is not a
  UUID gets the same 404 message as an unknown id.
- **Field rules** are Bean Validation annotations on the entities (`@NotBlank`, `@Positive`, `@Pattern`),
  checked inside the services, and their message comes back as a 400.
- **DERIVED vs JPQL**: B1–B3 are repository method names only. C1–C4, E2, F1 and F2 use `@Query`. F2's
  bulk UPDATE has `@Modifying` on the repository and `@Transactional` on the service.
- **Deletes keep the data consistent**: deleting a record that others still point at answers 409 with a
  message (for example `"That donor has donations, delete them first"`) instead of failing in the database.

## Project structure

```
src/main/java/kigali/blood/registry
├── config         WebConfig (status parameter read without case), DataSeeder (seed profile)
├── controllers    one REST controller per entity + DashboardController
├── models         DonationType, CollectionSite, CollectionOfficer, Donor, Donation, DonationStatus, BloodUnit
├── repositories   Spring Data JPA repositories (derived queries and @Query JPQL)
├── services       business rules; return messages, Optionals and Lists
└── utils          ApiResponses, ApiExceptionHandler, Validations
src/test/java/kigali/blood/registry   integration tests per part (A–F and bonus)
```

The git history has one commit per part (A, B, C, D, E, F, bonus), as the specification asks.
