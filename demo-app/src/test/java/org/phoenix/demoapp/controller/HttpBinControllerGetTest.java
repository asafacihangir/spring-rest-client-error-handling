package org.phoenix.demoapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureMockRestServiceServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @SpringBootTest → Tüm Spring uygulamasını ayağa kaldırır (tam entegrasyon testi)
// @AutoConfigureMockMvc → MockMvc'yi otomatik yapılandırır (endpoint'lere sahte istek atmak için)
// @AutoConfigureMockRestServiceServer → MockRestServiceServer'ı otomatik yapılandırır
//   (dış API'yi taklit etmek için — gerçek httpbin.org'a istek atmadan test yapmamızı sağlar)
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMockRestServiceServer
class HttpBinControllerGetTest {

    // Uygulamamızın endpoint'lerine sahte HTTP istekleri göndermek için kullanılır
    @Autowired
    private MockMvc mockMvc;

    // Dış API'yi (httpbin.org) taklit eden sahte sunucu
    // Gerçek internete bağımlı olmadan test yapmamızı sağlar
    @Autowired
    private MockRestServiceServer server;

    @Test
    void get_shouldReturnResponseBody() throws Exception {
        // 1. Sahte sunucuyu hazırla:
        //    httpbin.org/get adresine istek geldiğinde {"origin":"1.2.3.4"} yanıtını dön
        server.expect(requestTo("https://httpbin.org/get"))
                .andRespond(withSuccess("{\"origin\":\"1.2.3.4\"}", MediaType.APPLICATION_JSON));

        // 2. Kendi endpoint'imize (/get) istek at ve sonuçları kontrol et:
        //    - HTTP 200 OK döndü mü?
        //    - Yanıt gövdesi beklenen JSON mi?
        mockMvc.perform(get("/get"))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"origin\":\"1.2.3.4\"}"));

        // 3. Sahte sunucuya gerçekten istek gitti mi? (Beklenen tüm istekler yapıldı mı?)
        server.verify();
    }
}
