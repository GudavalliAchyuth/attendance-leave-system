# Global Exception Handling

## 1. Project Information

| Parameter | Details |
|---|---|
| Project | Calibo AI Academy Attendance and Leave Tracking System |
| Development phase | Phase 3 – Backend Development |
| Development step | 3.6 – Global Exception Handling |
| Framework | Spring Boot 4.2.0 |
| Programming language | Java 21 |
| Database | PostgreSQL |
| Verification date | 15 December 2026 |
| Implementation status | Implemented and tested |

## 2. Objective

The global exception handling layer provides a centralized mechanism for managing application errors and returning consistent HTTP responses.

It reduces repetitive exception handling code across controllers and services while preventing unintended exposure of internal application information.

## 3. Package Structure

```text
common/
└── exception/
    ├── ApplicationException.java
    ├── BadRequestException.java
    ├── BusinessRuleException.java
    ├── ConflictException.java
    ├── DuplicateResourceException.java
    ├── ForbiddenException.java
    ├── GlobalExceptionHandler.java
    ├── ResourceNotFoundException.java
    └── UnauthorizedException.java
```

All nine implementation files are located under:

`backend/src/main/java/com/calibo/attendance/common/exception/`

## 4. Custom Exception Classes

| Exception | HTTP status | Purpose |
|---|---:|---|
| ApplicationException | Configurable | Base class for application exceptions |
| BadRequestException | 400 | Invalid client requests |
| UnauthorizedException | 401 | Authentication failures |
| ForbiddenException | 403 | Insufficient permissions |
| ResourceNotFoundException | 404 | Missing resources |
| DuplicateResourceException | 409 | Duplicate records |
| ConflictException | 409 | Conflicting operations |
| BusinessRuleException | 422 | Business rule violations |

## 5. Global Exception Handler

The GlobalExceptionHandler uses Spring's RestControllerAdvice and ExceptionHandler annotations to handle exceptions during Spring MVC request processing.

Its responsibilities include:

- Identifying application exceptions.
- Assigning appropriate HTTP status codes.
- Handling request validation failures.
- Processing database integrity violations.
- Handling concurrent record modifications.
- Handling unsupported HTTP operations.
- Generating consistent error responses.
- Logging unexpected failures without returning internal exception details.

## 6. Exception Handling Workflow

```text
Client Request
      |
      v
Controller
      |
      v
Service Layer
      |
      v
Repository Layer
      |
      v
Exception Occurs
      |
      v
GlobalExceptionHandler
      |
      v
Standard ErrorResponse
      |
      v
Client receives HTTP response
```

Exceptions arising within MVC request processing can be handled centrally instead of requiring repetitive try-catch blocks in individual controllers.

## 7. Standard Error Response

The implementation reuses the existing ErrorResponse and FieldErrorResponse DTOs.

| Field | Description |
|---|---|
| success | Indicates unsuccessful operation |
| status | HTTP status code |
| error | HTTP error description |
| message | Client-facing error message |
| path | Requested URI |
| timestamp | Time of error response |
| fieldErrors | Collection of validation errors |

Example:

```json
{
  "success": false,
  "status": 404,
  "error": "Not Found",
  "message": "Learner not found",
  "path": "/api/learners/101",
  "timestamp": "2026-12-15T03:30:00Z",
  "fieldErrors": []
}
```

The endpoint and timestamp above are illustrative.

## 8. HTTP Status Code Mapping

| Status | Description | Application scenario |
|---:|---|---|
| 400 | Bad Request | Invalid input or malformed JSON |
| 401 | Unauthorized | Authentication failure |
| 403 | Forbidden | Access denied |
| 404 | Not Found | Missing resource or endpoint |
| 405 | Method Not Allowed | Unsupported HTTP method |
| 406 | Not Acceptable | Unsupported response format |
| 409 | Conflict | Duplicate or conflicting records |
| 413 | Payload Too Large | Oversized upload |
| 415 | Unsupported Media Type | Unsupported request content type |
| 422 | Unprocessable Content | Business rule violation |
| 500 | Internal Server Error | Unexpected internal failure |
| 503 | Service Unavailable | Database resource failure |

HTTP 406 intentionally returns an empty response body when the requested response format cannot be supported.

## 9. Request Validation

The exception handler supports:

- Request body validation.
- Controller method parameter validation.
- Missing request parameters.
- Missing request headers.
- Missing multipart request parts.
- Invalid parameter types.
- Malformed JSON.
- Missing request bodies.

Field-level errors are sorted and deduplicated before returning the response.

Example:

```json
{
  "success": false,
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/admin/learners",
  "timestamp": "2026-12-15T03:30:00Z",
  "fieldErrors": [
    {
      "field": "user.email",
      "message": "Invalid email address"
    }
  ]
}
```

## 10. Database Constraint Handling

PostgreSQL SQL state codes are extracted from the exception cause chain.

| SQL state | Constraint type | HTTP status |
|---|---|---:|
| 23505 | Unique constraint | 409 |
| 23503 | Foreign key constraint | 409 |
| 23P01 | Exclusion constraint | 409 |
| 23514 | Check constraint | 409 |
| Unknown or unsupported | Unexpected integrity failure | 500 |

Database exception messages and SQL statements are not directly returned to clients.

The implementation does not require direct imports from the PostgreSQL JDBC driver.

## 11. Concurrency Handling

Optimistic locking failures return HTTP 409 and instruct the client to refresh the affected record.

Pessimistic locking failures return HTTP 409 and instruct the client to retry the operation.

This supports future attendance correction, leave approval and concurrent administrative operations.

## 12. Authentication and Authorization

The handler supports application-level authentication and authorization exceptions.

