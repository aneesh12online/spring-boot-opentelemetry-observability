package dev.shopflow.ch03;

import static io.micrometer.observation.tck.TestObservationRegistryAssert.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.micrometer.observation.tck.TestObservationRegistry;
import org.junit.jupiter.api.Test;

class PriceServiceTest {

    TestObservationRegistry registry = TestObservationRegistry.create();
    PriceService service = new PriceService(registry);

    @Test
    void recordsOneObservationWithLowAndHighCardinalityKeys() {
        long price = service.priceInCents("BK-100", "cust-42");

        org.assertj.core.api.Assertions.assertThat(price).isEqualTo(2500);
        assertThat(registry)
                .hasSingleObservationThat()
                .hasNameEqualTo("shopflow.price.lookup")
                .hasLowCardinalityKeyValue("sku.category", "book")
                .hasHighCardinalityKeyValue("customer.id", "cust-42")
                .hasBeenStarted()
                .hasBeenStopped();
    }

    @Test
    void recordsTheErrorWhenTheBlockFails() {
        assertThatThrownBy(() -> service.priceInCents(" ", "cust-1"))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(registry)
                .hasSingleObservationThat()
                .assertThatError()
                .isInstanceOf(IllegalArgumentException.class);
    }
}
