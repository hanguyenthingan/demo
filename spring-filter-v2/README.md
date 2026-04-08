# Generic Validation + Encoding Layer for Spring Boot

This workspace contains a reusable setup for controller input/output hardening:

- `ControllerSecurityFilter`: sanitizes query params and headers and optionally encodes text responses.
- `ControllerValidationEncodingAdvice`: validates request bodies and recursively encodes String fields for both request and response objects.
- `ValidationErrorHandler`: returns consistent `400` responses for validation failures.

## Files

- `src/main/java/com/example/security/HtmlEscapeUtil.java`
- `src/main/java/com/example/security/SanitizingHttpServletRequestWrapper.java`
- `src/main/java/com/example/security/ControllerSecurityFilter.java`
- `src/main/java/com/example/security/ControllerValidationEncodingAdvice.java`
- `src/main/java/com/example/security/ValidationErrorHandler.java`

## Dependencies

Add these dependencies in your Spring Boot microservice (Maven):

```xml
<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
  </dependency>
</dependencies>
```

## Usage

1. Move the classes to your microservice package (or keep package names aligned).
2. Add bean validation annotations in DTOs (example: `@NotBlank`, `@Email`, `@Size`).
3. Keep `@Valid` on controller request DTO parameters for standard Spring validation behavior.

Example DTO:

```java
public record CreateUserRequest(
    @NotBlank String username,
    @Email String email,
    @Size(min = 8, max = 64) String password
) {}
```

Example controller:

```java
@PostMapping("/users")
public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
    return ResponseEntity.ok(service.create(request));
}
```

## Notes

- This setup encodes potentially dangerous characters to reduce XSS risk.
- Filter-level output encoding is intentionally limited to `text/html` and `text/plain`.
- For JSON APIs, output encoding is handled at object field level in `ResponseBodyAdvice`.
