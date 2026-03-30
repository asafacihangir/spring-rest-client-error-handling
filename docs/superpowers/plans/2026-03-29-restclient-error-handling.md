# RestClient Error Handling — Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implement a complete Spring Boot RestClient error handling reference project with RFC 7807 ProblemDetail responses, custom exception hierarchy, retry mechanism, and comprehensive test coverage.

**Architecture:** Feature-Slice approach — foundation layer first (exceptions, config, handler), then each endpoint implemented end-to-end with its tests. All HTTP errors from external API calls are caught by a centralized `defaultStatusHandler`, converted to custom exceptions, and mapped to RFC 7807 ProblemDetail JSON by a `@RestControllerAdvice` handler.

**Tech Stack:** Java 25.0.1-tem (Eclipse Temurin via SDKMAN, configured in `.sdkmanrc`), Spring Boot 4.0.5, Spring Framework 7 (`@EnableResilientMethods`, `@Retryable`), Maven, JUnit 5, MockRestServiceServer

---

## Prerequisites: Java Version (CRITICAL)

This project **requires Java 25.0.1-tem** (Eclipse Temurin). Before ANY compilation or verification step, ensure the correct Java version is active.

**Claude Code configuration:** The file `.claude/settings.json` sets `JAVA_HOME` and `PATH` to point to `/Users/sefacihangir/.sdkman/candidates/java/25.0.1-tem`. This ensures all `./mvnw` commands run with Java 25.

**SDKMAN configuration:** The file `.sdkmanrc` contains `java=25.0.1-tem`. Run `sdk env` in the project root to activate.

**Verification command (run before every compile/test step):**
```bash
export JAVA_HOME=/Users/sefacihangir/.sdkman/candidates/java/25.0.1-tem && export PATH="$JAVA_HOME/bin:$PATH" && java -version 2>&1 | head -1
# Expected: openjdk version "25.0.1" ...
```

> **⚠️ IMPORTANT:** If `java -version` does not show `25.0.1`, do NOT proceed with compilation. Fix the Java version first by running the export commands above or `sdk use java 25.0.1-tem`.

---

## File Structure

| File | Responsibility |
|------|---------------|
| `demo-app/src/main/java/org/phoenix/demoapp/DemoAppApplication.java` | Modify: add `@EnableResilientMethods` |
| `demo-app/src/main/java/org/phoenix/demoapp/exception/ApiException.java` | Create: base exception with statusCode field + getter |
| `demo-app/src/main/java/org/phoenix/demoapp/exception/NotFoundException.java` | Create: 404-specific exception |
| `demo-app/src/main/java/org/phoenix/demoapp/exception/UnauthorizedException.java` | Create: 401-specific exception |
| `demo-app/src/main/java/org/phoenix/demoapp/exception/RateLimitException.java` | Create: 429-specific exception |
| `demo-app/src/main/java/org/phoenix/demoapp/exception/GlobalExceptionHandler.java` | Create: `@RestControllerAdvice` with ProblemDetail responses + SLF4J logging |
| `demo-app/src/main/java/org/phoenix/demoapp/config/RestClientConfig.java` | Create: RestClient bean, timeouts, defaultStatusHandler |
| `demo-app/src/main/java/org/phoenix/demoapp/controller/HttpBinController.java` | Create: `/get`, `/get/status/{code}`, `/unstable` endpoints |
| `demo-app/src/main/resources/application.yml` | Create: httpbin.base-url config (replaces application.properties) |
| `demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerGetTest.java` | Create: Slice 1 tests — `/get` endpoint |
| `demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerStatusTest.java` | Create: Slice 2 tests — `/get/status/{code}` endpoint |
| `demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerUnstableTest.java` | Create: Slice 3 tests — `/unstable` endpoint |

---

## Task 1: Exception Hierarchy

**Files:**
- Create: `demo-app/src/main/java/org/phoenix/demoapp/exception/ApiException.java`
- Create: `demo-app/src/main/java/org/phoenix/demoapp/exception/NotFoundException.java`
- Create: `demo-app/src/main/java/org/phoenix/demoapp/exception/UnauthorizedException.java`
- Create: `demo-app/src/main/java/org/phoenix/demoapp/exception/RateLimitException.java`

- [x] **Step 1: Create `ApiException.java`**

