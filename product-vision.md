# Product Vision — Spring Boot REST Client Error Handling

## English

### Product Vision

**One-line vision statement:** A ready-to-use reference project that teaches Java developers how to handle HTTP errors properly when calling external APIs with Spring Boot's RestClient.

### Problem Statement

When Spring Boot's `RestClient` receives a 4xx or 5xx response from an external API, it throws an exception by default. This exception turns into a generic **500 Internal Server Error** with a stack trace that the caller can see. This is bad because:

1. It leaks internal details — the caller learns which third-party API you are calling behind the scenes.
2. The error response has no consistent format — client applications cannot parse it reliably.

**Evidence:** `README.md` Section 3 ("The Default Error Behavior") describes this problem directly. The `GlobalExceptionHandler.java` and custom exception classes exist specifically to solve it.

### Target Users

- **Java/Spring Boot developers** who call external HTTP APIs (REST services, third-party providers) and need a clean pattern for error handling.
- **Backend teams** building microservices that depend on downstream services and want structured, predictable error responses.
- **Learners** following Dan Vega's Spring Boot tutorial content, looking for a step-by-step guide from basic to production-ready error handling.

**Evidence:** The README is written as a tutorial with numbered steps. The package name `dev.danvega` and the progressive teaching style point to educational content aimed at Spring Boot developers.

### Core Value Proposition

This project provides a **complete, working example** that shows the full journey from naive error handling to production-quality patterns — all in one small, runnable codebase. Developers can clone it, run it, and adapt the patterns to their own projects.

### Key Capabilities (Current)

| Capability | Evidence |
|---|---|
| **External API calls via RestClient** — sends GET requests to httpbin.org | `HttpBinController.java`: `/get` and `/get/status/{code}` endpoints |
| **Centralized error handling with `defaultStatusHandler`** — one place for all HTTP error logic | `RestClientConfig.java`: builder uses `.defaultStatusHandler()` |
| **Custom exception hierarchy** — domain-specific errors (`ApiException`, `NotFoundException`) instead of generic Spring exceptions | `exception/ApiException.java`, `exception/NotFoundException.java` |
| **RFC 7807 Problem Detail responses** — structured JSON error bodies with `type`, `title`, `status`, `detail` fields | `GlobalExceptionHandler.java`: returns `ProblemDetail` objects |
| **Automatic retry with exponential backoff** — failed calls to unstable endpoints are retried up to 3 times | `HttpBinController.java`: `@Retryable` on `/unstable` endpoint |
| **Configurable base URL** — external API URL is read from `application.yml`, not hard-coded | `application.yml`: `httpbin.base-url`, `RestClientConfig.java`: `@Value` |
| **RestClient extracted as a Spring bean** — reusable, testable, and separate from controller logic | `RestClientConfig.java`: `@Bean httpBinClient(...)` |

### Future Direction (Implied)

| Direction | Evidence |
|---|---|
| **Connect and read timeouts** — the README (Section 10) documents adding `SimpleClientHttpRequestFactory` with 3s connect / 5s read timeouts, but this code is not present in `RestClientConfig.java` | README Section 10 vs. actual config file |
| **AOP dependency for retry** — the README (Section 11) says to add `spring-boot-starter-aop`, but `pom.xml` does not include it (the app uses `@EnableResilientMethods` from Spring Framework 7 instead) | README Section 11 vs. `pom.xml` and `Application.java` |
| **Additional custom exceptions** — the hierarchy (`ApiException` → `NotFoundException`) is designed for extension with more specific error types (e.g., `UnauthorizedException`, `RateLimitException`) | Architecture of `exception/` package |
| **Commented-out per-request error handling** — shows the evolution from per-request `onStatus()` to centralized handling; kept for educational comparison | `HttpBinController.java` commented blocks |

### Success Metrics (Suggested)

| Metric | Tied To |
|---|---|
| All HTTP error status codes from external APIs are returned as structured RFC 7807 `ProblemDetail` JSON — never as raw 500 stack traces | Global exception handler |
| No internal implementation details (e.g., httpbin.org URL) are exposed in error responses | Custom exception messages |
| Failed calls to unstable endpoints succeed within 3 retries at least 90% of the time | `@Retryable` configuration |
| External API base URL can be changed without modifying any Java source file | `application.yml` configuration |

---

## Türkçe

### Ürün Vizyonu

**Tek cümlelik vizyon:** Java geliştiricilerine, Spring Boot RestClient ile dış API'leri çağırırken HTTP hatalarını doğru şekilde yönetmeyi öğreten, kullanıma hazır bir referans proje.

### Problem Tanımı

Spring Boot'un `RestClient`'ı, dış bir API'den 4xx veya 5xx yanıt aldığında varsayılan olarak bir hata fırlatır. Bu hata, çağıran tarafın görebildiği genel bir **500 Internal Server Error** ve yığın izine (stack trace) dönüşür. Bu kötüdür çünkü:

1. İç detayları açığa çıkarır — çağıran taraf, arka planda hangi üçüncü parti API'yi kullandığınızı öğrenir.
2. Hata yanıtının tutarlı bir biçimi yoktur — istemci uygulamalar bunu güvenilir şekilde ayrıştıramaz.

