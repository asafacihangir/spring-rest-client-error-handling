# Requirements Document — Spring Boot REST Client Error Handling

## English

---

### Functional Requirements

| ID | Requirement | Priority | Status | Evidence |
|----|------------|----------|--------|----------|
| FR-01 | The application must forward GET requests to the external httpbin.org API at the `/get` endpoint and return the response body as a string. | Must | Implemented | `HttpBinController.java` — `get()` method |
| FR-02 | The application must accept a status code as a path variable at `/get/status/{code}` and send that code to httpbin.org's `/status/{code}` endpoint. | Must | Implemented | `HttpBinController.java` — `getStatusCode()` method |
| FR-03 | When the external API returns a 404 status code, the application must throw a `NotFoundException` with the message "Resource not found". | Must | Implemented | `RestClientConfig.java` — `defaultStatusHandler` checks for `HttpStatus.NOT_FOUND` |
| FR-04 | When the external API returns any error status code other than 404, the application must throw an `ApiException` with the message "Unexpected error" and the original status code. | Must | Implemented | `RestClientConfig.java` — `defaultStatusHandler` fallback logic |
| FR-05 | All unhandled `HttpStatusCodeException` errors must be caught and returned as RFC 7807 `ProblemDetail` JSON responses with the correct status code and message. | Must | Implemented | `GlobalExceptionHandler.java` — `handle()` method |
| FR-06 | `NotFoundException` errors must be caught and returned as `ProblemDetail` responses with HTTP 404 status. | Must | Implemented | `GlobalExceptionHandler.java` — `handleNotFound()` method |
| FR-07 | `ApiException` errors must be caught and returned as `ProblemDetail` responses with HTTP 502 (Bad Gateway) status. | Must | Implemented | `GlobalExceptionHandler.java` — `handleApiError()` method |
| FR-08 | The `/unstable` endpoint must call httpbin.org's `/unstable` path and automatically retry up to 3 times with exponential backoff (starting at 1 second, multiplier of 2) when an `ApiException` is thrown. | Must | Implemented | `HttpBinController.java` — `@Retryable` annotation on `getUnstable()` |
| FR-09 | The application must read the external API base URL from `application.yml` configuration property `httpbin.base-url`. | Must | Implemented | `application.yml` and `RestClientConfig.java` — `@Value("${httpbin.base-url}")` |
| FR-10 | The RestClient must be created as a Spring-managed bean in a `@Configuration` class, separate from any controller. | Should | Implemented | `RestClientConfig.java` — `@Bean httpBinClient(...)` |
| FR-11 | The application should set connect and read timeouts on the RestClient to prevent hanging on slow or unresponsive external APIs. | Should | Not Implemented | README Section 10 describes this, but `RestClientConfig.java` does not include `SimpleClientHttpRequestFactory` with timeouts |
| FR-12 | The application could support additional custom exception types (e.g., `UnauthorizedException`, `RateLimitException`) for more specific error handling. | Could | Not Implemented | The `exception/` package architecture supports extension but no additional types exist |

### Non-Functional Requirements

| ID | Requirement | Priority | Status | Evidence |
|----|------------|----------|--------|----------|
| NFR-01 | Error responses must never expose internal implementation details such as the downstream API URL, class names, or stack traces. | Must | Implemented | Custom exception messages use generic text ("Resource not found", "Unexpected error") instead of URL details |
| NFR-02 | All error responses must follow the RFC 7807 Problem Detail format with `type`, `title`, `status`, and `detail` fields. | Must | Implemented | `GlobalExceptionHandler.java` returns `ProblemDetail` objects |
| NFR-03 | The application must build and run on Java 25 with Spring Boot 4.0.4. | Must | Implemented | `pom.xml` — `<java.version>25</java.version>`, parent version `4.0.4` |
| NFR-04 | The Spring application context must load successfully without errors. | Must | Implemented | `ApplicationTests.java` — `contextLoads()` test |
| NFR-05 | The codebase should follow a clean separation of concerns: controllers handle routing, configuration handles client setup, exception classes define error types, and the global handler maps errors to responses. | Should | Implemented | Four distinct files: `HttpBinController`, `RestClientConfig`, `exception/*`, `GlobalExceptionHandler` |
| NFR-06 | The project should use Maven as the build tool with the Maven Wrapper included for reproducible builds. | Should | Implemented | `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` |

### Constraints

- **External API dependency:** The application depends on `httpbin.org` being available at runtime. If httpbin.org is down, all endpoints that call it will fail.
- **Java 25 requirement:** The project targets Java 25, which limits the developer audience to those with access to this JDK version.
- **Spring Boot 4.0.4 / Spring Framework 7:** Uses cutting-edge framework versions (`@EnableResilientMethods`, `spring-boot-starter-restclient`). These may not be available in older environments.
- **No authentication:** The application has no security layer. All endpoints are open to anyone.
- **Tutorial scope:** This is a teaching project, not a production application. It has no database, no business domain logic, and no deployment configuration.

