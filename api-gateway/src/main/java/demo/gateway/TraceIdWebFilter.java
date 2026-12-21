package demo.gateway;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class TraceIdWebFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(TraceIdWebFilter.class);

    private final ObjectProvider<Tracer> tracer;

    public TraceIdWebFilter(ObjectProvider<Tracer> tracer) {
        this.tracer = tracer;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        HttpMethod method = exchange.getRequest().getMethod();
        exchange.getResponse().beforeCommit(() -> {
            String traceId = addTraceHeader(exchange);
            if (!path.startsWith("/actuator")) {
                log.info("Routed {} {} traceId={}", method, path, traceId);
            }
            return Mono.empty();
        });
        return chain.filter(exchange);
    }

    private String addTraceHeader(ServerWebExchange exchange) {
        Tracer currentTracer = tracer.getIfAvailable();
        if (currentTracer == null) {
            return "";
        }
        Span span = currentTracer.currentSpan();
        if (span == null) {
            return "";
        }
        String traceId = span.context().traceId();
        exchange.getResponse().getHeaders().set("X-Trace-Id", traceId);
        return traceId;
    }
}
