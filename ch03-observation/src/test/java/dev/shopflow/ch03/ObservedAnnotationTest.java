package dev.shopflow.ch03;

import static io.micrometer.observation.tck.TestObservationRegistryAssert.assertThat;

import io.micrometer.observation.tck.TestObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest
class ObservedAnnotationTest {

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        TestObservationRegistry testObservationRegistry() {
            return TestObservationRegistry.create();
        }
    }

    @Autowired ObservedPriceService service;
    @Autowired TestObservationRegistry registry;

    @Test
    void observedAnnotationCreatesAnObservation() {
        org.assertj.core.api.Assertions.assertThat(service.discountPercent("VIP-7")).isEqualTo(10);

        assertThat(registry)
                .hasObservationWithNameEqualTo("shopflow.price.discount")
                .that()
                .hasContextualNameEqualTo("discount-lookup")
                .hasLowCardinalityKeyValue("rule", "loyalty");
    }
}
