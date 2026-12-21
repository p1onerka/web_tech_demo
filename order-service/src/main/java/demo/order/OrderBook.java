package demo.order;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OrderBook {

    private final CatalogClient catalogClient;
    private final Map<UUID, Order> orders = new ConcurrentHashMap<>();

    public OrderBook(CatalogClient catalogClient) {
        this.catalogClient = catalogClient;
    }

    public Order create(CreateOrderRequest request) {
        CatalogReserveResponse reservation = catalogClient.reserve(request.productId(), request.quantity());

        Order order = new Order(
                UUID.randomUUID(),
                reservation.productId(),
                reservation.productName(),
                reservation.reserved(),
                reservation.unitPrice().multiply(BigDecimal.valueOf(reservation.reserved())),
                "CREATED",
                reservation.instanceId(),
                Instant.now()
        );
        orders.put(order.id(), order);
        return order;
    }

    public List<Order> findAll() {
        return orders.values().stream()
                .sorted(Comparator.comparing(Order::createdAt))
                .toList();
    }

    public Order findById(UUID orderId) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new OrderNotFoundException(orderId);
        }
        return order;
    }
}