```java
package org.phoenix.demoapp.exception;

public class ApiException extends RuntimeException {

    private final int statusCode;

    public ApiException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
```

- [x] **Step 2: Create `NotFoundException.java`**

```java
package org.phoenix.demoapp.exception;

public class NotFoundException extends ApiException {

    public NotFoundException(String message) {
        super(message, 404);
    }
}
```

- [x] **Step 3: Create `UnauthorizedException.java`**

```java
package org.phoenix.demoapp.exception;

public class UnauthorizedException extends ApiException {

    public UnauthorizedException(String message) {
        super(message, 401);
    }
}
```

- [x] **Step 4: Create `RateLimitException.java`**

```java
package org.phoenix.demoapp.exception;

public class RateLimitException extends ApiException {

    public RateLimitException(String message) {
        super(message, 429);
    }
}
```

- [x] **Step 5: Verify compilation**

Run: `cd demo-app && ./mvnw compile -q`
Expected: BUILD SUCCESS (no errors)

- [x] **Step 6: Commit**

```bash
cd demo-app && git add src/main/java/org/phoenix/demoapp/exception/
git commit -m "feat: add custom exception hierarchy (ApiException, NotFoundException, UnauthorizedException, RateLimitException)"
```

---

## Task 2: GlobalExceptionHandler

**Files:**
- Create: `demo-app/src/main/java/org/phoenix/demoapp/exception/GlobalExceptionHandler.java`

- [ ] **Step 1: Create `GlobalExceptionHandler.java`**

```java
package org.phoenix.demoapp.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpStatusCodeException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException ex) {
        log.warn("Not found: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(404), ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ProblemDetail handleUnauthorized(UnauthorizedException ex) {
        log.warn("Unauthorized: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(401), ex.getMessage());
    }

    @ExceptionHandler(RateLimitException.class)
    public ProblemDetail handleRateLimit(RateLimitException ex) {
        log.warn("Rate limit exceeded: {}", ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(429), ex.getMessage());
    }

    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiError(ApiException ex) {
        log.error("API error (status {}): {}", ex.getStatusCode(), ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatusCode.valueOf(ex.getStatusCode()), ex.getMessage());
    }

    @ExceptionHandler(HttpStatusCodeException.class)
    public ProblemDetail handle(HttpStatusCodeException ex) {
        log.error("HTTP error (status {}): {}", ex.getStatusCode(), ex.getMessage());
        return ProblemDetail.forStatusAndDetail(
                ex.getStatusCode(), ex.getMessage());
    }
}
```

- [ ] **Step 2: Verify compilation**

Run: `cd demo-app && ./mvnw compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Commit**

```bash
cd demo-app && git add src/main/java/org/phoenix/demoapp/exception/GlobalExceptionHandler.java
git commit -m "feat: add GlobalExceptionHandler with RFC 7807 ProblemDetail responses and SLF4J logging"
```

---

## Task 3: Application Configuration

**Files:**
- Create: `demo-app/src/main/resources/application.yml`
- Delete: `demo-app/src/main/resources/application.properties`
- Modify: `demo-app/src/main/java/org/phoenix/demoapp/DemoAppApplication.java`

- [ ] **Step 1: Create `application.yml`**

```yaml
spring:
  application:
    name: demo-app

httpbin:
  base-url: https://httpbin.org
```

- [ ] **Step 2: Delete `application.properties`**

```bash
cd demo-app && rm src/main/resources/application.properties
```

- [ ] **Step 3: Add `@EnableResilientMethods` to `DemoAppApplication.java`**

Replace the entire file content with:

```java
package org.phoenix.demoapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.resilience.annotation.EnableResilientMethods;

@SpringBootApplication
@EnableResilientMethods
public class DemoAppApplication {

    public static void main(String[] args) {
        SpringApplication.run(DemoAppApplication.class, args);
    }
}
```

> **Note:** If `@EnableResilientMethods` is not available in the Spring Framework 7 version bundled with Spring Boot 4.0.5, check the actual package name by running `./mvnw dependency:tree | grep resilience`. The annotation may live in a different package or may require an additional dependency. Adapt the import accordingly.

- [ ] **Step 4: Verify compilation**

Run: `cd demo-app && ./mvnw compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 5: Commit**

