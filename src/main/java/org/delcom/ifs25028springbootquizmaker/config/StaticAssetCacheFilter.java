package org.delcom.ifs25028springbootquizmaker.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public final class StaticAssetCacheFilter extends OncePerRequestFilter {

    private static final String CACHE_CONTROL = "public, max-age=31536000, immutable";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (isCacheable(path)) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, CACHE_CONTROL);
        }
        filterChain.doFilter(request, response);
    }

    private static boolean isCacheable(String path) {
        return path.startsWith("/VAADIN/build/")
                || path.startsWith("/lumo/")
                || path.startsWith("/fonts/")
                || path.startsWith("/img/")
                || path.equals("/styles.css");
    }
}
