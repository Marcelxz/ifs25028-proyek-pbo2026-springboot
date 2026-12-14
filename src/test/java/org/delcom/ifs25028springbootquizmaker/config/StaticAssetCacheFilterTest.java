package org.delcom.ifs25028springbootquizmaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class StaticAssetCacheFilterTest {

    private final StaticAssetCacheFilter filter = new StaticAssetCacheFilter();

    @Test
    void cachesVersionedStaticAssetsForOneYear() throws Exception {
        List<String> paths = List.of(
                "/VAADIN/build/generated-flow-imports-AbCd1234.js",
                "/lumo/lumo.css?v-c=1234",
                "/styles.css?v-c=1234");

        for (String path : paths) {
            MockHttpServletResponse response = filter(path);

            assertEquals("public, max-age=31536000, immutable",
                    response.getHeader("Cache-Control"), path);
        }
    }

    @Test
    void cachesFontsImagesAndIconsForSevenDays() throws Exception {
        List<String> paths = List.of(
                "/fonts/figtree-latin-wght-normal.woff2?v=1",
                "/img/otakon-mark.webp?v=1",
                "/icons/icon-192.png?v=3");

        for (String path : paths) {
            MockHttpServletResponse response = filter(path);

            assertEquals("public, max-age=604800", response.getHeader("Cache-Control"), path);
        }
    }

    @Test
    void doesNotCachePagesOrUploadedFiles() throws Exception {
        assertNull(filter("/login").getHeader("Cache-Control"));
        assertNull(filter("/uploads/profile.png").getHeader("Cache-Control"));
    }

    @Test
    void keepsLongCachePolicyWhenDownstreamChangesCacheControl() throws Exception {
        MockHttpServletResponse response = filter(
                "/VAADIN/build/generated-flow-imports-AbCd1234.js",
                (request, downstreamResponse) ->
                        ((HttpServletResponse) downstreamResponse)
                                .setHeader("Cache-Control", "max-age=3600"));

        assertEquals("public, max-age=31536000, immutable",
                response.getHeader("Cache-Control"));
    }

    @Test
    void keepsSevenDayCachePolicyWhenDownstreamChangesCacheControl() throws Exception {
        MockHttpServletResponse response = filter(
                "/fonts/figtree-latin-wght-normal.woff2",
                (request, downstreamResponse) ->
                        ((HttpServletResponse) downstreamResponse)
                                .setHeader("Cache-Control", "max-age=3600"));

        assertEquals("public, max-age=604800", response.getHeader("Cache-Control"));
    }

    @Test
    void doesNotCacheMissingStaticAssets() throws Exception {
        MockHttpServletResponse response = filter(
                "/VAADIN/build/missing.js.map",
                (request, downstreamResponse) -> {
                    HttpServletResponse httpResponse = (HttpServletResponse) downstreamResponse;
                    httpResponse.setStatus(404);
                    httpResponse.setHeader("Cache-Control", "max-age=3600");
                });

        assertNull(response.getHeader("Cache-Control"));
    }

    @Test
    void maintainsCachePolicyWhenHeadersAreAdded() throws Exception {
        MockHttpServletResponse response = filter(
                "/styles.css",
                (request, downstreamResponse) -> {
                    HttpServletResponse httpResponse = (HttpServletResponse) downstreamResponse;
                    httpResponse.addHeader("Cache-Control", "max-age=3600");
                    httpResponse.addHeader("X-Test", "present");
                    httpResponse.setHeader("X-Set-Test", "present");
                    httpResponse.setStatus(HttpServletResponse.SC_OK);
                });

        assertEquals("public, max-age=31536000, immutable",
                response.getHeader("Cache-Control"));
        assertEquals("present", response.getHeader("X-Test"));
        assertEquals("present", response.getHeader("X-Set-Test"));
    }

    @Test
    void doesNotCacheInformationalResponses() throws Exception {
        MockHttpServletResponse response = filter(
                "/styles.css",
                (request, downstreamResponse) ->
                        ((HttpServletResponse) downstreamResponse)
                                .setStatus(HttpServletResponse.SC_CONTINUE));

        assertNull(response.getHeader("Cache-Control"));
    }

    @Test
    void doesNotCacheErrorResponses() throws Exception {
        MockHttpServletResponse response = filter(
                "/styles.css",
                (request, downstreamResponse) ->
                        ((HttpServletResponse) downstreamResponse).sendError(
                                HttpServletResponse.SC_NOT_FOUND));

        assertNull(response.getHeader("Cache-Control"));

        MockHttpServletResponse responseWithMessage = filter(
                "/styles.css",
                (request, downstreamResponse) ->
                        ((HttpServletResponse) downstreamResponse).sendError(
                                HttpServletResponse.SC_NOT_FOUND, "Not found"));

        assertNull(responseWithMessage.getHeader("Cache-Control"));
    }

    @Test
    void doesNotCacheRedirectResponses() throws Exception {
        MockHttpServletResponse response = filter(
                "/styles.css",
                (request, downstreamResponse) ->
                        ((HttpServletResponse) downstreamResponse).sendRedirect("/login"));

        assertNull(response.getHeader("Cache-Control"));
    }

    private MockHttpServletResponse filter(String path) throws Exception {
        return filter(path, new MockFilterChain());
    }

    private MockHttpServletResponse filter(String path, FilterChain chain) throws Exception {
        int queryIndex = path.indexOf('?');
        String requestPath = queryIndex < 0 ? path : path.substring(0, queryIndex);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", requestPath);
        if (queryIndex >= 0) {
            request.setQueryString(path.substring(queryIndex + 1));
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response;
    }
}
