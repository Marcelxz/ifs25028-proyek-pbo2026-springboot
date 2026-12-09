package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiTimeoutException;

/** Implementasi AiHttpClient memakai java.net.http.HttpClient bawaan Java. */
public class JdkAiHttpClient implements AiHttpClient {

    private final HttpClient client;
    private final Duration timeout;

    public JdkAiHttpClient(Duration timeout) {
        this.timeout = timeout;
        this.client = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public AiHttpResponse post(String url, String apiKey, String jsonBody)
            throws AiTimeoutException, AiResponseException {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
        } catch (IllegalArgumentException e) {
            throw new AiResponseException("Konfigurasi server AI tidak valid (periksa OPENAI_ENDPOINT dan OPENAI_KEY)");
        }
        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return new AiHttpResponse(response.statusCode(), response.body());
        } catch (HttpTimeoutException e) {
            throw new AiTimeoutException("Server AI terlalu lama merespons. Coba lagi.");
        } catch (IOException e) {
            throw new AiResponseException("Tidak dapat terhubung ke server AI");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiResponseException("Permintaan ke AI dibatalkan");
        }
    }
}