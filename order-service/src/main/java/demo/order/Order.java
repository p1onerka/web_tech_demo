package demo.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Order(
        UUID id,
        long productId,
        String productName,
        int quantity,
        BigDecimal totalPrice,
        String status,
        String catalogInstanceId,
        Instant createdAt
) {
}