Authentication failures return HTTP 401.

Authorization failures return HTTP 403.

Spring Security filter-level authentication entry points and access denied handlers will be implemented during Steps 3.7 and 3.8.

## 13. Security Considerations

The implementation provides the following protections:

- Generic responses for unexpected internal failures.
- No stack traces in standard error responses.
- No raw database exception messages in database error responses.
- No direct inclusion of rejected binding values.
- No query strings in response paths.
- Generic authentication and authorization failure messages for framework exceptions.

Custom application exception messages and validation messages must remain developer-controlled and must not include sensitive information.

Sensitive credentials, reset tokens and other secrets must not be placed in URL paths.

## 14. Logging Strategy

Unexpected application failures are logged using SLF4J.

The current implementation records selected diagnostic information, including exception types and database SQL states.

Raw exception messages and stack traces are not logged by the handler.

Production-grade request correlation, structured logging and monitoring will be addressed during security and performance hardening.

## 15. Integration with Existing Modules

The exception handling layer is reusable across:

- Authentication
- User management
- Learner management
- Trainer management
- Batch management
- Batch assignments
- Attendance
- Leave management
- Holiday management
- Notifications
- Application settings
- Reports
- Attendance auditing

Individual business rules will be implemented in the corresponding service modules.

## 16. Test Package Structure

```text
common/
└── exception/
    ├── ApplicationExceptionTest.java
    ├── GlobalExceptionHandlerTest.java
    └── GlobalExceptionHandlerWebTest.java
```

Test files are located under:

`backend/src/test/java/com/calibo/attendance/common/exception/`

## 17. Exception Handling Test Results

| Test class | Tests | Failures | Errors | Skipped |
|---|---:|---:|---:|---:|
| ApplicationExceptionTest | 21 | 0 | 0 | 0 |
| GlobalExceptionHandlerTest | 30 | 0 | 0 | 0 |
| GlobalExceptionHandlerWebTest | 20 | 0 | 0 | 0 |
| Total | 71 | 0 | 0 | 0 |

Execution time: 8.336 seconds.

Maven exit code: 0.

Build result: BUILD SUCCESS.

## 18. HTTP Testing Strategy

Standalone Spring MockMvc is used to test HTTP request processing and JSON error responses.

A test-only controller simulates application exceptions and request validation failures.

The test controller is located within the test source directory and is not included in the production application artifact.

These tests do not require a running application server or database connection.

## 19. Compilation Verification

| Parameter | Result |
|---|---|
| Main Java files | 154 |
| Test Java files | 33 |
| Total Java files | 187 |
| Empty Java files | 0 |
| Compilation time | 8.641 seconds |
| Build result | BUILD SUCCESS |

## 20. Full Regression Testing

| Parameter | Result |
|---|---:|
| Existing Java tests | 485 |
| New exception handling tests | 71 |
| Total Java tests | 556 |
| Passed | 556 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Pass rate | 100% |
| Execution time | 17.999 seconds |
| Maven exit code | 0 |

The full regression suite completed successfully on 15 December 2026.

## 21. Cumulative Project Testing

| Test category | Passed |
|---|---:|
| SQL database smoke tests | 20 |
| Common utilities, DTOs and enums | 92 |
| Entity and repository integration | 132 |
| Custom validators | 35 |
| DTO validation | 128 |
| Entity mappers | 77 |
| Sensitive data serialization | 20 |
| Application context | 1 |
| Exception handling | 71 |
| Total | 576 |

The cumulative total includes the 20 SQL smoke tests completed during the database development phase.

## 22. Application Health Verification

The running development application was verified using:

`GET http://localhost:8080/actuator/health`

Observed response:

```json
{
  "groups": [
    "liveness",
    "readiness"
  ],
  "status": "UP"
}
```

HTTP status: 200.

The application was healthy at the time of verification. A restart is required to confirm that the running process uses the latest compiled implementation.

## 23. Database Verification

| Parameter | Development database | Test database |
|---|---|---|
| Database name | attendance_db | attendance_test_db |
| Database user | attendance_app | attendance_app |
| Transactional records | 0 | 0 |
| System settings | 7 | 7 |
| Successful migrations | 7 | 7 |

No leftover transactional records were detected after regression testing.

No database schema changes were required for this development step.

## 24. Known Warnings

The following non-blocking warnings were observed:

- HTTP 401 warnings while retrieving external Maven repository metadata.
- Mockito dynamic Java agent loading warnings.
- Java virtual machine class-sharing warnings.

Intentional error logs were also generated during exception handling tests.

These messages did not cause compilation or test failures.

Build configuration warnings will be reviewed during Step 3.23.

## 25. Design Decisions and Limitations

- Business rule violations use HTTP 422.
- Database constraint conflicts use HTTP 409 for the recognized SQL states.
- Unexpected IllegalArgumentException instances are treated as internal errors.
- Internal Bean Validation constraint failures return HTTP 500 unless explicitly handled elsewhere.
- Custom exception and validation messages require safe message construction.
- Spring Security filter-level error handling remains pending.
- HTTP tests use standalone MockMvc rather than the complete production security filter chain.
- Database exception mapping tests use simulated exceptions.
- Production request correlation and advanced logging remain pending.
- Successful tests demonstrate the tested behavior but do not establish complete system coverage.

## 26. Conclusion

The centralized exception handling layer has been implemented, compiled and tested successfully.

All 71 new exception handling tests and all 556 Java regression tests passed without failures, errors or skipped tests.

The implementation provides a reusable foundation for consistent API error handling across the remaining backend modules.

The next development step is Step 3.7 – Authentication and JWT Security Implementation.