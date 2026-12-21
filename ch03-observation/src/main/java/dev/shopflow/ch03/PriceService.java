package dev.shopflow.ch03;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.stereotype.Service;

@Service
public class PriceService {

    private final ObservationRegistry registry;

    public PriceService(ObservationRegistry registry) {
        this.registry = registry;
    }

    public long priceInCents(String sku, String customerId) {
        return Observation.createNotStarted("shopflow.price.lookup", registry)
                .lowCardinalityKeyValue("sku.category", sku.startsWith("BK") ? "book" : "other")
                .highCardinalityKeyValue("customer.id", customerId)
                .observe(() -> lookup(sku));
    }

    private long lookup(String sku) {
        if (sku.isBlank()) {
            throw new IllegalArgumentException("sku is blank");
        }
        return sku.startsWith("BK") ? 2500 : 999;
    }
}
