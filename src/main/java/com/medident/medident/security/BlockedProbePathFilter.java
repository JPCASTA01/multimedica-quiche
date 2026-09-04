package com.medident.medident.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

public class BlockedProbePathFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(BlockedProbePathFilter.class);
    private static final long LOG_INTERVAL_MILLIS = 60_000L;
    private static final String[] PREFIX_FAMILIES = {
            "/wp-json", "/wp", "/wordpress", "/blog", "/wp-admin"
    };
    private static final String[] EXACT_FAMILIES = {
            "/wp-login.php", "/xmlrpc.php"
    };

    private final ClientIpResolver clientIpResolver;
    private final boolean enabled;
    private final Map<String, LongAdder> blockedByFamily = new LinkedHashMap<>();
    private final LongAdder blockedTotal = new LongAdder();
    private final AtomicLong nextLogAt = new AtomicLong();

    public BlockedProbePathFilter(ClientIpResolver clientIpResolver, boolean enabled) {
        this.clientIpResolver = clientIpResolver;
        this.enabled = enabled;
        for (String family : PREFIX_FAMILIES) {
            blockedByFamily.put(family, new LongAdder());
        }
        for (String family : EXACT_FAMILIES) {
            blockedByFamily.put(family, new LongAdder());
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !enabled || familyFor(normalizePath(request)) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String family = familyFor(normalizePath(request));
        if (family == null) {
            filterChain.doFilter(request, response);
            return;
        }

        blockedTotal.increment();
        blockedByFamily.get(family).increment();
        logAggregatedIfDue(request, family);

        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
    }

    private String normalizePath(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path == null || path.isBlank()) {
            return "/";
        }

        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isBlank() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }

        path = path.replace('\\', '/').toLowerCase(Locale.ROOT);
        while (path.contains("//")) {
            path = path.replace("//", "/");
        }
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    private String familyFor(String path) {
        for (String exact : EXACT_FAMILIES) {
            if (exact.equals(path)) {
                return exact;
            }
        }
        for (String prefix : PREFIX_FAMILIES) {
            if (prefix.equals(path) || path.startsWith(prefix + "/")) {
                return prefix;
            }
        }
        return null;
    }

    private void logAggregatedIfDue(HttpServletRequest request, String currentFamily) {
        long now = System.currentTimeMillis();
        long next = nextLogAt.get();
        if (now < next || !nextLogAt.compareAndSet(next, now + LOG_INTERVAL_MILLIS)) {
            return;
        }

        Map<String, Long> snapshot = new LinkedHashMap<>();
        blockedByFamily.forEach((family, count) -> {
            long value = count.sumThenReset();
            if (value > 0) {
                snapshot.put(family, value);
            }
        });
        long total = blockedTotal.sumThenReset();
        log.warn(
                "Sondeos web bloqueados: total={}, familias={}, ultimaFamilia={}, metodo={}, ip={}",
                total,
                snapshot,
                currentFamily,
                request.getMethod(),
                clientIpResolver.resolve(request)
        );
    }
}
