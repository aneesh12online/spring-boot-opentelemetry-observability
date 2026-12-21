package dev.shopflow.ch03;

import io.micrometer.observation.annotation.Observed;
import org.springframework.stereotype.Service;

@Service
public class ObservedPriceService {

    @Observed(name = "shopflow.price.discount", contextualName = "discount-lookup",
            lowCardinalityKeyValues = {"rule", "loyalty"})
    public int discountPercent(String customerId) {
        return customerId.startsWith("VIP") ? 10 : 0;
    }
}
