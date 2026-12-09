package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiTimeoutException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JdkAiHttpClientTest {

    private final AtomicReference<String> receivedAuth = new AtomicReference<>();
    private final AtomicReference<String> receivedContentType = new AtomicReference<>();
    private final AtomicReference<String> receivedBody = new AtomicReference<>();

    private HttpServer server;
    private ExecutorService executor;

    @BeforeEach
    void startServer() throws IOException {
        executor = Executors.newCachedThreadPool();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.setExecutor(executor);
    }

    @AfterEach
    void stopServer() {
        try {
            server.stop(0);
        } catch (RuntimeException ignored) {
            // server sudah berhenti di dalam test
        }
        executor.shutdownNow();
    }

    private String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/chat/completions";
    }

    private void serve(int status, String body) {
        server.createContext("/v1/chat/completions", exchange -> {
            receivedAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
    }

    @Test
    void postSendsHeadersAndBodyAndReturnsResponse() throws Exception {
        serve(200, "{\"ok\":true}");
        JdkAiHttpClient client = new JdkAiHttpClient(Duration.ofSeconds(5));

        AiHttpResponse response = client.post(url(), "kunci-rahasia", "{\"halo\":1}");

        assertEquals(200, response.status());
        assertEquals("{\"ok\":true}", response.body());
        assertEquals("Bearer kunci-rahasia", receivedAuth.get());
        assertEquals("application/json", receivedContentType.get());
        assertEquals("{\"halo\":1}", receivedBody.get());
    }

    @Test
    void nonSuccessStatusIsReturnedNotThrown() throws Exception {
        serve(429, "{\"error\":\"limit\"}");
        JdkAiHttpClient client = new JdkAiHttpClient(Duration.ofSeconds(5));

        AiHttpResponse response = client.post(url(), "k", "{}");

        assertEquals(429, response.status());
        assertTrue(response.body().contains("limit"));
    }

    @Test
    void slowServerBecomesAiTimeoutException() {
        server.createContext("/v1/chat/completions", exchange -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        server.start();
        JdkAiHttpClient client = new JdkAiHttpClient(Duration.ofMillis(300));

        assertThrows(AiTimeoutException.class, () -> client.post(url(), "k", "{}"));
    }

    @Test
    void unreachableServerBecomesAiResponseException() {
        serve(200, "{}");
        String address = url();
        server.stop(0); // port sekarang tidak ada yang melayani
        JdkAiHttpClient client = new JdkAiHttpClient(Duration.ofSeconds(2));

        assertThrows(AiResponseException.class, () -> client.post(address, "k", "{}"));
    }

    @Test
    void invalidUrlBecomesAiResponseException() {
        JdkAiHttpClient client = new JdkAiHttpClient(Duration.ofSeconds(2));

        assertThrows(AiResponseException.class, () -> client.post("bukan url", "k", "{}"));
    }

    @Test
    void interruptedThreadIsReportedAndFlagIsRestored() {
        serve(200, "{}");
        JdkAiHttpClient client = new JdkAiHttpClient(Duration.ofSeconds(5));

        Thread.currentThread().interrupt();
        try {
            assertThrows(AiResponseException.class, () -> client.post(url(), "k", "{}"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted(); // bersihkan flag supaya test lain tidak ikut terganggu
        }
    }
}