**Kanıt:** `README.md` Bölüm 3 ("The Default Error Behavior") bu sorunu doğrudan anlatır. `GlobalExceptionHandler.java` ve özel hata sınıfları tam olarak bu sorunu çözmek için vardır.

### Hedef Kullanıcılar

- **Java/Spring Boot geliştiricileri:** Dış HTTP API'leri (REST servisleri, üçüncü parti sağlayıcılar) çağıran ve hata yönetimi için temiz bir kalıba ihtiyaç duyan geliştiriciler.
- **Backend takımları:** Alt servislere bağlı mikro servisler geliştiren ve yapılandırılmış, tahmin edilebilir hata yanıtları isteyen takımlar.
- **Öğrenenler:** Dan Vega'nın Spring Boot eğitim içeriğini takip eden, temel seviyeden üretime hazır hata yönetimine adım adım ulaşmak isteyen kişiler.

**Kanıt:** README, numaralı adımlarla bir eğitim olarak yazılmıştır. `dev.danvega` paket adı ve aşamalı öğretim tarzı, Spring Boot geliştiricilerine yönelik eğitim içeriğine işaret eder.

### Temel Değer Önerisi

Bu proje, basit hata yönetiminden üretime hazır kalıplara kadar tüm yolculuğu gösteren **eksiksiz, çalışan bir örnek** sunar — hepsi küçük, çalıştırılabilir tek bir kod tabanında. Geliştiriciler bunu klonlayabilir, çalıştırabilir ve kalıpları kendi projelerine uyarlayabilir.

### Mevcut Temel Yetenekler

| Yetenek | Kanıt |
|---|---|
| **RestClient ile dış API çağrıları** — httpbin.org'a GET istekleri gönderir | `HttpBinController.java`: `/get` ve `/get/status/{code}` uç noktaları |
| **`defaultStatusHandler` ile merkezi hata yönetimi** — tüm HTTP hata mantığı tek bir yerde | `RestClientConfig.java`: builder `.defaultStatusHandler()` kullanır |
| **Özel hata sınıfı hiyerarşisi** — genel Spring hataları yerine alana özgü hatalar (`ApiException`, `NotFoundException`) | `exception/ApiException.java`, `exception/NotFoundException.java` |
| **RFC 7807 Problem Detail yanıtları** — `type`, `title`, `status`, `detail` alanlarıyla yapılandırılmış JSON hata gövdeleri | `GlobalExceptionHandler.java`: `ProblemDetail` nesneleri döndürür |
| **Üstel geri çekilmeli otomatik yeniden deneme** — kararsız uç noktalara yapılan başarısız çağrılar 3 kez yeniden denenir | `HttpBinController.java`: `/unstable` uç noktasında `@Retryable` |
| **Yapılandırılabilir temel URL** — dış API URL'si `application.yml`'den okunur, koda gömülü değildir | `application.yml`: `httpbin.base-url`, `RestClientConfig.java`: `@Value` |
| **Spring bean olarak çıkarılmış RestClient** — yeniden kullanılabilir, test edilebilir, denetleyici mantığından ayrı | `RestClientConfig.java`: `@Bean httpBinClient(...)` |

### Gelecek Yön (İma Edilen)

| Yön | Kanıt |
|---|---|
| **Bağlantı ve okuma zaman aşımları** — README (Bölüm 10) 3sn bağlantı / 5sn okuma zaman aşımı eklemeyi anlatır, ancak bu kod `RestClientConfig.java`'da mevcut değildir | README Bölüm 10 ile gerçek yapılandırma dosyası karşılaştırması |
| **Yeniden deneme için AOP bağımlılığı** — README (Bölüm 11) `spring-boot-starter-aop` eklenmesini söyler, ancak `pom.xml` bunu içermez (uygulama bunun yerine Spring Framework 7'nin `@EnableResilientMethods` özelliğini kullanır) | README Bölüm 11 ile `pom.xml` ve `Application.java` karşılaştırması |
| **Ek özel hata sınıfları** — hiyerarşi (`ApiException` → `NotFoundException`) daha fazla özel hata türüyle genişletilmek üzere tasarlanmıştır (örn. `UnauthorizedException`, `RateLimitException`) | `exception/` paketinin mimarisi |
| **Yorum satırına alınmış istek bazlı hata yönetimi** — istek başına `onStatus()` yaklaşımından merkezi yönetime evrimi gösterir; eğitim karşılaştırması için saklanmıştır | `HttpBinController.java` yorum blokları |

### Önerilen Başarı Ölçütleri

| Ölçüt | Bağlantılı Yetenek |
|---|---|
| Dış API'lerden gelen tüm HTTP hata durum kodları, yapılandırılmış RFC 7807 `ProblemDetail` JSON olarak döndürülür — asla ham 500 yığın izi olarak değil | Global hata yöneticisi |
| Hata yanıtlarında hiçbir iç uygulama detayı (örn. httpbin.org URL'si) açığa çıkmaz | Özel hata mesajları |
| Kararsız uç noktalara yapılan başarısız çağrılar, 3 yeniden deneme içinde en az %90 oranında başarılı olur | `@Retryable` yapılandırması |
| Dış API temel URL'si, herhangi bir Java kaynak dosyasını değiştirmeden değiştirilebilir | `application.yml` yapılandırması |
