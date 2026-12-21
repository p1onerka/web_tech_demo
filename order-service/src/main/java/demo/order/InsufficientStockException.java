package demo.order;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(long productId, int quantity) {
        super("Insufficient stock for product %d, quantity %d".formatted(productId, quantity));
    }
}
