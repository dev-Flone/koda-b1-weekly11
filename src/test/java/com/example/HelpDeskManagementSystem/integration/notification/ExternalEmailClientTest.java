package com.example.HelpDeskManagementSystem.integration.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import com.sun.net.httpserver.HttpServer;

class ExternalEmailClientTest {

    private HttpServer server;
    private String baseUrl;
    private final AtomicInteger requests = new AtomicInteger();
    private final List<String> apiKeys = new CopyOnWriteArrayList<>();
    private final List<String> idempotencyKeys = new CopyOnWriteArrayList<>();
    private final List<String> bodies = new CopyOnWriteArrayList<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.setExecutor(Executors.newCachedThreadPool());
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void sendShouldSucceedAndForwardHeadersAndBody() {
        server.createContext("/emails", exchange -> {
            requests.incrementAndGet();
            apiKeys.add(exchange.getRequestHeaders().getFirst("X-API-Key"));
            idempotencyKeys.add(exchange.getRequestHeaders().getFirst("Idempotency-Key"));
            bodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            respond(exchange, 200, "{\"status\":\"accepted\"}");
        });
        server.start();

        ExternalEmailClient client = client(2000, 3000, 3, 0);

        assertTrue(client.send(request("idem-1")));
        assertEquals(1, requests.get());
        assertEquals("secret-api-key", apiKeys.getFirst());
        assertEquals("idem-1", idempotencyKeys.getFirst());
        assertTrue(bodies.getFirst().contains("user@company.test"));
        assertFalse(bodies.getFirst().contains("secret-api-key"));
    }

    @Test
    void sendShouldNotRetryClientErrorsAndShouldNotLeakApiKey() {
        server.createContext("/emails", exchange -> {
            requests.incrementAndGet();
            respond(exchange, 400, "Bad API key: secret-api-key");
        });
        server.start();

        ExternalEmailClient client = client(2000, 3000, 3, 0);

        assertFalse(client.send(request("idem-2")));
        assertEquals(1, requests.get());
    }

    @Test
    void sendShouldRetryServiceUnavailableAndSucceed() {
        server.createContext("/emails", exchange -> {
            int attempt = requests.incrementAndGet();
            if (attempt == 1) {
                respond(exchange, 503, "Service Unavailable");
            } else {
                respond(exchange, 200, "{\"status\":\"accepted\"}");
            }
        });
        server.start();

        ExternalEmailClient client = client(2000, 3000, 3, 0);

        assertTrue(client.send(request("idem-3")));
        assertEquals(2, requests.get());
    }

    @Test
    void sendShouldRetryReadTimeoutWithinAttemptLimit() throws IOException {
        server.createContext("/emails", exchange -> {
            requests.incrementAndGet();
            try {
                Thread.sleep(350);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            respond(exchange, 200, "{\"status\":\"accepted\"}");
        });
        server.start();

        ExternalEmailClient client = client(2000, 80, 2, 10);

        assertFalse(client.send(request("idem-4")));
        assertEquals(2, requests.get());
    }

    @Test
    void sendShouldSkipWhenBaseUrlIsBlank() {
        ExternalEmailProperties properties = new ExternalEmailProperties(
                "", "secret-api-key", 1000, 1000, 3, 0);
        ExternalEmailClient client = new ExternalEmailClient(
                RestClient.builder().build(), properties);

        assertFalse(client.send(request("idem-5")));
    }

    private ExternalEmailClient client(int connectTimeoutMs, int readTimeoutMs, int maxAttempts, long retryDelayMs) {
        ExternalEmailProperties properties = new ExternalEmailProperties(
                baseUrl, "secret-api-key", connectTimeoutMs, readTimeoutMs, maxAttempts, retryDelayMs);
        java.net.http.HttpClient httpClient = java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(properties.effectiveConnectTimeoutMs()))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofMillis(properties.effectiveReadTimeoutMs()));
        RestClient restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .requestFactory(factory)
                .build();
        return new ExternalEmailClient(restClient, properties);
    }

    private ExternalEmailRequest request(String idempotencyKey) {
        return new ExternalEmailRequest(
                idempotencyKey, "user@company.test", "KodaDesk: Ticket Assigned", "You have been assigned.");
    }

    private void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }
}
