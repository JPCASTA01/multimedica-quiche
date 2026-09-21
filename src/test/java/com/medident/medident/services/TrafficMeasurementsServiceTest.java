package com.medident.medident.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medident.medident.model.*;
import com.medident.medident.repositories.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.medident.medident.services.TrafficMeasurements.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class TrafficMeasurementsServiceTest {
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
    private final Instant now = Instant.parse("2026-09-12T12:00:00Z");
    private TrafficMeasurements metric() {
        return new TrafficMeasurements(true, now.plusSeconds(3600).toString(), Clock.fixed(now, ZoneOffset.UTC));
    }

    @Test void syntheticUnchangedWritesAreStillExecutedInAllThreeModules() throws Exception {
        for (Class<?> type : List.of(GmHabitacionService.class, EmergenciaHabitacionService.class, CirugiaMenorHabitacionService.class)) {
            var constructor = type.getConstructors()[0];
            Object[] dependencies = Arrays.stream(constructor.getParameterTypes())
                    .map(t -> t == ObjectMapper.class ? mapper : mock(t)).toArray();
            Object service = constructor.newInstance(dependencies);
            TrafficMeasurements metric = metric();
            ReflectionTestUtils.setField(service, "traffic", metric);
            Object room;
            Object repository = ReflectionTestUtils.getField(service, "storeRepo");
            if (type == GmHabitacionService.class) {
                GmHabitacion value = new GmHabitacion(); value.setId(1L); room = value;
            } else if (type == EmergenciaHabitacionService.class) {
                EmHabitacion value = new EmHabitacion(); value.setId(1L); room = value;
                EmHabitacionStore previous = new EmHabitacionStore();
                previous.setId(1L); previous.setPayloadJson(mapper.writeValueAsString(value));
                when(((EmHabitacionStoreRepository) repository).findById(1L)).thenReturn(Optional.of(previous));
            } else {
                CmHabitacion value = new CmHabitacion(); value.setId(1L); room = value;
                CmHabitacionStore previous = new CmHabitacionStore();
                previous.setId(1L); previous.setPayloadJson(mapper.writeValueAsString(value));
                when(((CmHabitacionStoreRepository) repository).findById(1L)).thenReturn(Optional.of(previous));
            }
            ReflectionTestUtils.invokeMethod(service, "persist", room);
            ReflectionTestUtils.invokeMethod(service, "persist", room);
            Aggregate aggregate = metric.drain().getFirst();
            assertThat(aggregate.key().event()).isEqualTo(Event.WRITE_ACCEPTED);
            assertThat(aggregate.count()).isEqualTo(2);
            assertThat(aggregate.bytes()).isEqualTo(2L * utf8Bytes(mapper.writeValueAsString(room)));
            assertThat(aggregate.unchanged()).isEqualTo(type == GmHabitacionService.class ? 0 : 2);
            assertThat(mockingDetails(repository).getInvocations().stream()
                    .filter(i -> i.getMethod().getName().startsWith("save")).count()).isEqualTo(2);
        }
    }

    @Test void insumoColdWarmExpiredAndRestartedRankingHaveSameResultsAndMeasuredReads() throws Exception {
        InsumoRepository repo = mock(InsumoRepository.class);
        GmResumenHistoricoRepository history = mock(GmResumenHistoricoRepository.class);
        GmHabitacionStoreRepository gm = mock(GmHabitacionStoreRepository.class);
        EmHabitacionStoreRepository em = mock(EmHabitacionStoreRepository.class);
        Insumo one = mock(Insumo.class), two = mock(Insumo.class);
        when(one.getId()).thenReturn(1L); when(one.getTitulo()).thenReturn("A");
        when(two.getId()).thenReturn(2L); when(two.getTitulo()).thenReturn("B");
        when(repo.findByClinica_IdAndActivoTrueOrderByTituloAsc(1L)).thenReturn(List.of(one, two));
        when(repo.findByClinica_IdAndActivoTrueAndIdIn(eq(1L), anyList())).thenReturn(List.of(one, two));
        GmResumenHistorico row = mock(GmResumenHistorico.class);
        when(row.getInsumosDetalleJson()).thenReturn("[{\"id\":2,\"cantidad\":3}]");
        when(history.findByFechaFinalizacionBetweenOrderByHabitacionIdAscFechaFinalizacionDesc(any(), any())).thenReturn(List.of(row));
        GmHabitacionStore store = new GmHabitacionStore();
        store.setPayloadJson("{\"cargosExtras\":[{\"tipo\":\"INSUMO\",\"id\":1,\"cantidad\":1}]}");
        when(gm.findAll()).thenReturn(List.of(store));
        TrafficMeasurements metric = metric();
        InsumoService service = new InsumoService(repo, history, gm, em, mapper);
        ReflectionTestUtils.setField(service, "traffic", metric);
        assertThat(service.buscar(1L, "", 15)).containsExactly(two, one);
        assertThat(service.buscar(1L, "", 15)).containsExactly(two, one);
        expireRanking(service, 1L);
        assertThat(service.buscar(1L, "", 15)).containsExactly(two, one);
        InsumoService restarted = new InsumoService(repo, history, gm, em, mapper);
        ReflectionTestUtils.setField(restarted, "traffic", metric);
        assertThat(restarted.buscar(1L, "", 15)).containsExactly(two, one);
        List<Aggregate> rows = metric.drain();
        assertThat(count(rows, Event.RANK_REFRESH)).isEqualTo(3);
        assertThat(count(rows, Event.RANK_HIT)).isEqualTo(1);
        assertThat(count(rows, Event.RANK_JSON)).isEqualTo(6);
        verify(gm, times(3)).findAll();
    }

    @Test void laboratoryEmptyCatalogStillMeasuresRefreshAndHitWithoutChangingResults() {
        LaboratorioService service = new LaboratorioService(mock(LaboratorioRepository.class),
                mock(GmResumenHistoricoRepository.class), mock(GmHabitacionStoreRepository.class),
                mock(EmHabitacionStoreRepository.class), mapper);
        TrafficMeasurements metric = metric();
        ReflectionTestUtils.setField(service, "traffic", metric);
        assertThat(service.buscar(1L, "", 10)).isEmpty();
        assertThat(service.buscar(1L, "", 10)).isEmpty();
        List<Aggregate> rows = metric.drain();
        assertThat(count(rows, Event.RANK_REFRESH)).isEqualTo(1);
        assertThat(count(rows, Event.RANK_HIT)).isEqualTo(1);
    }

    private static long count(List<Aggregate> rows, Event event) {
        return rows.stream().filter(row -> row.key().event() == event).mapToLong(Aggregate::count).sum();
    }

    @SuppressWarnings("unchecked")
    private static void expireRanking(Object service, Long key) throws Exception {
        Map<Long, Object> cache = (Map<Long, Object>) ReflectionTestUtils.getField(service, "rankingCache");
        Object previous = cache.get(key);
        var constructor = previous.getClass().getDeclaredConstructor(List.class, Instant.class);
        constructor.setAccessible(true);
        cache.put(key, constructor.newInstance(List.of(2L, 1L), Instant.EPOCH));
    }
}
