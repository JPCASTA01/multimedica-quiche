package com.medident.medident.config;

import jakarta.servlet.DispatcherType;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.web.header.HeaderWriterFilter;
import org.springframework.security.web.header.writers.CacheControlHeadersWriter;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PublicAssetCacheHeadersTest {
    private final PublicAssetCacheHeaders headers = new PublicAssetCacheHeaders();

    private MockHttpServletRequest asset(String path, String version) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, new ResourceHttpRequestHandler());
        if (version != null) request.setParameter("v", version);
        return request;
    }

    @Test void onlyCurrentReviewedResourcesArePublic() {
        for (String path : List.of("/css/app.css", "/js/app.js", "/img/Logo-Icono.webp",
                "/img/logo-multimedica-index.webp", "/img/logo-multimedica-quiche.webp")) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            headers.writeHeaders(asset(path, PublicAssetCacheHeaders.VERSION), response);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("public, max-age=86400");
            assertThat(response.getHeader("Pragma")).isNull();
        }
    }

    @Test void unversionedStaleAndAmbiguousVersionsRevalidate() {
        for (String version : new String[]{null, "", "old", "medident-static-v19"}) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            headers.writeHeaders(asset("/css/app.css", version), response);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("no-cache");
        }
        MockHttpServletRequest request = asset("/css/app.css", PublicAssetCacheHeaders.VERSION);
        request.addParameter("v", "other");
        MockHttpServletResponse response = new MockHttpServletResponse();
        headers.writeHeaders(request, response);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-cache");
    }

    @Test void privateAndUnknownResourcesCannotOptInUsingVersion() {
        for (String path : List.of("/uploads/report.pdf", "/api/pacientes", "/login", "/error",
                "/gastos-medicos/habitaciones/1", "/img/private.webp", "/css/app.css/extra")) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            response.setHeader("Cache-Control", "public, max-age=3600");
            headers.writeHeaders(asset(path, PublicAssetCacheHeaders.VERSION), response);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        }
    }

    @Test void errorsRedirectsNonResourceHandlersAndPostsAreNeverPublic() {
        for (int status : List.of(302, 400, 401, 403, 404, 500)) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            response.setStatus(status);
            headers.writeHeaders(asset("/css/app.css", PublicAssetCacheHeaders.VERSION), response);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        }
        for (String variant : List.of("POST", "ERROR", "CONTROLLER")) {
            MockHttpServletRequest request = asset("/css/app.css", PublicAssetCacheHeaders.VERSION);
            if (variant.equals("POST")) request.setMethod("POST");
            if (variant.equals("ERROR")) request.setDispatcherType(DispatcherType.ERROR);
            if (variant.equals("CONTROLLER")) request.removeAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE);
            MockHttpServletResponse response = new MockHttpServletResponse();
            headers.writeHeaders(request, response);
            assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        }
    }

    @Test void securityWritesPolicyBeforeResponseIsCommittedAndKeepsValidators() throws Exception {
        HeaderWriterFilter filter = new HeaderWriterFilter(List.of(new CacheControlHeadersWriter(), headers));
        MockHttpServletRequest request = asset("/css/app.css", PublicAssetCacheHeaders.VERSION);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, (req, res) -> {
            ((jakarta.servlet.http.HttpServletResponse) res).setHeader("Last-Modified", "Tue, 01 Sep 2026 00:00:00 GMT");
            res.getOutputStream().write("body".getBytes());
            res.flushBuffer();
        });
        assertThat(response.getHeader("Cache-Control")).isEqualTo("public, max-age=86400");
        assertThat(response.getHeader("Last-Modified")).isNotNull();
    }

    @Test void privateResponseDoesNotParseRequestParametersOrMultipartBody() {
        MockHttpServletRequest request = org.mockito.Mockito.spy(new MockHttpServletRequest("POST", "/uploads/document"));
        org.mockito.Mockito.doThrow(new AssertionError("Must not parse a private request body"))
                .when(request).getParameterValues("v");
        MockHttpServletResponse response = new MockHttpServletResponse();
        headers.writeHeaders(request, response);
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
    }
}