### Dependencies

| Dependency | Version | Purpose |
|---|---|---|
| `spring-boot-starter-webmvc` | 4.0.4 (managed) | Web server and REST controller support |
| `spring-boot-starter-restclient` | 4.0.4 (managed) | RestClient HTTP client |
| `spring-boot-restclient-test` | 4.0.4 (managed) | Testing utilities for RestClient |
| `spring-boot-starter-webmvc-test` | 4.0.4 (managed) | Web layer testing utilities |
| **External service:** httpbin.org | N/A | Target API for all outbound HTTP calls |
| Java JDK | 25 | Runtime platform |
| Maven | 3.x (via wrapper) | Build tool |

### Gaps & Risks

| Gap/Risk | Severity | Recommendation |
|----------|----------|----------------|
| **No timeouts configured** — README describes adding connect (3s) and read (5s) timeouts, but `RestClientConfig.java` does not include them. A slow external API will block threads indefinitely. | High | Add `SimpleClientHttpRequestFactory` with timeout settings to `RestClientConfig.java`, as described in README Section 10. |
| **Only one test exists** — `ApplicationTests.contextLoads()` only checks that the Spring context starts. No endpoint behavior, error handling, or retry logic is tested. | High | Add integration tests for `/get`, `/get/status/{code}` with various status codes (200, 404, 500), and `/unstable` retry behavior. |
| **README and code are out of sync** — README Section 11 says to use `@EnableRetry` and `spring-boot-starter-aop`, but the actual code uses `@EnableResilientMethods` from Spring Framework 7. The README should be updated to match the actual implementation. | Medium | Update README Section 11 to reflect the `@EnableResilientMethods` approach and the `spring-resilience` annotations. |
| **No `spring-boot-starter-aop` in pom.xml** — README says this dependency is needed for retry, but it is not in `pom.xml`. The retry mechanism works through `@EnableResilientMethods` instead. | Medium | Either add the dependency if it is truly needed, or update the README to remove the AOP reference. |
| **`statusCode` field in `ApiException` is never read** — The field is stored but has no getter and is not used by `GlobalExceptionHandler`. The handler always returns a fixed 502 for any `ApiException`. | Low | Add a `getStatusCode()` method to `ApiException` and use it in `GlobalExceptionHandler.handleApiError()` to return the actual status instead of always 502. |
| **No logging in error handler** — `GlobalExceptionHandler` does not log caught exceptions. In production, unlogged errors make debugging difficult. | Low | Add `Logger` to `GlobalExceptionHandler` and log each caught exception at appropriate levels (WARN for 4xx, ERROR for 5xx). |
| **Commented-out code in production files** — `HttpBinController.java` and `RestClientConfig.java` contain large blocks of commented-out code. | Low | Move commented examples to the README or a separate `examples/` directory to keep source files clean. |

---

## Türkçe

---

### İşlevsel Gereksinimler

