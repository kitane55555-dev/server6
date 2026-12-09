package edu.platform.enrollment.config;

import edu.platform.enrollment.client.CatalogClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class CatalogHttpClientConfig {

    @Bean
    public CatalogClient catalogClient(
            @Qualifier("catalogWebClient") WebClient catalogWebClient) {

        HttpServiceProxyFactory factory =
                HttpServiceProxyFactory
                        .builderFor(
                                WebClientAdapter.create(catalogWebClient)
                        )
                        .build();

        return factory.createClient(CatalogClient.class);
    }
}