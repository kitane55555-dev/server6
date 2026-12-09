
package edu.platform.enrollment.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URI;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient catalogWebClient(
            @Value("${catalog.base-url}") String catalogBaseUrl) {
        validateBaseUrl(catalogBaseUrl, "catalog.base-url");
        return WebClient.builder()
                .baseUrl(catalogBaseUrl)
                .build();
    }

    @Bean
    public WebClient platformWebClient(
            @Value("${platform.base-url}") String platformBaseUrl) {
        validateBaseUrl(platformBaseUrl, "platform.base-url");
        return WebClient.builder()
                .baseUrl(platformBaseUrl)
                .build();
    }

    private void validateBaseUrl(String baseUrl, String propertyName) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException(
                    propertyName + " must not be empty"
            );
        }

        URI uri = URI.create(baseUrl);

        if (uri.getScheme() == null
                || (!uri.getScheme().equalsIgnoreCase("http")
                && !uri.getScheme().equalsIgnoreCase("https"))
                || uri.getHost() == null
                || uri.getHost().isBlank()) {
            throw new IllegalArgumentException(
                    propertyName + " must be a valid HTTP or HTTPS URL"
            );
        }
    }
}
