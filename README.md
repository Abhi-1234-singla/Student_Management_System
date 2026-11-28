# Student Management REST API (`student-management`)

A Spring Boot 3 RESTful web application built with Maven and Java 17 that implements the full set of features from **Lab Experiments 3 to 9**—covering CRUD operations, Spring Data JPA persistence, derived query methods, pagination and sorting, bidirectional One-to-Many entity relationships, Jakarta Bean Validation, centralized exception handling, Spring Security with HTTP Basic Authentication, environment-driven configuration, and automated `MockMvc` integration testing.

---

## Project Structure

```text
.
├── .env.example
├── .gitignore
├── pom.xml
├── README.md
└── src
    ├── main
    │   ├── java/com/abhi/studentmanagement
    │   │   ├── AbhiStudentManagementApplication.java
    │   │   ├── config/
    │   │   │   └── AbhiSecurityConfig.java
    │   │   ├── controller/
    │   │   │   └── AbhiStudentController.java
    │   │   ├── entity/
    │   │   │   ├── Course.java
    │   │   │   └── Student.java
    │   │   ├── exception/
    │   │   │   └── AbhiGlobalExceptionHandler.java
    │   │   └── repository/
    │   │       ├── CourseRepository.java
    │   │       └── StudentRepository.java
    │   └── resources/
    │       └── application.properties
    └── test
        ├── java/com/abhi/studentmanagement/
        │   └── AbhiStudentManagementApplicationTests.java
        └── resources/
            └── application-test.properties
```

---

## Implementation Steps

1. **Maven & Dependency Setup (`pom.xml`)**
   - Configured `spring-boot-starter-parent` (`3.4.5`) with Java `17`.
   - Added `spring-boot-starter-web`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-security`, `mysql-connector-j` (runtime), and `h2`, `spring-boot-starter-test`, and `spring-security-test` (test scope).

2. **Environment-Based Configuration (`application.properties` & `.env.example`)**
   - Mapped server port, MySQL datasource settings, and Basic Auth credentials to environment variables with fallback defaults, and enabled optional `.env` file loading via `spring.config.import=optional:file:.env[.properties]`.
   - Added `.gitignore` to prevent committing `.env` files and build artifacts.

3. **Entity Modeling & Relationships (`Student.java`, `Course.java`)**
   - **`Student`**: Annotated with `@Entity` (`students` table), auto-generated `id`, `@NotBlank` on `name`, `@NotBlank` + `@Email` on `email`, and `@OneToMany(mappedBy = "student", cascade = CascadeType.ALL, orphanRemoval = true)` with `@JsonManagedReference` for `courses`.
   - **`Course`**: Annotated with `@Entity` (`courses` table), auto-generated `id`, `courseName`, `credits`, and `@ManyToOne` (`@JoinColumn(name = "student_id")`) with `@JsonBackReference` to prevent infinite JSON recursion.

4. **Data Access Layer (`StudentRepository.java`, `CourseRepository.java`)**
   - Extended `JpaRepository<Student, Integer>` and `JpaRepository<Course, Integer>`.
   - Defined derived query methods in `StudentRepository`: `findByName(String name)`, `findByNameContaining(String keyword)`, and `findByEmail(String email)`.

5. **Centralized Validation Error Handling (`AbhiGlobalExceptionHandler.java`)**
   - Annotated with `@RestControllerAdvice`.
   - Added an `@ExceptionHandler(MethodArgumentNotValidException.class)` method that extracts field validation errors and returns a `400 Bad Request` JSON map (`field -> errorMessage`).

6. **REST Controller (`AbhiStudentController.java`)**
   - Implemented public `/hello`, student CRUD (`/students`, `/students/{id}`), pagination (`/students/page`), sorting (`/students/sort/name`), derived searches (`/students/search/...`), and course enrollment endpoints (`/courses`, `/students/{studentId}/courses`).

7. **Security Configuration (`AbhiSecurityConfig.java`)**
   - Annotated with `@Configuration` and `@EnableWebSecurity`.
   - Configured `SecurityFilterChain` to permit unauthenticated access to `/hello`, require authentication for all other endpoints, enable HTTP Basic Authentication, and disable CSRF for stateless REST API testing.

8. **Automated Testing (`AbhiStudentManagementApplicationTests.java`)**
   - Configured `@SpringBootTest`, `@AutoConfigureMockMvc`, and `@ActiveProfiles("test")` using H2 in-memory storage (`application-test.properties`).
   - Verified `/hello` public access, `401 Unauthorized` on unauthenticated `/students` requests, `400 Bad Request` validation responses, and the full CRUD, pagination, sorting, search, and One-to-Many course enrollment workflow.

---

## API Endpoints

| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/hello` | Public | Returns `"Hello, Spring Boot!"` |
| `GET` | `/students` | Authenticated | Retrieve all students |
| `GET` | `/students/page` | Authenticated | Retrieve paginated students (`?page=0&size=5&sort=name,asc`) |
| `GET` | `/students/sort/name` | Authenticated | Retrieve students sorted ascending by `name` |
| `GET` | `/students/search/name/{name}` | Authenticated | Search students by exact name |
| `GET` | `/students/search/name/contains/{keyword}` | Authenticated | Search students whose name contains `keyword` |
| `GET` | `/students/search/email/{email}` | Authenticated | Search students by email |
| `GET` | `/students/{id}` | Authenticated | Retrieve a student by ID (`404` if not found) |
| `POST` | `/students` | Authenticated | Create a new student (`@Valid` enforced) |
| `PUT` | `/students/{id}` | Authenticated | Update an existing student (`@Valid` enforced, `404` if not found) |
| `DELETE` | `/students/{id}` | Authenticated | Delete a student by ID (`204 No Content`, or `404` if not found) |
| `GET` | `/courses` | Authenticated | Retrieve all courses |
| `POST` | `/students/{studentId}/courses` | Authenticated | Enroll a new course under the specified student |

