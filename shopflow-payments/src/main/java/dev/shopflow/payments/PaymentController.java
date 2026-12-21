package dev.shopflow.payments;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);
    static final long LIMIT_CENTS = 100_000;

    public record PaymentRequest(String orderId, long amountCents) {}

    public record PaymentResult(String orderId, String status) {}

    private final ObservationRegistry observations;
    private final MeterRegistry meters;

    public PaymentController(ObservationRegistry observations, MeterRegistry meters) {
        this.observations = observations;
        this.meters = meters;
    }

    @PostMapping("/payments")
    PaymentResult authorize(@RequestBody PaymentRequest request) {
        return Observation.createNotStarted("shopflow.payment.authorize", observations)
                .highCardinalityKeyValue("order.id", request.orderId())
                .observe(() -> {
                    boolean approved = request.amountCents() <= LIMIT_CENTS;
                    String outcome = approved ? "approved" : "declined";
                    meters.counter("shopflow.payments", "outcome", outcome).increment();
                    log.info("Payment {} for order {}", outcome, request.orderId());
                    return new PaymentResult(request.orderId(), outcome.toUpperCase());
                });
    }
}
