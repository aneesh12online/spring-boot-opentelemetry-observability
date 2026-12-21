package dev.shopflow.orders;

import io.micrometer.observation.ObservationRegistry;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);

    public record OrderRequest(String sku, int quantity, long unitPriceCents, String customerId) {}

    public record OrderResponse(String orderId, String status) {}

    private final PaymentClient payments;
    private final NotificationService notifications;
    private final OrderMetrics metrics;
    private final ObservationRegistry observations;

    public OrderController(PaymentClient payments, NotificationService notifications,
            OrderMetrics metrics, ObservationRegistry observations) {
        this.payments = payments;
        this.notifications = notifications;
        this.metrics = metrics;
        this.observations = observations;
    }

    @PostMapping("/orders")
    ResponseEntity<OrderResponse> create(@RequestBody OrderRequest request) {
        String orderId = UUID.randomUUID().toString();
        long total = request.quantity() * request.unitPriceCents();
        metrics.started();
        String outcome = "error";
        try {
            log.info("Creating order {} for {} x {}", orderId, request.quantity(), request.sku());
            var result = payments.authorize(orderId, total);
            if ("APPROVED".equals(result.status())) {
                outcome = "accepted";
                notifications.orderConfirmed(orderId, request.customerId());
                return ResponseEntity.status(HttpStatus.CREATED).body(new OrderResponse(orderId, "ACCEPTED"));
            }
            outcome = "rejected";
            log.warn("Order {} rejected: payment declined", orderId);
            return ResponseEntity.status(HttpStatus.PAYMENT_REQUIRED).body(new OrderResponse(orderId, "REJECTED"));
        } finally {
            metrics.finished(outcome, total);
        }
    }
}
