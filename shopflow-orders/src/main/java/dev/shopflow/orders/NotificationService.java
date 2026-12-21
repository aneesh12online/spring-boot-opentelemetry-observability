package dev.shopflow.orders;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Async
    public void orderConfirmed(String orderId, String customerId) {
        // Runs on another thread. With spring.task.execution.propagate-context=true
        // the trace context follows, so this line carries the request's trace id.
        log.info("Sending confirmation for order {} to customer {}", orderId, customerId);
    }
}
