package org.phoenix.demoapp.config;

import java.io.IOException;

import org.phoenix.demoapp.exception.ApiException;
import org.phoenix.demoapp.exception.NotFoundException;
import org.phoenix.demoapp.exception.RateLimitException;
import org.phoenix.demoapp.exception.UnauthorizedException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Value("${httpbin.base-url}")
    private String baseUrl;

    @Bean
    public RestClient httpBinClient(RestClient.Builder builder) {
        return builder
                .baseUrl(baseUrl)
                .defaultStatusHandler(HttpStatusCode::isError, this::handleError)
                .build();
    }

    private void handleError(
            HttpRequest request,
            ClientHttpResponse response) throws IOException {
        int code = response.getStatusCode().value();
        throw switch (code) {
            case 404 -> new NotFoundException("Resource not found");
            case 401 -> new UnauthorizedException("Unauthorized");
            case 429 -> new RateLimitException("Rate limit exceeded");
            default -> new ApiException("Unexpected error", code);
        };
    }
}
