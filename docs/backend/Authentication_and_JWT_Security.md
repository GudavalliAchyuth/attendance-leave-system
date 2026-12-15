# Authentication and JWT Security

## 1. Overview

The authentication module provides secure user authentication and session management for the Calibo AI Academy Attendance and Leave Tracking System.

The system supports three application roles:

- ADMIN
- TRAINER
- LEARNER

## 2. Objectives

- Authenticate registered users securely.
- Protect user passwords and authentication credentials.
- Provide stateless access token authentication.
- Support secure refresh token rotation.
- Prevent unauthorized access.
- Protect cookie-based authentication endpoints against CSRF attacks.
- Provide consistent authentication error responses.

## 3. Technologies Used

| Technology | Purpose |
|---|---|
| Spring Security | Authentication and authorization |
| Spring Boot | Backend application framework |
| JWT | Stateless access tokens |
| BCrypt | Password hashing |
| HMAC SHA-256 | JWT signing |
| SecureRandom | Cryptographically secure token generation |
| SHA-256 | Refresh token hashing |
| PostgreSQL | Authentication data persistence |
| Spring Data JPA | Database operations |
| JUnit 5 | Automated testing |
| Mockito | Unit testing |

## 4. Authentication Architecture

The authentication module follows a layered architecture:

Client → Security Filters → REST Controller → Authentication Service → Repository → PostgreSQL

Authentication responsibilities are separated into configuration, security, controller, service, model, DTO and repository components.

## 5. Password Security

Passwords are stored using BCrypt hashing rather than reversible encryption.

The default BCrypt strength is 12.

New passwords must contain at least 12 Unicode code points and must not exceed 72 UTF-8 bytes.

Password validation rejects blank passwords, null characters and malformed Unicode input.

Password hashes can be upgraded after successful authentication when the existing password satisfies the current password policy.

## 6. User Authentication

Users can authenticate using their registered username or email address.

Authentication validates the submitted credentials, account status and current user information.

Inactive accounts are rejected.

Successful authentication updates the last login timestamp and issues access and refresh tokens.

## 7. Access Token Configuration

| Property | Default value |
|---|---|
| Signing algorithm | HS256 |
| Minimum signing key size | 256 bits |
| Access token lifetime | 15 minutes |
| Issuer | calibo-attendance |
| Audience | calibo-attendance-api |
| Clock tolerance | 30 seconds |
| Token type | Bearer |

JWT signing secrets are supplied through environment variables and must not be committed to version control.

## 8. JWT Claims

Access tokens contain the following claims:

- iss: Token issuer
- sub: User identifier
- aud: Intended audience
- iat: Issued timestamp
- exp: Expiration timestamp
- nbf: Not-before timestamp
- jti: Unique token identifier
- role: Application role
- token_type: Access token classification

Passwords and refresh tokens are not included in access token claims.

## 9. JWT Validation

The application validates token signatures, issuer, audience, expiration, subject, role, token type and permitted token lifetime.

The current user account is retrieved during JWT authentication.

Deleted accounts, inactive accounts and accounts with mismatched roles are rejected.

## 10. Refresh Token Security

Refresh tokens are generated using 32 cryptographically secure random bytes.

The raw token is encoded using URL-safe Base64 without padding.

Only its SHA-256 hash is persisted in the database.

The default refresh token lifetime is seven days per issuance.

## 11. Refresh Token Rotation

Refresh token rotation consumes the existing token and creates a replacement.

The original token is revoked and cannot be successfully reused.

Rotation uses database transactions, pessimistic account locking and conditional database updates.

Concurrent attempts to consume the same token permit only one successful rotation.

## 12. Token Revocation

The authentication module supports individual token revocation, account-wide token revocation and expired token cleanup.

Logout revokes the refresh token supplied by the client.

Repeated logout requests are handled idempotently.

## 13. Cookie Security

Refresh tokens are transmitted using HttpOnly cookies.

| Attribute | Configuration |
|---|---|
| HttpOnly | true |
| Secure | true by default |
| SameSite | Strict by default |
| Path | /api/auth |
| Domain | Host-only |

Local HTTP development permits Secure to be disabled through configuration.

Production deployment requires HTTPS.

## 14. CSRF Protection

Cookie-based authentication endpoints are protected against Cross-Site Request Forgery.

The CSRF endpoint returns a masked token in the response body.

The frontend must retain the token and submit it through the X-XSRF-TOKEN header when making authentication POST requests.

The associated CSRF cookie is HttpOnly.

## 15. CORS Configuration

Cross-Origin Resource Sharing is restricted to configured frontend origins.

The default development origin is http://localhost:5173.

Credentialed requests are permitted only for allowed origins.

Authorization, Content-Type, Accept and X-XSRF-TOKEN headers are supported.

## 16. Security Filter Chains

Two security filter chains separate cookie-based authentication endpoints from Bearer-token application endpoints.

Authentication endpoints use CSRF protection.

Application endpoints require valid JWT authentication, except explicitly permitted public endpoints.

