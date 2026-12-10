package org.delcom.ifs25028springbootquizmaker.framework.view;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Memasang Cache-Control panjang pada berkas statis supaya kunjungan berikutnya tidak mengunduh
 * ulang (audit Lighthouse "Serve static assets with an efficient cache policy").
 *
 * <ul>
 *   <li>/VAADIN/build/*, /styles.css, /lumo/*: nama berkas ber-hash atau dipanggil dengan
 *       ?v-c=hash oleh Vaadin, jadi aman di-cache setahun.</li>
 *   <li>/img, /fonts, /icons: nama tetap, di-cache 30 hari.</li>
 * </ul>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class StaticCacheFilter implements Filter {

    static final String ONE_YEAR = "public, max-age=31536000, immutable";
    static final String THIRTY_DAYS = "public, max-age=2592000";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest http
                && response instanceof HttpServletResponse httpResponse
                && "GET".equals(http.getMethod())) {
            String policy = policyFor(http.getRequestURI());
            if (policy != null) {
                chain.doFilter(request, new CachedResponse(httpResponse, policy));
                return;
            }
        }
        chain.doFilter(request, response);
    }

    static String policyFor(String uri) {
        if (uri.startsWith("/VAADIN/build/") || uri.startsWith("/lumo/") || uri.equals("/styles.css")) {
            return ONE_YEAR;
        }
        if (uri.startsWith("/img/") || uri.startsWith("/fonts/") || uri.startsWith("/icons/")) {
            return THIRTY_DAYS;
        }
        return null;
    }

    /** Memastikan Cache-Control kita yang dipakai, apa pun yang diatur server statis di bawahnya. */
    private static final class CachedResponse extends HttpServletResponseWrapper {

        private final String policy;
        private boolean failed;

        CachedResponse(HttpServletResponse response, String policy) {
            super(response);
            this.policy = policy;
            super.setHeader("Cache-Control", policy);
        }

        @Override
        public void setHeader(String name, String value) {
            super.setHeader(name, isCacheControl(name) && !failed ? policy : value);
        }

        @Override
        public void addHeader(String name, String value) {
            if (isCacheControl(name) && !failed) {
                super.setHeader(name, policy);
            } else {
                super.addHeader(name, value);
            }
        }

        @Override
        public void setStatus(int status) {
            markFailure(status);
            super.setStatus(status);
        }

        @Override
        public void sendError(int status) throws IOException {
            markFailure(status);
            super.sendError(status);
        }

        @Override
        public void sendError(int status, String message) throws IOException {
            markFailure(status);
            super.sendError(status, message);
        }

        /** Respons galat (mis. 404) tidak boleh ikut di-cache lama. */
        private void markFailure(int status) {
            if (status >= 400) {
                failed = true;
                super.setHeader("Cache-Control", "no-cache");
            }
        }

        private static boolean isCacheControl(String name) {
            return "Cache-Control".equalsIgnoreCase(name);
        }
    }
}
