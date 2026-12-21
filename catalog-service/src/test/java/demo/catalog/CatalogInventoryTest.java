package demo.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CatalogInventoryTest {

    private CatalogInventory inventory;

    @BeforeEach
    void setUp() {
        CatalogProperties properties = new CatalogProperties("catalog-test", 0);
        inventory = new CatalogInventory(properties, new CatalogChaos(properties));
    }

    @Test
    void reserveDecreasesStock() {
        ReserveResponse response = inventory.reserve(1L, 2);

        assertThat(response.reserved()).isEqualTo(2);
        assertThat(response.remainingStock()).isEqualTo(18);
        assertThat(response.unitPrice()).isEqualByComparingTo(new BigDecimal("49.90"));
        assertThat(response.instanceId()).isEqualTo("catalog-test");
        assertThat(inventory.findById(1L).stock()).isEqualTo(18);
    }

    @Test
    void reserveFailsWhenStockIsInsufficient() {
        assertThatThrownBy(() -> inventory.reserve(3L, 9))
                .isInstanceOf(InsufficientStockException.class);
    }
}
