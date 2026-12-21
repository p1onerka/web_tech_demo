package demo.catalog;

import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Profile("resilience")
@RequestMapping("/demo/chaos")
public class CatalogChaosController {

    private final CatalogChaos chaos;
    private final CatalogProperties properties;

    public CatalogChaosController(CatalogChaos chaos, CatalogProperties properties) {
        this.chaos = chaos;
        this.properties = properties;
    }

    @GetMapping
    public Map<String, Object> state() {
        return snapshot();
    }

    @PostMapping("/delay")
    public Map<String, Object> delay(@RequestParam long ms) {
        chaos.delay(ms);
        return snapshot();
    }

    @PostMapping("/fail")
    public Map<String, Object> fail() {
        chaos.fail();
        return snapshot();
    }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        chaos.reset(properties.delayMs());
        return snapshot();
    }

    private Map<String, Object> snapshot() {
        return Map.of(
                "instanceId", properties.instanceId(),
                "delayMs", chaos.delayMs(),
                "failing", chaos.failing()
        );
    }
}
