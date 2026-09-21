package com.medident.medident.config;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.header.HeaderWriter;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.resource.ResourceHttpRequestHandler;

import java.util.Set;

/** Cache only reviewed, packaged public assets; never infer publicity from a suffix. */
@Component("publicAssets")
public class PublicAssetCacheHeaders implements HeaderWriter {
    public static final String VERSION = "medident-static-v20";
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/css/app.css", "/js/app.js", "/img/Logo-Icono.webp",
            "/img/logo-multimedica-index.webp", "/img/logo-multimedica-quiche.webp");

    public String getVersion() { return VERSION; }

    @Override
    public void writeHeaders(HttpServletRequest request, HttpServletResponse response) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean publicResource = request.getDispatcherType() == DispatcherType.REQUEST
                && ("GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod()))
                && (response.getStatus() == 200 || response.getStatus() == 304)
                && PUBLIC_PATHS.contains(path)
                && request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE)
                        instanceof ResourceHttpRequestHandler;
        String[] versions = publicResource ? request.getParameterValues("v") : null;
        boolean currentVersion = versions != null && versions.length == 1
                && VERSION.equals(versions[0]);
        if (publicResource && currentVersion) {
            response.setHeader("Cache-Control", "public, max-age=86400");
            response.setHeader("Pragma", null);
            response.setHeader("Expires", null);
        } else {
            response.setHeader("Cache-Control", publicResource ? "no-cache" : "no-store");
            response.setHeader("Pragma", "no-cache");
            response.setHeader("Expires", "0");
        }
    }
}
