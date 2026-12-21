package demo.order;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CatalogClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogClient.class);

    private final RestClient catalogRestClient;
    private final CatalogProperties properties;
    private final ObjectProvider<CircuitBreakerFactory<?, ?>> circuitBreakers;

    public CatalogClient(
            RestClient catalogRestClient,
            CatalogProperties properties,
            ObjectProvider<CircuitBreakerFactory<?, ?>> circuitBreakers
    ) {
        this.catalogRestClient = catalogRestClient;
        this.properties = properties;
        this.circuitBreakers = circuitBreakers;
    }

    public CatalogProduct getProduct(long productId) {
        return callCatalog(() -> doGetProduct(productId));
    }

    public CatalogReserveResponse reserve(long productId, int quantity) {
        return callCatalog(() -> doReserve(productId, quantity));
    }

    private <T> T callCatalog(CatalogCall<T> call) {
        CircuitBreakerFactory<?, ?> factory = circuitBreakers.getIfAvailable();
        if (factory == null) {
            return call.execute();
        }
        return factory.create("catalog").run(call::execute, this::fallback);
    }

    private CatalogProduct doGetProduct(long productId) {
        log.info("Requesting product {} from {}", productId, properties.baseUrl());
        try {
            CatalogProduct product = catalogRestClient.get()
                    .uri("/products/{id}", productId)
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (request, response) -> {
                        throw new ProductNotFoundException(productId);
                    })
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new CatalogClientException(
                                "Catalog rejected product lookup: HTTP " + response.getStatusCode().value());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, response) -> {
                        throw new CatalogUnavailableException(
                                "Catalog returned HTTP " + response.getStatusCode().value(),
                                null
                        );
                    })
                    .body(CatalogProduct.class);
            if (product == null) {
                throw new CatalogClientException("Catalog returned an empty product response");
            }
            return product;
        } catch (ProductNotFoundException | CatalogClientException ex) {
            throw ex;
        } catch (RestClientException | IllegalStateException ex) {
            throw new CatalogUnavailableException("Catalog is unavailable at " + properties.baseUrl(), ex);
        }
    }

    private CatalogReserveResponse doReserve(long productId, int quantity) {
        log.info("Reserving {} of product {} via {}", quantity, productId, properties.baseUrl());
        try {
            CatalogReserveResponse response = catalogRestClient.post()
                    .uri("/products/{id}/reserve", productId)
                    .body(new CatalogReserveRequest(quantity))
                    .retrieve()
                    .onStatus(status -> status.value() == 404, (request, httpResponse) -> {
                        throw new ProductNotFoundException(productId);
                    })
                    .onStatus(status -> status.value() == 409, (request, httpResponse) -> {
                        throw new InsufficientStockException(productId, quantity);
                    })
                    .onStatus(HttpStatusCode::is4xxClientError, (request, httpResponse) -> {
                        throw new CatalogClientException(
                                "Catalog rejected reservation: HTTP " + httpResponse.getStatusCode().value());
                    })
                    .onStatus(HttpStatusCode::is5xxServerError, (request, httpResponse) -> {
                        throw new CatalogUnavailableException(
                                "Catalog returned HTTP " + httpResponse.getStatusCode().value(),
                                null
                        );
                    })
                    .body(CatalogReserveResponse.class);
            if (response == null) {
                throw new CatalogClientException("Catalog returned an empty reservation response");
            }
            return response;
        } catch (ProductNotFoundException | InsufficientStockException | CatalogClientException ex) {
            throw ex;
        } catch (RestClientException | IllegalStateException ex) {
            throw new CatalogUnavailableException("Catalog is unavailable at " + properties.baseUrl(), ex);
        }
    }

    private <T> T fallback(Throwable throwable) {
        Throwable cause = unwrap(throwable);
        if (cause instanceof ProductNotFoundException ex) {
            throw ex;
        }
        if (cause instanceof InsufficientStockException ex) {
            throw ex;
        }
        if (cause instanceof CatalogClientException ex) {
            throw ex;
        }
        if (cause instanceof CatalogUnavailableException ex) {
            throw ex;
        }
        throw new CatalogUnavailableException(
                "Catalog fallback: " + cause.getClass().getSimpleName() + ": " + cause.getMessage(),
                cause
        );
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null && current.getCause() != current
                && (current instanceof CatalogUnavailableException
                || current.getClass().getName().contains("CompletionException")
                || current.getClass().getName().contains("ExecutionException")
                || current.getClass().getName().contains("TimeoutException"))) {
            current = current.getCause();
        }
        return current;
    }

    @FunctionalInterface
    private interface CatalogCall<T> {
        T execute();
    }
}