```bash
cd demo-app && git add src/main/resources/application.yml src/main/java/org/phoenix/demoapp/DemoAppApplication.java
git rm src/main/resources/application.properties
git commit -m "feat: add application.yml with httpbin base-url config, enable resilient methods"
```

---

## Task 4: RestClientConfig with Timeouts and Status Handler

**Files:**
- Create: `demo-app/src/main/java/org/phoenix/demoapp/config/RestClientConfig.java`

- [ ] **Step 1: Create `RestClientConfig.java`**

```java
package org.phoenix.demoapp.config;

import org.phoenix.demoapp.exception.ApiException;
import org.phoenix.demoapp.exception.NotFoundException;
import org.phoenix.demoapp.exception.RateLimitException;
import org.phoenix.demoapp.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Value("${httpbin.base-url}")
    private String baseUrl;

    @Bean
    public RestClient httpBinClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        return builder
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .defaultStatusHandler(
                        statusCode -> statusCode.isError(),
                        (request, response) -> {
                            int code = response.getStatusCode().value();
                            if (code == HttpStatus.NOT_FOUND.value()) {
                                throw new NotFoundException("Resource not found");
                            } else if (code == HttpStatus.UNAUTHORIZED.value()) {
                                throw new UnauthorizedException("Unauthorized");
                            } else if (code == 429) {
                                throw new RateLimitException("Rate limit exceeded");
                            } else {
                                throw new ApiException("Unexpected error", code);
                            }
                        })
                .build();
    }
}
```

- [ ] **Step 2: Verify compilation**

Run: `cd demo-app && ./mvnw compile -q`
Expected: BUILD SUCCESS

- [ ] **Step 3: Run existing test to verify context still loads**

Run: `cd demo-app && ./mvnw test -q`
Expected: Tests run: 1, Failures: 0, Errors: 0

- [ ] **Step 4: Commit**

```bash
cd demo-app && git add src/main/java/org/phoenix/demoapp/config/RestClientConfig.java
git commit -m "feat: add RestClientConfig with timeouts (3s connect, 5s read) and centralized status handler"
```

---

## Task 5: Slice 1 — `/get` Endpoint (Test First)

**Files:**
- Create: `demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerGetTest.java`
- Create: `demo-app/src/main/java/org/phoenix/demoapp/controller/HttpBinController.java`

- [ ] **Step 1: Write the failing test for `/get`**

```java
package org.phoenix.demoapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HttpBinControllerGetTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestClient httpBinClient;

    @Test
    void get_shouldReturnResponseBody() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/get"))
                .andRespond(withSuccess("{\"origin\":\"1.2.3.4\"}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/get"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"origin\":\"1.2.3.4\"}"));

        server.verify();
    }
}
```

- [ ] **Step 2: Run the test to verify it fails**

Run: `cd demo-app && ./mvnw test -pl . -Dtest=HttpBinControllerGetTest -q`
Expected: FAIL — no `/get` endpoint mapping exists yet

- [ ] **Step 3: Create `HttpBinController.java` with `/get` endpoint**

```java
package org.phoenix.demoapp.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
public class HttpBinController {

    private final RestClient httpBinClient;

    public HttpBinController(RestClient httpBinClient) {
        this.httpBinClient = httpBinClient;
    }

    @GetMapping("/get")
    public String get() {
        return httpBinClient.get()
                .uri("/get")
                .retrieve()
                .body(String.class);
    }
}
```

- [ ] **Step 4: Run the test to verify it passes**

Run: `cd demo-app && ./mvnw test -pl . -Dtest=HttpBinControllerGetTest -q`
Expected: Tests run: 1, Failures: 0, Errors: 0

- [ ] **Step 5: Commit**

```bash
cd demo-app && git add src/test/java/org/phoenix/demoapp/controller/HttpBinControllerGetTest.java src/main/java/org/phoenix/demoapp/controller/HttpBinController.java
git commit -m "feat: add /get endpoint with test — Slice 1 complete"
```

---

## Task 6: Slice 2 — `/get/status/{code}` Endpoint (Test First)

**Files:**
- Create: `demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerStatusTest.java`
- Modify: `demo-app/src/main/java/org/phoenix/demoapp/controller/HttpBinController.java`

- [ ] **Step 1: Write the failing tests for `/get/status/{code}`**