HTTP sessions, form login and HTTP Basic authentication are disabled.

## 17. Authentication API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| GET | /api/auth/csrf | Obtain CSRF token |
| POST | /api/auth/login | Authenticate user |
| POST | /api/auth/refresh | Rotate refresh token |
| POST | /api/auth/logout | Revoke refresh token |
| GET | /actuator/health | Application health |

## 18. Login Request

The login endpoint accepts a JSON request containing identifier and password.

The identifier can be a registered username or email address.

Successful login returns an access token, token type, expiration duration and authenticated user details.

The refresh token is returned through an HttpOnly cookie.

## 19. Frontend Authentication Workflow

1. Request a CSRF token.
2. Submit login credentials with the CSRF header and associated cookie.
3. Store the access token in application memory.
4. Include the access token in the Authorization header for protected requests.
5. Refresh the access token when necessary using the refresh cookie and CSRF token.
6. Replace the existing access token after successful refresh.
7. Revoke the refresh token during logout.
8. Clear frontend authentication state.

The frontend should coordinate concurrent refresh requests to prevent unnecessary token reuse.

## 20. Error Handling

Authentication failures use consistent JSON error responses.

| HTTP status | Meaning |
|---|---|
| 400 | Invalid request |
| 401 | Missing or invalid authentication |
| 403 | Access denied or invalid CSRF token |
| 500 | Unexpected server error |

Sensitive credentials and internal exception details are not intentionally exposed through authentication responses.

## 21. Environment Variables

| Variable | Purpose |
|---|---|
| JWT_SECRET | Base64-encoded JWT signing secret |
| JWT_ISSUER | Token issuer |
| JWT_AUDIENCE | Token audience |
| JWT_ACCESS_TOKEN_EXPIRATION | Access token lifetime |
| BCRYPT_STRENGTH | Password hashing strength |
| REFRESH_TOKEN_EXPIRATION | Refresh token lifetime |
| REFRESH_COOKIE_NAME | Refresh cookie name |
| AUTH_COOKIE_SECURE | Secure cookie configuration |
| AUTH_COOKIE_SAME_SITE | SameSite cookie configuration |
| AUTH_ALLOWED_ORIGINS | Permitted frontend origins |
| TEST_JWT_SECRET | Separate testing signing secret |

## 22. Automated Testing

Authentication testing includes unit tests, HTTP integration tests, PostgreSQL integration tests and concurrency tests.

| Test class | Test cases |
|---|---:|
| PasswordServiceTest | 23 |
| SecureTokenServiceTest | 21 |
| TokenHashServiceTest | 18 |
| CustomUserDetailsTest | 28 |
| CustomUserDetailsServiceTest | 22 |
| AuthenticationProviderTest | 21 |
| JwtServiceTest | 30 |
| RefreshTokenServiceTest | 27 |
| TokenRevocationServiceTest | 22 |
| AuthServiceTest | 34 |
| TokenRefreshServiceTest | 22 |
| RefreshCookieServiceTest | 36 |
| AuthControllerTest | 25 |
| CsrfControllerTest | 15 |
| SecurityErrorHandlerTest | 26 |
| CustomJwtAuthenticationConverterTest | 23 |
| AuthenticationSecurityIntegrationTest | 27 |
| RefreshTokenConcurrencyTest | 16 |
| Total | 436 |

## 23. Test Execution Results

Execution date: 15 December 2026.

| Metric | Authentication suite | Full regression |
|---|---:|---:|
| Tests executed | 436 | 992 |
| Passed | 436 | 992 |
| Failures | 0 | 0 |
| Errors | 0 | 0 |
| Skipped | 0 | 0 |
| Execution time | 31.668 seconds | 28.338 seconds |
| Build status | SUCCESS | SUCCESS |

The full regression suite includes the authentication tests.

Including 20 previously passed SQL tests, the cumulative successful test count is 1,012.

## 24. Database Safety

Automated authentication integration tests use attendance_test_db.

Test records are isolated from the development database.

Test fixtures use unique account identifiers and targeted cleanup.

No new database migration was introduced during authentication development.

The seven existing Flyway migrations remain unchanged.

## 25. Known Limitations and Future Improvements

- Detailed business-level role-based authorization will be implemented separately.
- Authentication rate limiting requires implementation.
- Token-family revocation and absolute session lifetime limits require further development.
- Concurrent logout and refresh may leave a replacement token active.
- Existing access tokens are not immediately revoked by ordinary logout.
- Concurrent password changes require additional protection and testing.
- Password recovery and email integration will be implemented separately.
- Automated expired-token cleanup scheduling requires implementation.
- Production HTTPS configuration and deployment security require validation.

## 26. Conclusion

The authentication module provides the foundation for password-based authentication, JWT access tokens, refresh token rotation, CSRF protection, CORS restrictions and consistent security error handling.

All 436 authentication tests and all 992 Java regression tests passed successfully.

Manual runtime checks and final database integrity verification must be recorded before closing this development step.