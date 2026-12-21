package dev.shopflow.orders;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

/** A tiny real HTTP server standing in for the payments service. */
class FakePayments implements AutoCloseable {

    final List<String> traceparents = new CopyOnWriteArrayList<>();
    private final HttpServer server;
    volatile String status = "APPROVED";

    FakePayments() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        server.createContext("/payments", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("traceparent");
            traceparents.add(header == null ? "" : header);
            byte[] body = ("{\"orderId\":\"x\",\"status\":\"" + status + "\"}").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
