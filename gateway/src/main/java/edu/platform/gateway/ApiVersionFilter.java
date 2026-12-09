package edu.platform.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class ApiVersionFilter implements org.springframework.cloud.gateway.filter.GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(
            ServerWebExchange exchange,
            GatewayFilterChain chain) {

        String apiVersion =
                exchange.getRequest()
                        .getHeaders()
                        .getFirst("API-Version");

        ServerWebExchange modifiedExchange =
                exchange.mutate()
                        .request(request -> {

                            if (apiVersion != null
                                    && !apiVersion.isBlank()) {

                                request.headers(headers ->
                                        headers.set(
                                                "API-Version",
                                                apiVersion
                                        )
                                );
                            }
                        })
                        .build();

        return chain.filter(modifiedExchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}