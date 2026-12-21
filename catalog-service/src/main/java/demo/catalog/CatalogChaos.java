package demo.catalog;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class CatalogChaos {

    private final AtomicLong delayMs;
    private final AtomicBoolean failing = new AtomicBoolean(false);

    public CatalogChaos(CatalogProperties properties) {
        this.delayMs = new AtomicLong(properties.delayMs());
    }

    public long delayMs() {
        return delayMs.get();
    }

    public boolean failing() {
        return failing.get();
    }

    public void delay(long ms) {
        delayMs.set(Math.max(ms, 0));
    }

    public void fail() {
        failing.set(true);
    }

    public void reset(long defaultDelayMs) {
        failing.set(false);
        delayMs.set(Math.max(defaultDelayMs, 0));
    }
}
