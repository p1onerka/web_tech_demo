package demo.order;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "demo.catalog")
public record CatalogProperties(
        String baseUrl,
        String serviceId
) {
}
