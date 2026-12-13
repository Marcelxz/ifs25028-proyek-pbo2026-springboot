package org.delcom.ifs25028springbootquizmaker.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public final class StaticAssetCacheFilter extends OncePerRequestFilter {

    private static final String LONG_CACHE_CONTROL = "public, max-age=31536000, immutable";
    private static final String STATIC_ASSET_CACHE_CONTROL = "public, max-age=604800";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String cacheControl = cacheControlFor(path);
        if (cacheControl != null) {
            response = new StaticAssetCacheResponse(response, cacheControl);
        }
        filterChain.doFilter(request, response);
    }

    private static String cacheControlFor(String path) {
        if (path.startsWith("/fonts/") || path.startsWith("/img/") || path.startsWith("/icons/")) {
            return STATIC_ASSET_CACHE_CONTROL;
        }
        if (path.startsWith("/VAADIN/build/") || path.startsWith("/lumo/") || path.equals("/styles.css")) {
            return LONG_CACHE_CONTROL;
        }
        return null;
    }

    private static final class StaticAssetCacheResponse extends HttpServletResponseWrapper {

        private final String cacheControl;

        private StaticAssetCacheResponse(HttpServletResponse response, String cacheControl) {
            super(response);
            this.cacheControl = cacheControl;
            applyCacheControl();
        }

        @Override
        public void setHeader(String name, String value) {
            if (HttpHeaders.CACHE_CONTROL.equalsIgnoreCase(name)) {
                applyCacheControl();
            } else {
                super.setHeader(name, value);
            }
        }

        @Override
        public void addHeader(String name, String value) {
            if (HttpHeaders.CACHE_CONTROL.equalsIgnoreCase(name)) {
                applyCacheControl();
            } else {
                super.addHeader(name, value);
            }
        }

        @Override
        public void setStatus(int status) {
            super.setStatus(status);
            applyCacheControl();
        }

        @Override
        public void sendError(int status) throws IOException {
            setStatus(status);
            super.sendError(status);
        }

        @Override
        public void sendError(int status, String message) throws IOException {
            setStatus(status);
            super.sendError(status, message);
        }

        @Override
        public void sendRedirect(String location) throws IOException {
            setStatus(HttpServletResponse.SC_FOUND);
            super.sendRedirect(location);
        }

        private void applyCacheControl() {
            int status = getStatus();
            super.setHeader(HttpHeaders.CACHE_CONTROL,
                    status >= HttpServletResponse.SC_OK && status < HttpServletResponse.SC_MULTIPLE_CHOICES
                            ? cacheControl
                            : null);
        }
    }
}
