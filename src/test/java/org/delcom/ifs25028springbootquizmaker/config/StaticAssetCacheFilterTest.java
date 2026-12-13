package org.delcom.ifs25028springbootquizmaker.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
                "/fonts/figtree-latin-wght-normal.woff2?v=1",
                "/img/otakon-mark.webp?v=1",
                "/styles.css?v-c=1234");

        for (String path : paths) {
            MockHttpServletResponse response = filter(path);

            assertEquals("public, max-age=31536000, immutable",
                    response.getHeader("Cache-Control"), path);
        }
    }

    @Test
    void doesNotCachePagesOrUploadedFiles() throws Exception {
        assertNull(filter("/login").getHeader("Cache-Control"));
        assertNull(filter("/uploads/profile.png").getHeader("Cache-Control"));
    }

    private MockHttpServletResponse filter(String path) throws Exception {
        int queryIndex = path.indexOf('?');
        String requestPath = queryIndex < 0 ? path : path.substring(0, queryIndex);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", requestPath);
        if (queryIndex >= 0) {
            request.setQueryString(path.substring(queryIndex + 1));
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
