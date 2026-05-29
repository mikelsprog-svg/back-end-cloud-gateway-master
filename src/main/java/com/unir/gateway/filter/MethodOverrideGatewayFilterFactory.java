package com.unir.gateway.filter;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;


@Component
public class MethodOverrideGatewayFilterFactory
        extends AbstractGatewayFilterFactory<MethodOverrideGatewayFilterFactory.Config> {

    public static final String METHOD_OVERRIDE_HEADER = "X-HTTP-Method-Override";
    public static final String METHOD_OVERRIDE_PARAM  = "_method";

    public MethodOverrideGatewayFilterFactory() {
        super(Config.class);
    }

    @Override
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            // Solo actuamos si la petición entrante es POST
            if (!HttpMethod.POST.equals(request.getMethod())) {
                return chain.filter(exchange);
            }

            // 1) Intentar leer el método real desde el header
            String overrideValue = request.getHeaders().getFirst(METHOD_OVERRIDE_HEADER);

            // 2) Si no hay header, intentar con query param
            if (overrideValue == null || overrideValue.isBlank()) {
                overrideValue = request.getQueryParams().getFirst(METHOD_OVERRIDE_PARAM);
            }

            if (overrideValue == null || overrideValue.isBlank()) {
                // Sin indicación de override → dejar pasar como POST normal
                return chain.filter(exchange);
            }

            final HttpMethod targetMethod;
            try {
                targetMethod = HttpMethod.valueOf(overrideValue.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Método desconocido → dejar pasar como POST
                return chain.filter(exchange);
            }

            // Métodos permitidos para override (ajusta según tu política)
            if (!config.getAllowedMethods().contains(targetMethod)) {
                return chain.filter(exchange);
            }

            // Mutar la request con el método real
            ServerHttpRequest mutatedRequest = request.mutate()
                    .method(targetMethod)
                    // Eliminar el header de override para que no llegue al microservicio
                    .headers(headers -> headers.remove(METHOD_OVERRIDE_HEADER))
                    .build();

            ServerWebExchange mutatedExchange = exchange.mutate()
                    .request(mutatedRequest)
                    .build();

            return chain.filter(mutatedExchange);
        };
    }

    public static class Config {
        /**
         * Lista de métodos HTTP que se permiten como destino del override.
         * Por defecto: GET, PUT, PATCH, DELETE.
         */
        private java.util.List<HttpMethod> allowedMethods = java.util.List.of(
                HttpMethod.GET,
                HttpMethod.PUT,
                HttpMethod.PATCH,
                HttpMethod.DELETE
        );

        public java.util.List<HttpMethod> getAllowedMethods() {
            return allowedMethods;
        }

        public void setAllowedMethods(java.util.List<HttpMethod> allowedMethods) {
            this.allowedMethods = allowedMethods;
        }
    }
}
