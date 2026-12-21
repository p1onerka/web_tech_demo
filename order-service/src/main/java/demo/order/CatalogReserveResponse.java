package demo.order;

import java.math.BigDecimal;

public record CatalogReserveResponse(
        long productId,
        String productName,
        int reserved,
        int remainingStock,
        BigDecimal unitPrice,
        String instanceId
) {
}
