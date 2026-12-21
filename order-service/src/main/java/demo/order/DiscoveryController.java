package demo.order;

import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@Profile("eureka")
public class DiscoveryController {

    private final DiscoveryClient discoveryClient;
    private final CatalogProperties catalogProperties;

    public DiscoveryController(DiscoveryClient discoveryClient, CatalogProperties catalogProperties) {
        this.discoveryClient = discoveryClient;
        this.catalogProperties = catalogProperties;
    }

    @GetMapping("/discovery/catalog")
    public Map<String, Object> catalogInstances() {
        List<Map<String, Object>> instances = discoveryClient.getInstances(catalogProperties.serviceId()).stream()
                .map(this::toMap)
                .toList();
        return Map.of(
                "serviceId", catalogProperties.serviceId(),
                "instances", instances
        );
    }

    private Map<String, Object> toMap(ServiceInstance instance) {
        return Map.of(
                "instanceId", instance.getInstanceId() == null ? "" : instance.getInstanceId(),
                "host", instance.getHost(),
                "port", instance.getPort(),
                "uri", instance.getUri().toString()
        );
    }
}
