# Blood Donor Registry System – Backend

- **Project:** Blood Donor Registry System (`blood-donor-registry-system`)
- **Student:** Byiringiro Octave
- **Student ID:** 27493

A Spring Boot REST API for blood donors, donations, collection officers, collection sites and blood units,
built with Java 17, Spring Boot 3.5, Spring Data JPA and PostgreSQL.

## Steps to run

1. Install **JDK 17+** and **PostgreSQL**.
2. Clone the project:
   ```bash
   git clone https://github.com/Octave389/blood-donor-registry-system-backend.git
   cd blood-donor-registry-system-backend
   ```
3. Create the database:
   ```bash
   psql -U postgres -c "CREATE DATABASE blood_db;"
   ```
4. Start the API and load the sample data (first start only):
   ```bash
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=seed
   ```
5. After that, start it normally:
   ```bash
   ./mvnw spring-boot:run
   ```

The API runs on **http://localhost:8081**. On Windows, use `mvnw.cmd` instead of `./mvnw`.
It connects to PostgreSQL as `postgres` / `Admin`; set `DB_USERNAME` and `DB_PASSWORD` to use other credentials.

## Postman

Import `blood-donor-registry-system-midterm.postman_collection.json` and run the whole collection.
Each request is named by its requirement ID (A1, A2, B1 … F2, Bonus).

## Tests

```bash
./mvnw test
```

## Production

```bash
./mvnw clean package
java -jar target/blood-donor-registry-system-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```

Health check: `GET /actuator/health`
