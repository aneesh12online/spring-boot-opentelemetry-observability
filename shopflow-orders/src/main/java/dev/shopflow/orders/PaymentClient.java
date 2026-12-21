package dev.shopflow.orders;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class PaymentClient {

    public record PaymentRequest(String orderId, long amountCents) {}

    public record PaymentResult(String orderId, String status) {}

    private final RestClient client;

    // Inject the auto-configured builder: it carries the observation and
    // propagation settings. Never call RestClient.builder() directly.
    public PaymentClient(RestClient.Builder builder, @Value("${shopflow.payments.url}") String baseUrl) {
        this.client = builder.baseUrl(baseUrl).build();
    }

    public PaymentResult authorize(String orderId, long amountCents) {
        return client.post()
                .uri("/payments")
                .body(new PaymentRequest(orderId, amountCents))
                .retrieve()
                .body(PaymentResult.class);
    }
}
