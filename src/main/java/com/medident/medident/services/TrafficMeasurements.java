package com.medident.medident.services;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Bounded aggregates only. No payload, URL, SQL parameters, identifiers or hashes retained. */
@Component
public class TrafficMeasurements implements HandlerInterceptor {
    public enum Source { GM, EM, CM, INSUMO, LABORATORIO }
    public enum Action { READ, ADD, ADJUST, REMOVE, CLOSE, OTHER }
    public enum Event { REQUEST_OK, REQUEST_ERROR, WRITE_ACCEPTED, WRITE_ERROR,
        TX_COMMITTED, TX_ROLLED_BACK, RANK_HIT, RANK_REFRESH, RANK_ERROR, RANK_JSON, RANK_CATALOG }
    public record Key(Source source, Action action, Event event) {}
    public record Aggregate(Key key, long count, long bytes, long nanos, long unchanged, long comparisonUnknown) {}
    private static final Logger log = LoggerFactory.getLogger(TrafficMeasurements.class);
    private static final String REQUEST_START = TrafficMeasurements.class.getName() + ".start";
    private static final TrafficMeasurements DISABLED = new TrafficMeasurements(false, "", Clock.systemUTC());
    private final Clock clock;
    private final Instant until;
    private final Map<Key, long[]> counters = new HashMap<>();

    @Autowired
    public TrafficMeasurements(@Value("${medident.traffic-measurement.enabled:false}") boolean enabled,
                               @Value("${medident.traffic-measurement.until:}") String until) {
        this(enabled, until, Clock.systemUTC());
    }

    TrafficMeasurements(boolean enabled, String configuredUntil, Clock clock) {
        this.clock = clock;
        Instant deadline = Instant.EPOCH;
        if (enabled) {
            try {
                Instant configured = Instant.parse(configuredUntil);
                Instant cap = clock.instant().plus(Duration.ofHours(24));
                deadline = configured.isBefore(cap) ? configured : cap;
            } catch (RuntimeException ignored) {
                log.warn("Traffic measurement disabled: an absolute UTC 'until' is required.");
            }
        }
        this.until = deadline;
    }

    public static TrafficMeasurements disabled() { return DISABLED; }
    public boolean active() { return !Instant.EPOCH.equals(until) && clock.instant().isBefore(until); }
    public long start() { return active() ? System.nanoTime() : 0; }

    private static Action action(Object handler) {
        if (!(handler instanceof HandlerMethod method)) return Action.OTHER;
        String name = method.getMethod().getName().toLowerCase(Locale.ROOT);
        if (name.contains("eliminar") || name.contains("quitar")) return Action.REMOVE;
        if (name.contains("finalizar") || name.contains("cobrar") || name.contains("cerrar") || name.contains("credito")) return Action.CLOSE;
        if (name.contains("agregar")) return Action.ADD;
        if (name.contains("cantidad") || name.contains("editar") || name.contains("actualizar") || name.contains("ajustar")) return Action.ADJUST;
        return Action.OTHER;
    }

    private static Source source(Object handler) {
        if (!(handler instanceof HandlerMethod method)) return null;
        return switch (method.getBeanType().getSimpleName()) {
            case "GastosMedicosHabitacionesController" -> Source.GM;
            case "EmergenciaHabitacionesController" -> Source.EM;
            case "CirugiaMenorHabitacionesController" -> Source.CM;
            default -> null;
        };
    }

    private static Action currentAction() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            HttpServletRequest request = attributes.getRequest();
            return "GET".equals(request.getMethod()) ? Action.READ
                    : action(request.getAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE));
        }
        return Action.OTHER;
    }

    @Override public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (active() && source(handler) != null) request.setAttribute(REQUEST_START, start());
        return true;
    }

    @Override public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        if (request.getAttribute(REQUEST_START) instanceof Long started && source(handler) != null) {
            Action operation = "GET".equals(request.getMethod()) ? Action.READ : action(handler);
            add(new Key(source(handler), operation, ex == null && response.getStatus() < 400
                    ? Event.REQUEST_OK : Event.REQUEST_ERROR), 1, 0, System.nanoTime() - started, 0, 0);
        }
    }

    public void write(Source source, long started, String payload, Boolean unchanged, boolean accepted) {
        if (started == 0 || !active()) return;
        // Diagnostic failures must never change the outcome of a clinical operation.
        try {
            Action operation = currentAction();
            add(new Key(source, operation, accepted ? Event.WRITE_ACCEPTED : Event.WRITE_ERROR),
                    1, utf8Bytes(payload), System.nanoTime() - started,
                    Boolean.TRUE.equals(unchanged) ? 1 : 0, unchanged == null ? 1 : 0);
            if (accepted && TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override public void afterCompletion(int status) {
                        if (status == STATUS_COMMITTED || status == STATUS_ROLLED_BACK) {
                            add(new Key(source, operation, status == STATUS_COMMITTED
                                    ? Event.TX_COMMITTED : Event.TX_ROLLED_BACK), 1, 0, 0, 0, 0);
                        }
                    }
                });
            }
        } catch (RuntimeException ignored) { /* Never log payloads or diagnostic exceptions. */ }
    }

    public void rankHit(Source source) {
        if (active()) add(new Key(source, Action.READ, Event.RANK_HIT), 1, 0, 0, 0, 0);
    }

    public void rankRefresh(Source source, long started, boolean success) {
        if (started != 0) add(new Key(source, Action.READ, success ? Event.RANK_REFRESH : Event.RANK_ERROR),
                1, 0, System.nanoTime() - started, 0, 0);
    }

    public void rankPayload(Source source, String payload) {
        if (active()) add(new Key(source, Action.READ, Event.RANK_JSON), 1, utf8Bytes(payload), 0, 0, 0);
    }

    public void rankCatalog(Source source, int rows) {
        if (active()) add(new Key(source, Action.READ, Event.RANK_CATALOG), rows, 0, 0, 0, 0);
    }

    static int utf8Bytes(String payload) {
        return payload == null ? 0 : payload.getBytes(StandardCharsets.UTF_8).length;
    }

    private synchronized void add(Key key, long count, long bytes, long nanos, long unchanged, long unknown) {
        if (!active()) return;
        long[] values = counters.computeIfAbsent(key, ignored -> new long[5]);
        values[0] += count; values[1] += bytes; values[2] += nanos;
        values[3] += unchanged; values[4] += unknown;
    }

    synchronized List<Aggregate> drain() {
        List<Aggregate> result = new ArrayList<>();
        counters.forEach((key, value) -> result.add(new Aggregate(key, value[0], value[1], value[2], value[3], value[4])));
        counters.clear();
        result.sort(Comparator.comparingLong(Aggregate::bytes).reversed()
                .thenComparing(Comparator.comparingLong(Aggregate::count).reversed()));
        return result;
    }

    @Scheduled(fixedDelay = 900000, initialDelay = 900000)
    public void report() {
        for (Aggregate row : drain()) {
            log.info("traffic_measurement source={} action={} event={} count={} payload_bytes={} duration_ms={} unchanged={} comparison_unknown={}",
                    row.key().source(), row.key().action(), row.key().event(), row.count(), row.bytes(),
                    row.nanos() / 1_000_000, row.unchanged(), row.comparisonUnknown());
        }
    }
}
