package demo.catalog;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(long productId, int requested, int available) {
        super("Insufficient stock for product %d: requested %d, available %d"
                .formatted(productId, requested, available));
    }
}
