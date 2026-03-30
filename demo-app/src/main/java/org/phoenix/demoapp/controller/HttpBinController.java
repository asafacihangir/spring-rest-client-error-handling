package org.phoenix.demoapp.controller;

import org.phoenix.demoapp.exception.ApiException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @GetMapping("/unstable")
    @Retryable(includes = ApiException.class, maxRetries = 2,
            delay = 1000, multiplier = 2)
    public String getUnstable() {
        return httpBinClient.get()
                .uri("/unstable")
                .retrieve()
                .body(String.class);
    }

    @GetMapping("/get/status/{code}")
    public String getStatusCode(@PathVariable int code) {
        return httpBinClient.get()
                .uri("/status/{code}", code)
                .retrieve()
                .body(String.class);
    }
}
