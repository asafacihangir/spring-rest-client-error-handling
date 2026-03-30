# Spec: Spring Boot RestClient Error Handling — Full Implementation

**Date:** 2026-03-29
**Approach:** Feature-Slice (her endpoint'i exception + config + controller + test olarak komple bitir)
**Scope:** Tum requirement'lar (FR-01 — FR-12) + tum gap'ler

---

## 1. Overview

Spring Boot 4.0.5 + Java 25.0.1-tem (Eclipse Temurin, SDKMAN ile yonetilen — `.sdkmanrc` dosyasinda tanimli) uzerinde RestClient ile dis API (httpbin.org) cagirilari yapan, HTTP hatalarini RFC 7807 ProblemDetail formatinda donduren, retry mekanizmasi iceren bir referans proje.

**Hedef:** Naive error handling'den production-quality pattern'lara kadar tum yolculugu gosteren, calisir bir codebase.

---

## 2. Foundation Layer (Tum Slice'larin Ortak Altyapisi)

### 2.1 Exception Hierarchy

```
RuntimeException
  +-- ApiException(String message, int statusCode)
        +-- NotFoundException(String message)          // 404
        +-- UnauthorizedException(String message)      // 401
        +-- RateLimitException(String message)          // 429
```

- `ApiException`: `statusCode` field + `getStatusCode()` getter
- Alt siniflar: ust sinifa sabit status code ile delegate eder (ornegin `super(message, 404)`)
- Paket: `org.phoenix.demoapp.exception`

### 2.2 GlobalExceptionHandler

- Annotation: `@RestControllerAdvice`
- SLF4J Logger eklenir
- Handler'lar:

| Method | Exception | HTTP Status | Log Level |
|--------|-----------|-------------|-----------|
| `handleNotFound` | `NotFoundException` | 404 | WARN |
| `handleUnauthorized` | `UnauthorizedException` | 401 | WARN |
| `handleRateLimit` | `RateLimitException` | 429 | WARN |
| `handleApiError` | `ApiException` | `ex.getStatusCode()` (dinamik) | ERROR |
| `handle` | `HttpStatusCodeException` | orijinal status code | ERROR |

- Her handler RFC 7807 `ProblemDetail` objesi dondurur (`type`, `title`, `status`, `detail` alanlari)
- Internal detail sizintisi olmaz — mesajlar generic ("Resource not found", "Unexpected error" vb.)

### 2.3 RestClientConfig

- Annotation: `@Configuration`
- `@Value("${httpbin.base-url}")` ile base URL okunur
- `SimpleClientHttpRequestFactory` ile timeout'lar:
  - Connect timeout: 3 saniye
  - Read timeout: 5 saniye
- `defaultStatusHandler` mantigi:
  - 401 -> `UnauthorizedException("Unauthorized")`
  - 404 -> `NotFoundException("Resource not found")`
  - 429 -> `RateLimitException("Rate limit exceeded")`
  - Diger hatalar -> `ApiException("Unexpected error", statusCode)`
- RestClient `@Bean httpBinClient(RestClient.Builder builder)` olarak expose edilir

### 2.4 application.yml

```yaml
spring:
  application:
    name: demo-app

httpbin:
  base-url: https://httpbin.org
```

Mevcut `application.properties` dosyasi `application.yml`'ye donusturulur.

### 2.5 DemoAppApplication

- `@SpringBootApplication` korunur
- `@EnableResilientMethods` eklenir (retry mekanizmasi icin)

---

## 3. Feature Slice'lar

### Slice 1: `/get` Endpoint'i

**Controller:** `HttpBinController`
- `GET /get` -> httpbin.org'a `/get` cagrisi yapar
- Response body'yi String olarak dondurur

**Test:**
- MockRestServiceServer ile 200 OK happy path

**Ilgili Requirement'lar:** FR-01

---

### Slice 2: `/get/status/{code}` Endpoint'i

**Controller:** `HttpBinController`
- `GET /get/status/{code}` -> httpbin.org'a `/status/{code}` cagrisi yapar
- Basarili yanitlarda response body dondurur
- Hata yanitlari `defaultStatusHandler` tarafindan exception'a donusturulur

**Test'ler:**
- 200 happy path
- 404 -> ProblemDetail formati kontrolu (type, title, status, detail alanlari)
- 401 -> UnauthorizedException -> ProblemDetail 401
- 429 -> RateLimitException -> ProblemDetail 429
- 500 -> ApiException -> ProblemDetail 500
- Response body'de internal detail sizintisi olmadiginin dogrulanmasi (NFR-01)

**Ilgili Requirement'lar:** FR-02, FR-03, FR-04, FR-05, FR-06, FR-07, FR-12, NFR-01, NFR-02

---

### Slice 3: `/unstable` Endpoint'i

**Controller:** `HttpBinController`
- `GET /unstable` -> httpbin.org'a `/unstable` cagrisi yapar
- `@Retryable(retryFor = ApiException.class, maxAttempts = 3, backoff = @Backoff(delay = 1000, multiplier = 2))`

**Test'ler:**
- Basarili yanit testi
- Ilk cagri fail, retry'da basarili senaryosu
- 3 deneme sonrasi hala fail -> ProblemDetail doner

**Ilgili Requirement'lar:** FR-08

---

## 4. Gap Cozumleri

### 4.1 Timeout Konfigurasyonu (Gap: Yuksek Ciddiyet)
- `SimpleClientHttpRequestFactory` ile 3s connect / 5s read timeout
- Foundation Layer (2.3) icinde cozulur
- **Ilgili:** FR-11

### 4.2 Kapsamli Test Coverage (Gap: Yuksek Ciddiyet)
- Her slice kendi test'lerini icerir (yukari bakiniz)
- Ek test'ler:
  - `ApplicationTests.contextLoads()` korunur
  - Timeout davranisi testi: yavas yanit -> exception firlatilir
  - RFC 7807 format dogrulama: her hata response'unda `type`, `title`, `status`, `detail` alanlarinin varligi
- **Ilgili:** Gap "Yalnizca bir test var"

### 4.3 README ve Kod Senkronizasyonu (Gap: Orta Ciddiyet)
- README Section 11: `@EnableRetry` + `spring-boot-starter-aop` referanslari -> `@EnableResilientMethods` + `spring-resilience` olarak guncellenir
- README Section 10: timeout aciklamasi gercek implementasyonla eslestirilir
- **Ilgili:** Gap "README ve kod uyumsuz", Gap "`spring-boot-starter-aop` yok"

### 4.4 Commented-Out Code Temizligi (Gap: Dusuk Ciddiyet)
- `HttpBinController.java` ve `RestClientConfig.java`'daki yorum bloklari kaldirilir
- Egitim amacli ornekler README'nin ilgili bolumlerine tasinir
- **Ilgili:** Gap "Uretim dosyalarinda yorum satirina alinmis kod"

### 4.5 Logging (Gap: Dusuk Ciddiyet)
- Foundation Layer (2.2) icinde cozulur — GlobalExceptionHandler'a SLF4J Logger
- **Ilgili:** Gap "Hata yoneticisinde gunluk kaydi yok"

### 4.6 statusCode Getter (Gap: Dusuk Ciddiyet)
- Foundation Layer (2.1) icinde cozulur — `ApiException.getStatusCode()` eklenir, `GlobalExceptionHandler` dinamik status kullanir
- **Ilgili:** Gap "`statusCode` alani hic okunmuyor"

---

## 5. Dosya Yapisi (Hedef)

```
demo-app/
  src/main/java/org/phoenix/demoapp/
    DemoAppApplication.java                    // @SpringBootApplication + @EnableResilientMethods
    config/
      RestClientConfig.java                    // RestClient bean + timeout + defaultStatusHandler
    controller/
      HttpBinController.java                   // /get, /get/status/{code}, /unstable
    exception/
      ApiException.java                        // base exception (statusCode + getter)
      NotFoundException.java                   // 404
      UnauthorizedException.java               // 401
      RateLimitException.java                  // 429
      GlobalExceptionHandler.java              // @RestControllerAdvice + Logger
  src/main/resources/
    application.yml                            // httpbin.base-url, spring.application.name
  src/test/java/org/phoenix/demoapp/
    DemoAppApplicationTests.java               // contextLoads()
    controller/
      HttpBinControllerTest.java               // Slice 1, 2, 3 test'leri
    exception/
      GlobalExceptionHandlerTest.java          // RFC 7807 format dogrulama, timeout testi
```

---

## 6. Teknoloji ve Kisitlamalar

| Oge | Deger |
|-----|-------|
| Java | 25.0.1-tem (Eclipse Temurin via SDKMAN — `.sdkmanrc`) |
| Spring Boot | 4.0.5 |
| Spring Framework | 7.x |
| Build Tool | Maven (wrapper ile) |
| Dis API | httpbin.org |
| Test Framework | JUnit 5 + MockRestServiceServer |
| Retry | `@EnableResilientMethods` + `@Retryable` (Spring Framework 7) |
| Error Format | RFC 7807 ProblemDetail |

**Kisitlamalar:**
- httpbin.org runtime'da erisilebilir olmalidir
- Kimlik dogrulama yok — tum endpoint'ler acik
- Egitim projesi — production deployment konfigurasyonu yok
- **Java versiyonu `.sdkmanrc` ile kontrol edilir (`java=25.0.1-tem`).** Claude Code icin `.claude/settings.json` dosyasinda `JAVA_HOME` ve `PATH` ayarlanmistir — tum `./mvnw` komutlari otomatik olarak Java 25.0.1-tem ile calisir. Derleme veya test adimlarinda Java versiyonu dogrulanmalidir.

---

## 7. Basari Olcutleri

| Olcut | Dogrulama |
|-------|-----------|
| Tum HTTP hata status code'lari RFC 7807 ProblemDetail JSON olarak doner | Integration test'ler |
| Hata yanitlarinda internal detail (httpbin.org URL, class name, stack trace) sizmaz | NFR-01 test'leri |
| `/unstable` 3 retry icinde %90+ basari | Retry test'leri |
| Base URL degisikligi Java kodu degistirmeden yapilabilir | application.yml konfigurasyonu |
| Yavas API yaniti thread'i suresiz bloke etmez | Timeout testi (3s connect, 5s read) |
| Her exception tipi dogru status code ile donusturulur | Per-exception handler test'leri |

---

## 8. Requirement Mapping

| Requirement | Spec Bölümü |
|-------------|-------------|
| FR-01 | Slice 1 |
| FR-02 | Slice 2 |
| FR-03 | 2.3 (defaultStatusHandler) + Slice 2 |
| FR-04 | 2.3 (defaultStatusHandler) + Slice 2 |
| FR-05 | 2.2 (GlobalExceptionHandler) |
| FR-06 | 2.2 (GlobalExceptionHandler) |
| FR-07 | 2.2 (GlobalExceptionHandler) |
| FR-08 | Slice 3 |
| FR-09 | 2.3 + 2.4 |
| FR-10 | 2.3 |
| FR-11 | 4.1 (Timeout) |
| FR-12 | 2.1 (UnauthorizedException, RateLimitException) |
| NFR-01 | 2.2 (generic mesajlar) + Slice 2 test'leri |
| NFR-02 | 2.2 (ProblemDetail) + test'ler |
| NFR-03 | 6 (Java 25.0.1-tem via SDKMAN, Spring Boot 4.0.5) |
| NFR-04 | contextLoads() testi |
| NFR-05 | 5 (dosya yapisi — ayri paketler) |
| NFR-06 | pom.xml + mvnw |
