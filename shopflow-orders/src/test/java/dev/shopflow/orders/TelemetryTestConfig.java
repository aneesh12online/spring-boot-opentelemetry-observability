package dev.shopflow.orders;

import io.opentelemetry.sdk.logs.LogRecordProcessor;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SpanProcessor;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Replaces network export with in-memory exporters that tests can read. */
@TestConfiguration(proxyBeanMethods = false)
class TelemetryTestConfig {

    @Bean
    InMemorySpanExporter spanExporter() {
        return InMemorySpanExporter.create();
    }

    @Bean
    SpanProcessor testSpanProcessor(InMemorySpanExporter exporter) {
        return SimpleSpanProcessor.create(exporter);
    }

    @Bean
    InMemoryLogRecordExporter logExporter() {
        return InMemoryLogRecordExporter.create();
    }

    @Bean
    LogRecordProcessor testLogProcessor(InMemoryLogRecordExporter exporter) {
        return SimpleLogRecordProcessor.create(exporter);
    }
}
