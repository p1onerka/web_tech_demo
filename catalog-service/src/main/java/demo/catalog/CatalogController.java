package demo.catalog;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping
public class CatalogController {

    private static final Logger log = LoggerFactory.getLogger(CatalogController.class);

    private final CatalogInventory inventory;
    private final CatalogProperties properties;

    public CatalogController(CatalogInventory inventory, CatalogProperties properties) {
        this.inventory = inventory;
        this.properties = properties;
    }

    @GetMapping("/")
    public Map<String, String> index() {
        return Map.of(
                "service", "catalog-service",
                "instanceId", properties.instanceId()
        );
    }

    @GetMapping("/products")
    public List<Product> products() {
        log.info("Listing products on {}", properties.instanceId());
        return inventory.findAll();
    }

    @GetMapping("/products/{id}")
    public Product product(@PathVariable long id) {
        log.info("Fetching product {} on {}", id, properties.instanceId());
        return inventory.findById(id);
    }

    @PostMapping("/products/{id}/reserve")
    public ReserveResponse reserve(@PathVariable long id, @Valid @RequestBody ReserveRequest request) {
        log.info("Reserving {} of product {} on {}", request.quantity(), id, properties.instanceId());
        return inventory.reserve(id, request.quantity());
    }
}