| Kimlik | Gereksinim | Öncelik | Durum | Kanıt |
|--------|-----------|---------|-------|-------|
| FR-01 | Uygulama, `/get` uç noktasında dış httpbin.org API'sine GET isteklerini iletmeli ve yanıt gövdesini metin olarak döndürmelidir. | Zorunlu | Uygulandı | `HttpBinController.java` — `get()` metodu |
| FR-02 | Uygulama, `/get/status/{code}` adresinde yol değişkeni olarak bir durum kodu kabul etmeli ve bu kodu httpbin.org'un `/status/{code}` uç noktasına göndermelidir. | Zorunlu | Uygulandı | `HttpBinController.java` — `getStatusCode()` metodu |
| FR-03 | Dış API 404 durum kodu döndürdüğünde, uygulama "Resource not found" mesajıyla bir `NotFoundException` fırlatmalıdır. | Zorunlu | Uygulandı | `RestClientConfig.java` — `defaultStatusHandler` `HttpStatus.NOT_FOUND` kontrolü |
| FR-04 | Dış API 404 dışında herhangi bir hata durum kodu döndürdüğünde, uygulama "Unexpected error" mesajı ve orijinal durum koduyla bir `ApiException` fırlatmalıdır. | Zorunlu | Uygulandı | `RestClientConfig.java` — `defaultStatusHandler` yedek mantığı |
| FR-05 | Yakalanmamış tüm `HttpStatusCodeException` hataları, doğru durum kodu ve mesajla RFC 7807 `ProblemDetail` JSON yanıtları olarak yakalanmalı ve döndürülmelidir. | Zorunlu | Uygulandı | `GlobalExceptionHandler.java` — `handle()` metodu |
| FR-06 | `NotFoundException` hataları, HTTP 404 durumuyla `ProblemDetail` yanıtları olarak yakalanmalı ve döndürülmelidir. | Zorunlu | Uygulandı | `GlobalExceptionHandler.java` — `handleNotFound()` metodu |
| FR-07 | `ApiException` hataları, HTTP 502 (Bad Gateway) durumuyla `ProblemDetail` yanıtları olarak yakalanmalı ve döndürülmelidir. | Zorunlu | Uygulandı | `GlobalExceptionHandler.java` — `handleApiError()` metodu |
| FR-08 | `/unstable` uç noktası, httpbin.org'un `/unstable` yolunu çağırmalı ve `ApiException` fırlatıldığında üstel geri çekilmeyle (1 saniyeden başlayan, çarpan 2) otomatik olarak 3 kez yeniden denemelidir. | Zorunlu | Uygulandı | `HttpBinController.java` — `getUnstable()` üzerinde `@Retryable` açıklaması |
| FR-09 | Uygulama, dış API temel URL'sini `application.yml` yapılandırma özelliği `httpbin.base-url`'den okumalıdır. | Zorunlu | Uygulandı | `application.yml` ve `RestClientConfig.java` — `@Value("${httpbin.base-url}")` |
| FR-10 | RestClient, herhangi bir denetleyiciden ayrı olarak bir `@Configuration` sınıfında Spring tarafından yönetilen bir bean olarak oluşturulmalıdır. | Önerilir | Uygulandı | `RestClientConfig.java` — `@Bean httpBinClient(...)` |
| FR-11 | Uygulama, yavaş veya yanıt vermeyen dış API'lerde takılmayı önlemek için RestClient üzerinde bağlantı ve okuma zaman aşımları ayarlamalıdır. | Önerilir | Uygulanmadı | README Bölüm 10 bunu anlatır, ancak `RestClientConfig.java` zaman aşımlı `SimpleClientHttpRequestFactory` içermez |
| FR-12 | Uygulama, daha ayrıntılı hata yönetimi için ek özel hata türlerini (örn. `UnauthorizedException`, `RateLimitException`) destekleyebilir. | İsteğe Bağlı | Uygulanmadı | `exception/` paket mimarisi genişlemeyi destekler ancak ek türler yoktur |

### İşlevsel Olmayan Gereksinimler

| Kimlik | Gereksinim | Öncelik | Durum | Kanıt |
|--------|-----------|---------|-------|-------|
| NFR-01 | Hata yanıtları, alt API URL'si, sınıf adları veya yığın izleri gibi iç uygulama detaylarını asla açığa çıkarmamalıdır. | Zorunlu | Uygulandı | Özel hata mesajları URL detayları yerine genel metin kullanır ("Resource not found", "Unexpected error") |
| NFR-02 | Tüm hata yanıtları `type`, `title`, `status` ve `detail` alanlarıyla RFC 7807 Problem Detail biçimini takip etmelidir. | Zorunlu | Uygulandı | `GlobalExceptionHandler.java` `ProblemDetail` nesneleri döndürür |
| NFR-03 | Uygulama, Java 25 ve Spring Boot 4.0.4 üzerinde derlenip çalışmalıdır. | Zorunlu | Uygulandı | `pom.xml` — `<java.version>25</java.version>`, üst sürüm `4.0.4` |
| NFR-04 | Spring uygulama bağlamı hatasız olarak yüklenmelidir. | Zorunlu | Uygulandı | `ApplicationTests.java` — `contextLoads()` testi |
| NFR-05 | Kod tabanı temiz bir sorumluluk ayrımı takip etmelidir: denetleyiciler yönlendirmeyi, yapılandırma istemci kurulumunu, hata sınıfları hata türlerini ve global yönetici hataları yanıtlara eşlemeyi üstlenir. | Önerilir | Uygulandı | Dört ayrı dosya: `HttpBinController`, `RestClientConfig`, `exception/*`, `GlobalExceptionHandler` |
| NFR-06 | Proje, tekrarlanabilir derlemeler için Maven Wrapper dahil olarak Maven'ı derleme aracı olarak kullanmalıdır. | Önerilir | Uygulandı | `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` |

### Kısıtlamalar

