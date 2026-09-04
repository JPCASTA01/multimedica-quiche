package com.medident.medident.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.net.InetAddress;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

/**
 * Resuelve la IP del cliente en un solo lugar. En produccion, Spring procesa los
 * encabezados reenviados antes de que esta clase lea {@code getRemoteAddr()}.
 */
public class ClientIpResolver {

    private static final Logger log = LoggerFactory.getLogger(ClientIpResolver.class);
    private static final long SHADOW_LOG_INTERVAL_MILLIS = 60_000L;
    private static final String UNKNOWN_IP = "unknown";

    private final Mode mode;
    private final LongAdder shadowMismatches = new LongAdder();
    private final AtomicLong nextShadowLogAt = new AtomicLong();

    public ClientIpResolver(String configuredMode) {
        this.mode = Mode.from(configuredMode);
    }

    public String resolve(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN_IP;
        }

        String canonical = normalizeLiteral(request.getRemoteAddr());
        String legacy = resolveLegacy(request, canonical);

        if (!canonical.equals(legacy)) {
            recordShadowMismatch(canonical, legacy);
        }

        return mode == Mode.CANONICAL ? canonical : legacy;
    }

    public String resolveCanonical(HttpServletRequest request) {
        return request == null ? UNKNOWN_IP : normalizeLiteral(request.getRemoteAddr());
    }

    public boolean isCanonicalMode() {
        return mode == Mode.CANONICAL;
    }

    private String resolveLegacy(HttpServletRequest request, String canonical) {
        if (!isPrivateOrLocal(canonical)) {
            return canonical;
        }

        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            String candidate = normalizeLiteral(forwarded.split(",", 2)[0]);
            if (!UNKNOWN_IP.equals(candidate)) {
                return candidate;
            }
        }

        String realIp = normalizeLiteral(request.getHeader("X-Real-IP"));
        return UNKNOWN_IP.equals(realIp) ? canonical : realIp;
    }

    private void recordShadowMismatch(String canonical, String legacy) {
        shadowMismatches.increment();
        long now = System.currentTimeMillis();
        long next = nextShadowLogAt.get();
        if (now < next || !nextShadowLogAt.compareAndSet(next, now + SHADOW_LOG_INTERVAL_MILLIS)) {
            return;
        }

        long mismatches = shadowMismatches.sumThenReset();
        log.info(
                "Comparacion de IP en modo {}: discrepancias={}, canonical={}, legacy={}, canonicalPrivada={}",
                mode.name().toLowerCase(Locale.ROOT),
                mismatches,
                canonical,
                legacy,
                isPrivateOrLocal(canonical)
        );
    }

    private String normalizeLiteral(String raw) {
        if (!StringUtils.hasText(raw)) {
            return UNKNOWN_IP;
        }

        String candidate = raw.trim();
        if (candidate.length() > 45) {
            return UNKNOWN_IP;
        }
        if (candidate.startsWith("[") && candidate.endsWith("]")) {
            candidate = candidate.substring(1, candidate.length() - 1);
        }

        boolean lexicalIpv4 = candidate.matches("[0-9.]+");
        boolean lexicalIpv6 = candidate.indexOf(':') >= 0 && candidate.matches("[0-9a-fA-F:.]+");
        if (!lexicalIpv4 && !lexicalIpv6) {
            return UNKNOWN_IP;
        }

        try {
            return InetAddress.getByName(candidate).getHostAddress();
        } catch (Exception ex) {
            return UNKNOWN_IP;
        }
    }

    private boolean isPrivateOrLocal(String raw) {
        if (UNKNOWN_IP.equals(raw)) {
            return false;
        }
        try {
            InetAddress ip = InetAddress.getByName(raw);
            return ip.isLoopbackAddress()
                    || ip.isSiteLocalAddress()
                    || ip.isLinkLocalAddress()
                    || ip.isAnyLocalAddress();
        } catch (Exception ex) {
            return false;
        }
    }

    private enum Mode {
        SHADOW,
        CANONICAL;

        private static Mode from(String raw) {
            return "canonical".equalsIgnoreCase(raw == null ? "" : raw.trim()) ? CANONICAL : SHADOW;
        }
    }
}
