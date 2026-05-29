package com.unir.gateway.config;

import com.unir.gateway.filter.MethodOverrideGatewayFilterFactory;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de rutas del API Gateway para el microservicio de catálogo.
 *
 * Equivalente YAML (application.yml) al final del fichero como referencia.
 */
@Configuration
public class GatewayConfig {



    private final MethodOverrideGatewayFilterFactory methodOverrideFilter;

    public GatewayConfig(MethodOverrideGatewayFilterFactory methodOverrideFilter) {
        this.methodOverrideFilter = methodOverrideFilter;
    }

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        var b = builder.routes();
        b = addServiceRoutes(b, "catalogue", "v1/api/books/**",  "lb://catalogue-service");
        b = addServiceRoutes(b, "ORDERSMICROSERVICE",    "orders/**", "lb://ORDERSMICROSERVICE");


        return b.build();
    }
    private RouteLocatorBuilder.Builder addServiceRoutes(
            RouteLocatorBuilder.Builder builder,
            String serviceId,
            String path,
            String uri) {

        MethodOverrideGatewayFilterFactory.Config config = new MethodOverrideGatewayFilterFactory.Config();

        return builder
                .route(serviceId + "-get", r -> r
                        .path(path).and().method("GET")
                        .filters(f -> f.filter(methodOverrideFilter.apply(config)))
                        .uri(uri))
                .route(serviceId + "-post-override", r -> r
                        .path(path).and().method("POST")
                        .filters(f -> f.filter(methodOverrideFilter.apply(config)))
                        .uri(uri))
                .route(serviceId + "-native-methods", r -> r
                        .path(path).and().method("PUT", "PATCH", "DELETE")
                        .filters(f -> f.filter(methodOverrideFilter.apply(config)))
                        .uri(uri));
    }
}

