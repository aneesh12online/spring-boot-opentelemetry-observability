package dev.shopflow.orders;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.observation.aop.ObservedAspect;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class ObservabilityConfig {

    /** Adds a low-cardinality tag to every observation, for metrics and traces alike. */
    @Bean
    ObservationFilter regionFilter() {
        return context -> context.addLowCardinalityKeyValue(KeyValue.of("region", "eu-central"));
    }

    @Bean
    ObservedAspect observedAspect(ObservationRegistry registry) {
        return new ObservedAspect(registry);
    }
}
