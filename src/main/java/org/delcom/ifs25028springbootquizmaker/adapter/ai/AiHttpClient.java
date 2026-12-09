package org.delcom.ifs25028springbootquizmaker.adapter.ai;

import org.delcom.ifs25028springbootquizmaker.domain.exception.AiResponseException;
import org.delcom.ifs25028springbootquizmaker.domain.exception.AiTimeoutException;

/** Interface kecil pembungkus HTTP, supaya OpenAiQuizService bisa diuji tanpa jaringan. */
public interface AiHttpClient {

    AiHttpResponse post(String url, String apiKey, String jsonBody)
            throws AiTimeoutException, AiResponseException;
}