```java
package org.phoenix.demoapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HttpBinControllerStatusTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestClient httpBinClient;

    @Test
    void statusCode200_shouldReturnOk() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/status/200"))
                .andRespond(withSuccess("OK", MediaType.TEXT_PLAIN));

        mockMvc.perform(get("/get/status/200"))
                .andExpect(status().isOk());

        server.verify();
    }

    @Test
    void statusCode404_shouldReturnProblemDetailWith404() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/status/404"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/get/status/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Resource not found"))
                .andExpect(jsonPath("$.title").exists());

        server.verify();
    }

    @Test
    void statusCode401_shouldReturnProblemDetailWith401() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/status/401"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        mockMvc.perform(get("/get/status/401"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").value("Unauthorized"));

        server.verify();
    }

    @Test
    void statusCode429_shouldReturnProblemDetailWith429() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/status/429"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        mockMvc.perform(get("/get/status/429"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.detail").value("Rate limit exceeded"));

        server.verify();
    }

    @Test
    void statusCode500_shouldReturnProblemDetailWith500() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/status/500"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        mockMvc.perform(get("/get/status/500"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("Unexpected error"));

        server.verify();
    }

    @Test
    void errorResponse_shouldNotLeakInternalDetails() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/status/500"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        String responseBody = mockMvc.perform(get("/get/status/500"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        org.assertj.core.api.Assertions.assertThat(responseBody)
                .doesNotContain("httpbin.org")
                .doesNotContain("org.phoenix.demoapp")
                .doesNotContain("stackTrace");

        server.verify();
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `cd demo-app && ./mvnw test -pl . -Dtest=HttpBinControllerStatusTest -q`
Expected: FAIL — no `/get/status/{code}` endpoint mapping exists yet

- [ ] **Step 3: Add `/get/status/{code}` endpoint to `HttpBinController.java`**

Add this method to the existing `HttpBinController` class:

```java
    @GetMapping("/get/status/{code}")
    public String getStatusCode(@PathVariable int code) {
        return httpBinClient.get()
                .uri("/status/{code}", code)
                .retrieve()
                .body(String.class);
    }
