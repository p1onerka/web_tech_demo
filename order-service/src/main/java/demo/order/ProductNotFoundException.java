package demo.order;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(long productId) {
        super("Product not found: " + productId);
    }
}
