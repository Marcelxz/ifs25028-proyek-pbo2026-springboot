package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiTimeoutException;

/** AiHttpClient palsu: memutar jawaban yang sudah disiapkan dan mencatat permintaan. */
class FakeAiHttpClient implements AiHttpClient {

    final List<String> urls = new ArrayList<>();
    final List<String> keys = new ArrayList<>();
    final List<String> bodies = new ArrayList<>();
    private final Deque<Object> script = new ArrayDeque<>();

    FakeAiHttpClient reply(int status, String body) {
        script.add(new AiHttpResponse(status, body));
        return this;
    }

    FakeAiHttpClient timeout() {
        script.add(new AiTimeoutException("timeout palsu"));
        return this;
    }

    @Override
    public AiHttpResponse post(String url, String apiKey, String jsonBody)
            throws AiTimeoutException, AiResponseException {
        urls.add(url);
        keys.add(apiKey);
        bodies.add(jsonBody);
        Object next = script.removeFirst();
        if (next instanceof AiTimeoutException e) {
            throw e;
        }
        return (AiHttpResponse) next;
    }
}