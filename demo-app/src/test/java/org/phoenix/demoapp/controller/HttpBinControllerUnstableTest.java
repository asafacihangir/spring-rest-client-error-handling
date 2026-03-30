package org.phoenix.demoapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureMockRestServiceServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Bu test sınıfı, /unstable endpoint'inin retry (yeniden deneme) mekanizmasını test eder.
// Kararsız bir dış API çağrısında hata alındığında, uygulamamızın otomatik olarak
// tekrar denemesini ve sonunda ya başarılı olmasını ya da düzgün hata dönmesini doğrular.
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMockRestServiceServer
class HttpBinControllerUnstableTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MockRestServiceServer server;

    // Senaryo 1: Dış API ilk denemede başarılı yanıt dönerse, sonuç direkt gelir
    @Test
    void unstable_shouldReturnResponseOnSuccess() throws Exception {
        // Sahte sunucu: httpbin.org/unstable'a istek gelince başarılı yanıt dön
        server.expect(requestTo("https://httpbin.org/unstable"))
                .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        // Kendi endpoint'imize istek at → 200 OK ve doğru JSON dönmeli
        mockMvc.perform(get("/unstable"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"ok\"}"));

        server.verify();
    }

    // Senaryo 2: İlk deneme başarısız (500), ikinci deneme başarılı
    // Retry mekanizması sayesinde kullanıcı hatayı görmez, ikinci denemede başarılı sonuç alır
    @Test
    void unstable_shouldRetryAndSucceedOnSecondAttempt() throws Exception {
        // İlk istek: 500 Internal Server Error dön (başarısız)
        server.expect(ExpectedCount.once(), requestTo("https://httpbin.org/unstable"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        // İkinci istek: başarılı yanıt dön (retry sonrası)
        server.expect(ExpectedCount.once(), requestTo("https://httpbin.org/unstable"))
                .andRespond(withSuccess("{\"status\":\"ok\"}", MediaType.APPLICATION_JSON));

        // Sonuç yine 200 OK olmalı — retry arka planda çalıştı
        mockMvc.perform(get("/unstable"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"ok\"}"));

        server.verify();
    }

    // Senaryo 3: Tüm denemeler (3 kez) başarısız olursa, RFC 7807 ProblemDetail hatası dön
    // Bu, retry mekanizmasının sonsuz döngüye girmediğini ve sonunda düzgün hata döndüğünü doğrular
    @Test
    void unstable_shouldReturnProblemDetailAfterAllRetriesExhausted() throws Exception {
        // 3 istek de 500 dönecek — tüm retry denemeleri başarısız
        server.expect(ExpectedCount.times(3), requestTo("https://httpbin.org/unstable"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        // Sonuç: 500 hatası + ProblemDetail formatında yapılandırılmış JSON yanıtı
        mockMvc.perform(get("/unstable"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").exists());

        server.verify();
    }
}
