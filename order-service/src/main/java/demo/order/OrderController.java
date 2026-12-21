package demo.order;

import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    private final OrderBook orderBook;
    private final CatalogProperties catalogProperties;

    public OrderController(OrderBook orderBook, CatalogProperties catalogProperties) {
        this.orderBook = orderBook;
        this.catalogProperties = catalogProperties;
    }

    @GetMapping("/")
    public Map<String, String> index() {
        return Map.of(
                "service", "order-service",
                "catalogBaseUrl", catalogProperties.baseUrl()
        );
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public Order create(@Valid @RequestBody CreateOrderRequest request) {
        log.info("Creating order for product {} x{}", request.productId(), request.quantity());
        return orderBook.create(request);
    }

    @GetMapping("/orders")
    public List<Order> orders() {
        return orderBook.findAll();
    }

    @GetMapping("/orders/{id}")
    public Order order(@PathVariable UUID id) {
        return orderBook.findById(id);
    }
}
