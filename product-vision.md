# Product Vision — Spring Boot REST Client Error Handling


- In this project, we built a demo Spring Boot application that shows how to properly handle errors when calling external APIs using RestClient. Instead of letting raw 500 errors and stack traces leak to the user, we created a      
custom exception hierarchy, a global exception handler that returns clean RFC 7807 ProblemDetail JSON responses, and a centralized error handling configuration. We also added automatic retry with exponential backoff using Spring  
Framework 7's native resilience features. The main takeaway: when your app calls another service and something goes wrong, catch the error early, wrap it in a meaningful exception, and return a structured response — never expose  
your internals.


## Bu Proje Ne Yapıyor?

Bu proje, **Spring Boot** ile dış API'lere (yani başka sunuculara) HTTP isteği gönderdiğimizde **hataları nasıl düzgün yöneteceğimizi** gösteren bir **örnek uygulama** (demo app).

Uygulama, `httpbin.org` adlı bir test API'sine istekler gönderiyor ve gelen hata yanıtlarını (404, 401, 429, 500 gibi) düzgün bir şekilde yakalayıp kullanıcıya anlamlı mesajlar dönüyor.

---

## Hangi Problemi Çözüyor?

Normalde Spring Boot'un `RestClient`'ı bir dış API'den hata alınca ne yapıyor biliyor musun? Direkt **500 Internal Server Error** fırlatıyor ve içinde bir sürü teknik detay (stack trace) gösteriyor. Bu çok kötü çünkü:

1. **İç detaylar açığa çıkıyor** — Kullanıcı, senin arka planda hangi servisi çağırdığını görebiliyor.
2. **Hata mesajları düzensiz** — Her hata farklı formatta geliyor, client uygulamalar bunu düzgün okuyamıyor.

Bu proje, bu sorunu **RFC 7807 ProblemDetail** standardıyla çözüyor — yani her hata, temiz ve tutarlı bir JSON formatında dönüyor.

---

## Şu An Ne Üzerinde Çalışıyoruz?

Şu ana kadar tamamlanan işler:

- **Custom exception sınıfları** — `ApiException`, `NotFoundException`, `UnauthorizedException`, `RateLimitException`
- **Global exception handler** — Tüm hataları tek bir yerde yakalayıp ProblemDetail formatında dönen yapı
- **RestClient config** — Merkezi error handling ile yapılandırılmış HTTP client
- **Retry mekanizması** — Kararsız endpoint'lere otomatik yeniden deneme (exponential backoff ile)
- **Spring Framework 7'nin native resilience** özelliğine geçiş (`@Retryable`)

---

## Hedefimiz Ne?

**Kullanıma hazır bir referans proje** oluşturmak. Yani bir Java geliştirici bu projeyi klonlasın, çalıştırsın ve kendi projesine "aa, hata yönetimi böyle yapılıyormuş" deyip aynı pattern'leri uygulayabilsin.

---

## Bu İşten Ne Öğreniyoruz?

1. **RestClient ile merkezi error handling** nasıl yapılır (`defaultStatusHandler`)
2. **Custom exception hierarchy** tasarlama — genel hatalar yerine anlamlı, özel hata sınıfları oluşturma
3. **RFC 7807 ProblemDetail** standardı — API'lerden dönen hataları dünya standardında formatlama
4. **Retry pattern** — Başarısız istekleri otomatik tekrarlama stratejisi (exponential backoff)
5. **Spring Framework 7'nin yeni özellikleri** — Native resilience desteği, external library'ye ihtiyaç kalmadan retry yapabilme

Kısacası: **"Dış API çağrılarında hata olunca panik yapma, düzgün yakala ve kullanıcıya temiz bir mesaj dön"** felsefesini öğreniyoruz.


In this project, we built a demo Spring Boot application that shows how to properly handle errors when calling external APIs using RestClient. Instead of letting raw 500 errors and stack traces leak to the user, we created a      
custom exception hierarchy, a global exception handler that returns clean RFC 7807 ProblemDetail JSON responses, and a centralized error handling configuration. We also added automatic retry with exponential backoff using Spring  
Framework 7's native resilience features. The main takeaway: when your app calls another service and something goes wrong, catch the error early, wrap it in a meaningful exception, and return a structured response — never expose  
your internals. 
