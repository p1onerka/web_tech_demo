package demo.catalog;

import java.math.BigDecimal;

public record ReserveResponse(
        long productId,
        String productName,
        int reserved,
        int remainingStock,
        BigDecimal unitPrice,
        String instanceId
) {
}
