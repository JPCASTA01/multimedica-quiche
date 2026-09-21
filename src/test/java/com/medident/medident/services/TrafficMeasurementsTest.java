package com.medident.medident.services;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.medident.medident.services.TrafficMeasurements.*;
import static org.assertj.core.api.Assertions.assertThat;

class TrafficMeasurementsTest {
    private static final Instant NOW = Instant.parse("2026-09-12T12:00:00Z");
    private static final Clock FIXED = Clock.fixed(NOW, ZoneOffset.UTC);

    private TrafficMeasurements enabled() {
        return new TrafficMeasurements(true, NOW.plusSeconds(3600).toString(), FIXED);
    }

    @Test void disabledMissingInvalidAndExpiredDeadlineCollectNothing() {
        for (TrafficMeasurements metric : List.of(disabled(),
                new TrafficMeasurements(true, "", FIXED),
                new TrafficMeasurements(true, "invalid", FIXED),
                new TrafficMeasurements(true, NOW.minusSeconds(1).toString(), FIXED),
                new TrafficMeasurements(false, NOW.plusSeconds(3600).toString(), FIXED))) {
            assertThat(metric.start()).isZero();
            metric.rankPayload(Source.INSUMO, "synthetic");
            metric.write(Source.GM, 1, "synthetic", true, true);
            assertThat(metric.drain()).isEmpty();
        }
    }

    @Test void countsUtf8AndUnknownComparisonWithoutRetainingPayload() {
        TrafficMeasurements metric = enabled();
        metric.write(Source.GM, metric.start(), "á💊", null, true);
        metric.write(Source.GM, metric.start(), "á💊", true, true);
        Aggregate row = metric.drain().getFirst();
        assertThat(row.count()).isEqualTo(2);
        assertThat(row.bytes()).isEqualTo(12);
        assertThat(row.unchanged()).isEqualTo(1);
        assertThat(row.comparisonUnknown()).isEqualTo(1);
        assertThat(row.toString()).doesNotContain("á", "💊");
        assertThat(metric.drain()).isEmpty();
    }

    @Test void acceptedRepositoryCallDoesNotImplyCommittedTransaction() {
        TrafficMeasurements metric = enabled();
        TransactionSynchronizationManager.initSynchronization();
        try {
            metric.write(Source.EM, metric.start(), "{}", false, true);
            for (TransactionSynchronization callback : TransactionSynchronizationManager.getSynchronizations()) {
                callback.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);
            }
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
        assertThat(metric.drain()).extracting(row -> row.key().event())
                .containsExactlyInAnyOrder(Event.WRITE_ACCEPTED, Event.TX_ROLLED_BACK);
    }

    @Test void stopsAfterAbsoluteDeadlineEvenWhenRestartedAndCapsAt24Hours() {
        java.util.concurrent.atomic.AtomicReference<Instant> now = new java.util.concurrent.atomic.AtomicReference<>(NOW);
        Clock clock = new Clock() {
            public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
            public Clock withZone(java.time.ZoneId zone) { return this; }
            public Instant instant() { return now.get(); }
        };
        TrafficMeasurements metric = new TrafficMeasurements(true, NOW.plusSeconds(172800).toString(), clock);
        metric.rankHit(Source.LABORATORIO);
        now.set(NOW.plusSeconds(86400));
        assertThat(metric.active()).isFalse();
        metric.rankHit(Source.LABORATORIO);
        assertThat(metric.drain().getFirst().count()).isEqualTo(1);
        TrafficMeasurements restarted = new TrafficMeasurements(true, NOW.plusSeconds(3600).toString(), clock);
        assertThat(restarted.active()).isFalse();
    }

    @Test void concurrentAggregatesHaveBoundedKeysAndExactCounts() throws Exception {
        TrafficMeasurements metric = enabled();
        var executor = Executors.newFixedThreadPool(4);
        for (int i = 0; i < 100; i++) executor.submit(() -> metric.rankHit(Source.INSUMO));
        executor.shutdown();
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        List<Aggregate> rows = metric.drain();
        assertThat(rows).hasSize(1);
        assertThat(rows.getFirst().count()).isEqualTo(100);
    }

    static class GastosMedicosHabitacionesController {
        public void agregarFarmacia() {}
    }

    @Test void countsWritesPerMappedActionWithoutRecordingRequestPath() throws Exception {
        TrafficMeasurements metric = enabled();
        var request = new org.springframework.mock.web.MockHttpServletRequest("POST", "/synthetic/123");
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var handler = new org.springframework.web.method.HandlerMethod(new GastosMedicosHabitacionesController(),
                GastosMedicosHabitacionesController.class.getMethod("agregarFarmacia"));
        request.setAttribute(org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, handler);
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(
                new org.springframework.web.context.request.ServletRequestAttributes(request));
        try {
            metric.preHandle(request, response, handler);
            metric.write(Source.GM, metric.start(), "{}", null, true);
            metric.write(Source.GM, metric.start(), "{}", null, true);
            metric.afterCompletion(request, response, handler, null);
        } finally {
            org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
        }
        List<Aggregate> rows = metric.drain();
        assertThat(rows).allMatch(row -> row.key().action() == Action.ADD);
        assertThat(rows.stream().filter(row -> row.key().event() == Event.REQUEST_OK).findFirst().orElseThrow().count()).isEqualTo(1);
        assertThat(rows.stream().filter(row -> row.key().event() == Event.WRITE_ACCEPTED).findFirst().orElseThrow().count()).isEqualTo(2);
        assertThat(rows.toString()).doesNotContain("synthetic", "123");
    }
}
