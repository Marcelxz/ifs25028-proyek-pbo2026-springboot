package org.delcom.ifs25028springbootquizmaker.adapter.ai;

/** Hasil mentah panggilan HTTP ke server AI. */
public record AiHttpResponse(int status, String body) {
}