```

Add the missing import:

```java
import org.springframework.web.bind.annotation.PathVariable;
```

- [ ] **Step 4: Run the tests to verify they pass**

Run: `cd demo-app && ./mvnw test -pl . -Dtest=HttpBinControllerStatusTest -q`
Expected: Tests run: 6, Failures: 0, Errors: 0

- [ ] **Step 5: Run all tests to verify nothing is broken**

Run: `cd demo-app && ./mvnw test -q`
Expected: All tests pass (including Slice 1 and contextLoads)

- [ ] **Step 6: Commit**

```bash
cd demo-app && git add src/test/java/org/phoenix/demoapp/controller/HttpBinControllerStatusTest.java src/main/java/org/phoenix/demoapp/controller/HttpBinController.java
git commit -m "feat: add /get/status/{code} endpoint with error handling tests — Slice 2 complete"
```

---

## Task 7: Slice 3 — `/unstable` Endpoint with Retry (Test First)

**Files:**
- Create: `demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerUnstableTest.java`
- Modify: `demo-app/src/main/java/org/phoenix/demoapp/controller/HttpBinController.java`

- [ ] **Step 1: Write the failing tests for `/unstable`**

```java
package org.phoenix.demoapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClient;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HttpBinControllerUnstableTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RestClient httpBinClient;

    @Test
    void unstable_shouldReturnResponseOnSuccess() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient).build();
        server.expect(requestTo("https://httpbin.org/unstable"))
                .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/unstable"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"ok\"}"));

        server.verify();
    }

    @Test
    void unstable_shouldRetryAndSucceedOnSecondAttempt() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient)
                .build();

        server.expect(ExpectedCount.once(), requestTo("https://httpbin.org/unstable"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        server.expect(ExpectedCount.once(), requestTo("https://httpbin.org/unstable"))
                .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        mockMvc.perform(get("/unstable"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"ok\"}"));

        server.verify();
    }

    @Test
    void unstable_shouldReturnProblemDetailAfterAllRetriesExhausted() throws Exception {
        MockRestServiceServer server = MockRestServiceServer.bindTo(httpBinClient)
                .build();

        server.expect(ExpectedCount.times(3), requestTo("https://httpbin.org/unstable"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        mockMvc.perform(get("/unstable"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").exists());

        server.verify();
    }
}
```

- [ ] **Step 2: Run the tests to verify they fail**

Run: `cd demo-app && ./mvnw test -pl . -Dtest=HttpBinControllerUnstableTest -q`
Expected: FAIL — no `/unstable` endpoint mapping exists yet

- [ ] **Step 3: Add `/unstable` endpoint to `HttpBinController.java`**

Add these imports to `HttpBinController.java`:

```java
import org.springframework.resilience.annotation.Retryable;
import org.springframework.resilience.annotation.Backoff;
import org.phoenix.demoapp.exception.ApiException;
```

Add this method to the `HttpBinController` class:

```java
    @GetMapping("/unstable")
    @Retryable(retryFor = ApiException.class, maxAttempts = 3,
            backoff = @Backoff(delay = 1000, multiplier = 2))
    public String getUnstable() {
        return httpBinClient.get()
                .uri("/unstable")
                .retrieve()
                .body(String.class);
    }
```

> **Note:** If `org.springframework.resilience.annotation.Retryable` is not available, check with `./mvnw dependency:tree | grep retry` or `grep -r "Retryable" ~/.m2/repository/org/springframework/`. The annotation may be in `org.springframework.retry.annotation` package and may require adding `spring-boot-starter-aop` to `pom.xml`. Adapt imports and dependency accordingly.

- [ ] **Step 4: Run the tests to verify they pass**

Run: `cd demo-app && ./mvnw test -pl . -Dtest=HttpBinControllerUnstableTest -q`
Expected: Tests run: 3, Failures: 0, Errors: 0

- [ ] **Step 5: Run all tests to verify nothing is broken**

Run: `cd demo-app && ./mvnw test -q`
Expected: All tests pass (Slice 1, 2, 3 + contextLoads)

- [ ] **Step 6: Commit**

```bash
cd demo-app && git add src/test/java/org/phoenix/demoapp/controller/HttpBinControllerUnstableTest.java src/main/java/org/phoenix/demoapp/controller/HttpBinController.java
git commit -m "feat: add /unstable endpoint with retry mechanism — Slice 3 complete"
```

---

## Task 8: Final Verification and Cleanup

**Files:**
- Verify: all files listed in File Structure table above

- [ ] **Step 1: Run full test suite**

Run: `cd demo-app && ./mvnw test -q`
Expected: All tests pass. Minimum 10 test methods (1 contextLoads + 1 Slice 1 + 6 Slice 2 + 3 Slice 3)

- [ ] **Step 2: Verify application starts cleanly**

Run: `cd demo-app && ./mvnw spring-boot:run &` (wait 5 seconds, then kill)
Expected: Application starts on port 8080 without errors

```bash
cd demo-app && timeout 10 ./mvnw spring-boot:run 2>&1 | head -30
```

- [ ] **Step 3: Verify file structure matches spec**

Run: `find demo-app/src -name "*.java" -o -name "*.yml" | sort`

Expected output:
```
demo-app/src/main/java/org/phoenix/demoapp/DemoAppApplication.java
demo-app/src/main/java/org/phoenix/demoapp/config/RestClientConfig.java
demo-app/src/main/java/org/phoenix/demoapp/controller/HttpBinController.java
demo-app/src/main/java/org/phoenix/demoapp/exception/ApiException.java
demo-app/src/main/java/org/phoenix/demoapp/exception/GlobalExceptionHandler.java
demo-app/src/main/java/org/phoenix/demoapp/exception/NotFoundException.java
demo-app/src/main/java/org/phoenix/demoapp/exception/RateLimitException.java
demo-app/src/main/java/org/phoenix/demoapp/exception/UnauthorizedException.java
demo-app/src/main/resources/application.yml
demo-app/src/test/java/org/phoenix/demoapp/DemoAppApplicationTests.java
demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerGetTest.java
demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerStatusTest.java
demo-app/src/test/java/org/phoenix/demoapp/controller/HttpBinControllerUnstableTest.java
```

- [ ] **Step 4: Commit final state**

```bash
cd demo-app && git add -A
git status
```

If there are any uncommitted changes:
```bash
git commit -m "chore: final verification — all slices implemented and tested"
```
