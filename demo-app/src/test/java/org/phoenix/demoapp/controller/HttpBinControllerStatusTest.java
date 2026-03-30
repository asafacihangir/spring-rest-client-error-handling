package org.phoenix.demoapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.AutoConfigureMockRestServiceServer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMockRestServiceServer
class HttpBinControllerStatusTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void statusCode200_shouldReturnOk() throws Exception {
        server.expect(requestTo("https://httpbin.org/status/200"))
                .andRespond(withSuccess("OK", MediaType.TEXT_PLAIN));

        mockMvc.perform(get("/get/status/200"))
                .andExpect(status().isOk());

        server.verify();
    }

    @Test
    void statusCode404_shouldReturnProblemDetailWith404() throws Exception {
        server.expect(requestTo("ttps://httpbin.org/status/404h"))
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
        server.expect(requestTo("https://httpbin.org/status/500"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        String responseBody = mockMvc.perform(get("/get/status/500"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(responseBody)
                .doesNotContain("httpbin.org")
                .doesNotContain("org.phoenix.demoapp")
                .doesNotContain("stackTrace");

        server.verify();
    }
}
