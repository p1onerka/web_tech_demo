package demo.catalog;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "demo")
public record CatalogProperties(
        String instanceId,
        long delayMs
) {
}