---

## Instructions for Running the Application

### Prerequisites

- **Java 17** or newer installed (`java -version`)
- **Apache Maven 3.9+** installed (`mvn -version`)
- **MySQL 8.x** running locally (for running the application outside tests)

### 1. Configure Environment Variables

Copy `.env.example` to `.env` in the project root and update the values with your local MySQL credentials:

```env
SERVER_PORT=8081
DB_URL=jdbc:mysql://localhost:3306/studentdb
DB_USERNAME=root
DB_PASSWORD=your_actual_mysql_password
AUTH_USERNAME=admin
AUTH_PASSWORD=admin123
```

Alternatively, export these variables directly in your shell environment; OS environment variables take precedence over `.env`.

### 2. Create the MySQL Database

Create the target schema in MySQL before starting the application:

```sql
CREATE DATABASE IF NOT EXISTS studentdb;
```

Hibernate is configured with `spring.jpa.hibernate.ddl-auto=update`, so the `students` and `courses` tables will be created automatically on startup.

### 3. Run the Application

```bash
mvn spring-boot:run
```

The API will start on `http://localhost:8081` (or the port specified in `SERVER_PORT`).

### 4. Run Automated Tests

The test suite uses an H2 in-memory database (`test` profile) and does not require a running MySQL server:

```bash
mvn clean test
```

### 5. Sample API Requests

```bash
# Public endpoint
curl http://localhost:8081/hello

# Create a student (HTTP Basic Auth)
curl -u admin:admin123 -X POST http://localhost:8081/students \
  -H "Content-Type: application/json" \
  -d '{"name":"Abhi Sharma","email":"abhi@example.com"}'

# Add a course for student ID 1
curl -u admin:admin123 -X POST http://localhost:8081/students/1/courses \
  -H "Content-Type: application/json" \
  -d '{"courseName":"Spring Boot","credits":4}'

# Paginated & sorted queries
curl -u admin:admin123 "http://localhost:8081/students/page?page=0&size=5"
curl -u admin:admin123 http://localhost:8081/students/sort/name
```

---

## Key Concepts & Learning Outcomes

- **RESTful API Design with Spring Web**: Built clean HTTP endpoints using `@RestController`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, `@PathVariable`, `@RequestBody`, and `ResponseEntity` for explicit HTTP status handling (`200`, `201`, `204`, `400`, `401`, `404`).
- **ORM & Persistence with Spring Data JPA**: Modeled relational tables with `@Entity`, `@Id`, and `@GeneratedValue`, leveraging `JpaRepository` for zero-boilerplate CRUD operations and derived query methods (`findByName`, `findByNameContaining`, `findByEmail`).
- **Pagination & Sorting**: Used Spring Data's `Pageable` and `Sort` abstractions to serve scalable paginated slices and sorted collections directly from repository queries.
- **Entity Relationships & Serialization Control**: Implemented bidirectional `@OneToMany` / `@ManyToOne` associations with `CascadeType.ALL` and `orphanRemoval = true`, and resolved circular JSON serialization using `@JsonManagedReference` and `@JsonBackReference`.
- **Bean Validation & Centralized Exception Handling**: Enforced input constraints (`@NotBlank`, `@Email`) via `@Valid` and standardized validation error responses globally using `@RestControllerAdvice` and `@ExceptionHandler`.
- **API Security & Secret Hygiene**: Configured `SecurityFilterChain` with Spring Security 6 lambda DSL for route-level authorization and HTTP Basic Authentication while externalizing all sensitive credentials and ports into environment variables / `.env`.
- **Integration Testing with MockMvc**: Wrote end-to-end controller, security, validation, and JPA integration tests using `@SpringBootTest`, `@AutoConfigureMockMvc`, `SecurityMockMvcRequestPostProcessors.httpBasic`, and an isolated H2 test profile.
