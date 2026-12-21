package demo.catalog;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CatalogInventory {

    private final CatalogProperties properties;
    private final CatalogChaos chaos;
    private final Map<Long, StoredProduct> products = new ConcurrentHashMap<>();

    public CatalogInventory(CatalogProperties properties, CatalogChaos chaos) {
        this.properties = properties;
        this.chaos = chaos;
        products.put(1L, new StoredProduct(1L, "Keyboard", new BigDecimal("49.90"), 20));
        products.put(2L, new StoredProduct(2L, "Mouse", new BigDecimal("19.90"), 35));
        products.put(3L, new StoredProduct(3L, "Monitor", new BigDecimal("199.00"), 8));
    }

    public List<Product> findAll() {
        simulateWork();
        return products.values().stream()
                .sorted(Comparator.comparingLong(StoredProduct::id))
                .map(this::toProduct)
                .toList();
    }

    public Product findById(long productId) {
        simulateWork();
        return toProduct(requireProduct(productId));
    }

    public synchronized ReserveResponse reserve(long productId, int quantity) {
        simulateWork();
        StoredProduct product = requireProduct(productId);
        if (product.stock < quantity) {
            throw new InsufficientStockException(productId, quantity, product.stock);
        }
        product.stock -= quantity;
        return new ReserveResponse(
                product.id,
                product.name,
                quantity,
                product.stock,
                product.price,
                properties.instanceId()
        );
    }

    private StoredProduct requireProduct(long productId) {
        StoredProduct product = products.get(productId);
        if (product == null) {
            throw new ProductNotFoundException(productId);
        }
        return product;
    }

    private Product toProduct(StoredProduct product) {
        return new Product(
                product.id,
                product.name,
                product.price,
                product.stock,
                properties.instanceId()
        );
    }

    private void simulateWork() {
        if (chaos.failing()) {
            throw new CatalogForcedFailureException(properties.instanceId());
        }
        long delayMs = chaos.delayMs();
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Catalog delay interrupted", ex);
        }
    }

    private static final class StoredProduct {
        private final long id;
        private final String name;
        private final BigDecimal price;
        private int stock;

        private StoredProduct(long id, String name, BigDecimal price, int stock) {
            this.id = id;
            this.name = name;
            this.price = price;
            this.stock = stock;
        }

        private long id() {
            return id;
        }
    }
}