- **Dış API bağımlılığı:** Uygulama, çalışma zamanında `httpbin.org`'un erişilebilir olmasına bağlıdır. httpbin.org çöktüğünde, onu çağıran tüm uç noktalar başarısız olur.
- **Java 25 gereksinimi:** Proje Java 25'i hedefler, bu da geliştirici kitlesini bu JDK sürümüne erişimi olanlarla sınırlar.
- **Spring Boot 4.0.4 / Spring Framework 7:** En yeni çerçeve sürümlerini kullanır (`@EnableResilientMethods`, `spring-boot-starter-restclient`). Bunlar eski ortamlarda bulunmayabilir.
- **Kimlik doğrulama yok:** Uygulamanın güvenlik katmanı yoktur. Tüm uç noktalar herkese açıktır.
- **Eğitim kapsamı:** Bu bir öğretme projesidir, üretim uygulaması değildir. Veritabanı, iş alanı mantığı ve dağıtım yapılandırması yoktur.

### Bağımlılıklar

| Bağımlılık | Sürüm | Amaç |
|---|---|---|
| `spring-boot-starter-webmvc` | 4.0.4 (yönetilen) | Web sunucusu ve REST denetleyici desteği |
| `spring-boot-starter-restclient` | 4.0.4 (yönetilen) | RestClient HTTP istemcisi |
| `spring-boot-restclient-test` | 4.0.4 (yönetilen) | RestClient için test araçları |
| `spring-boot-starter-webmvc-test` | 4.0.4 (yönetilen) | Web katmanı test araçları |
| **Dış servis:** httpbin.org | Yok | Tüm dış HTTP çağrıları için hedef API |
| Java JDK | 25 | Çalışma platformu |
| Maven | 3.x (wrapper ile) | Derleme aracı |

### Eksiklikler ve Riskler

| Eksiklik/Risk | Ciddiyet | Öneri |
|---------------|----------|-------|
| **Zaman aşımı yapılandırılmamış** — README bağlantı (3sn) ve okuma (5sn) zaman aşımı eklemeyi anlatır, ancak `RestClientConfig.java` bunları içermez. Yavaş bir dış API iş parçacıklarını süresiz olarak bloke eder. | Yüksek | README Bölüm 10'da anlatıldığı gibi `RestClientConfig.java`'ya zaman aşımı ayarlarıyla `SimpleClientHttpRequestFactory` ekleyin. |
| **Yalnızca bir test var** — `ApplicationTests.contextLoads()` sadece Spring bağlamının başladığını kontrol eder. Uç nokta davranışı, hata yönetimi veya yeniden deneme mantığı test edilmez. | Yüksek | `/get`, çeşitli durum kodlarıyla (200, 404, 500) `/get/status/{code}` ve `/unstable` yeniden deneme davranışı için entegrasyon testleri ekleyin. |
| **README ve kod uyumsuz** — README Bölüm 11 `@EnableRetry` ve `spring-boot-starter-aop` kullanmayı söyler, ancak gerçek kod Spring Framework 7'den `@EnableResilientMethods` kullanır. README gerçek uygulamaya göre güncellenmelidir. | Orta | README Bölüm 11'i `@EnableResilientMethods` yaklaşımını ve `spring-resilience` açıklamalarını yansıtacak şekilde güncelleyin. |
| **`pom.xml`'de `spring-boot-starter-aop` yok** — README bu bağımlılığın yeniden deneme için gerekli olduğunu söyler, ancak `pom.xml`'de yoktur. Yeniden deneme mekanizması bunun yerine `@EnableResilientMethods` ile çalışır. | Orta | Bağımlılık gerçekten gerekliyse ekleyin, yoksa AOP referansını kaldırmak için README'yi güncelleyin. |
| **`ApiException`'daki `statusCode` alanı hiç okunmuyor** — Alan saklanır ancak getter'ı yoktur ve `GlobalExceptionHandler` tarafından kullanılmaz. Yönetici her `ApiException` için sabit 502 döndürür. | Düşük | `ApiException`'a bir `getStatusCode()` metodu ekleyin ve `GlobalExceptionHandler.handleApiError()`'da her zaman 502 yerine gerçek durumu döndürmek için kullanın. |
| **Hata yöneticisinde günlük kaydı yok** — `GlobalExceptionHandler` yakalanan hataları günlüğe kaydetmez. Üretimde günlüğe kaydedilmeyen hatalar hata ayıklamayı zorlaştırır. | Düşük | `GlobalExceptionHandler`'a `Logger` ekleyin ve yakalanan her hatayı uygun seviyelerde günlüğe kaydedin (4xx için WARN, 5xx için ERROR). |
| **Üretim dosyalarında yorum satırına alınmış kod** — `HttpBinController.java` ve `RestClientConfig.java` büyük yorum blokları içerir. | Düşük | Yorum satırındaki örnekleri README'ye veya ayrı bir `examples/` dizinine taşıyarak kaynak dosyaları temiz tutun. |
